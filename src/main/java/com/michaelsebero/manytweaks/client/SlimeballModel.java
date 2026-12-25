package com.michaelsebero.manytweaks.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Function;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.slimes.ColoredSlimeball;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

/** One gray model that is tinted. Its texture is made from the normal slimeball, so it follows resource packs. */
@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID, value = Side.CLIENT)
public final class SlimeballModel {

    private SlimeballModel() { }

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        ModelResourceLocation model = new ModelResourceLocation(ColoredSlimeball.ITEM.getRegistryName(), "inventory");
        for (EnumDyeColor color : EnumDyeColor.values()) {
            ModelLoader.setCustomModelResourceLocation(ColoredSlimeball.ITEM, color.getMetadata(), model);
        }
    }

    @SubscribeEvent
    public static void onRegisterColors(ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler(
                (stack, layer) -> EnumDyeColor.byMetadata(stack.getMetadata()).getColorValue(), ColoredSlimeball.ITEM);
    }

    @SubscribeEvent
    public static void onStitch(TextureStitchEvent.Pre event) {
        event.getMap().setTextureEntry(new GraySprite(event.getMap().getMipmapLevels()));
    }

    private static final class GraySprite extends TextureAtlasSprite {

        private static final ResourceLocation ORIGINAL = new ResourceLocation("textures/items/slimeball.png");

        private final int mipmapLevels;

        GraySprite(int mipmapLevels) {
            super(ManyTweaks.MOD_ID + ":items/colored_slimeball");
            this.mipmapLevels = mipmapLevels;
        }

        @Override
        public boolean hasCustomLoader(IResourceManager resources, ResourceLocation location) {
            return true;
        }

        /** @return false, which means that the sprite is to be used */
        @Override
        public boolean load(IResourceManager resources, ResourceLocation location, Function<ResourceLocation, TextureAtlasSprite> sprites) {
            try (IResource resource = resources.getResource(ORIGINAL)) {
                BufferedImage image = TextureUtil.readBufferedImage(resource.getInputStream());
                // A resource pack may animate it, with the frames below each other.
                width = image.getWidth();
                height = Math.min(image.getWidth(), image.getHeight());
                int[][] mipmaps = new int[mipmapLevels + 1][];
                mipmaps[0] = SlimeTextures.toGray(image.getRGB(0, 0, width, height, null, 0, width));
                clearFramesTextureData();
                framesTextureData.add(mipmaps);
                return false;
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
