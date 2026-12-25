package com.michaelsebero.manytweaks.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.slimes.SlimeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.util.ResourceLocation;

/** Draws dyed slimes with recolored copies of their texture, because tinting the green one would make every color greenish. */
public final class SlimeTextures {

    private static final Map<ResourceLocation, ResourceLocation> RECOLORED = new HashMap<>();

    private SlimeTextures() { }

    public static void receive(int entityId, EnumDyeColor color) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            Entity entity = mc.world == null ? null : mc.world.getEntityByID(entityId);
            if (entity instanceof EntitySlime) {
                SlimeColors.set((EntitySlime) entity, color);
            }
        });
    }

    static ResourceLocation recolor(ResourceLocation original, EnumDyeColor color) {
        ResourceLocation name = new ResourceLocation(ManyTweaks.MOD_ID,
                "slime/" + color.getName() + "/" + original.getNamespace() + "/" + original.getPath());
        return RECOLORED.computeIfAbsent(name, key -> {
            // If the original is not a file, there is nothing to recolor.
            boolean loaded = Minecraft.getMinecraft().getTextureManager().loadTexture(key, new Recolored(original, color));
            return loaded ? key : original;
        });
    }

    /** The texture manager loads this again when the resource packs change. */
    private static final class Recolored extends AbstractTexture {

        private final ResourceLocation original;
        private final EnumDyeColor color;

        Recolored(ResourceLocation original, EnumDyeColor color) {
            this.original = original;
            this.color = color;
        }

        @Override
        public void loadTexture(IResourceManager resources) throws IOException {
            deleteGlTexture();
            try (IResource resource = resources.getResource(original)) {
                BufferedImage image = TextureUtil.readBufferedImage(resource.getInputStream());
                TextureUtil.uploadTextureImage(getGlTextureId(), recolor(image));
            }
        }

        private BufferedImage recolor(BufferedImage image) {
            int width = image.getWidth();
            int height = image.getHeight();
            int[] pixels = toGray(image.getRGB(0, 0, width, height, null, 0, width));
            float[] rgb = color.getColorComponentValues();
            for (int i = 0; i < pixels.length; i++) {
                int light = pixels[i] & 255;
                pixels[i] = pixels[i] & 0xFF000000 | (int) (rgb[0] * light) << 16 | (int) (rgb[1] * light) << 8 | (int) (rgb[2] * light);
            }
            BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            result.setRGB(0, 0, width, height, pixels, 0, width);
            return result;
        }
    }

    /** @return the same pixels without their color, with the brightest one made white */
    static int[] toGray(int[] pixels) {
        int brightest = 1;
        for (int pixel : pixels) {
            brightest = Math.max(brightest, pixel >>> 24 == 0 ? 0 : brightness(pixel));
        }
        int[] gray = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            gray[i] = pixels[i] & 0xFF000000 | Math.min(255, 255 * brightness(pixels[i]) / brightest) * 0x010101;
        }
        return gray;
    }

    private static int brightness(int pixel) {
        return Math.max(pixel >> 16 & 255, Math.max(pixel >> 8 & 255, pixel & 255));
    }
}
