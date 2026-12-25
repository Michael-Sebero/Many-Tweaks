package com.michaelsebero.manytweaks.client;

import com.michaelsebero.manytweaks.ManyTweaksConfig;
import com.michaelsebero.manytweaks.babies.BabyGrowth;
import com.michaelsebero.manytweaks.babies.BabyHooks;
import com.michaelsebero.manytweaks.noclip.CreativeNoclip;
import com.michaelsebero.manytweaks.slimes.SlimeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.util.ResourceLocation;

/** Called from code that {@link com.michaelsebero.manytweaks.core.ManyTweaksTransformer} inserts. */
@SuppressWarnings("unused")
public final class ClientHooks {

    /** What is being drawn now, if a baby is involved. A renderer may draw another entity inside its own. */
    private static Drawing drawing;

    private ClientHooks() { }

    /**
     * A baby is drawn by telling its renderer, model and layers that it is an adult, then scaling the result. That gives
     * it proportional heads, and works for other mods because their own shrinking of babies is skipped.
     */
    public static void beforeDrawing(RenderManager manager, Entity entity, double x, double y, double z) {
        boolean baby = entity instanceof EntityLiving && ((EntityLiving) entity).isChild() && BabyGrowth.appliesTo(entity);
        if (!baby && drawing == null) {
            return;
        }
        drawing = new Drawing(baby ? entity : null, drawing);
        BabyHooks.setDrawnAsAdult(drawing.baby);
        if (baby && ((EntityLiving) entity).isChild()) {
            // The mod decides by itself what a child is, and may grow its young in its own way.
            drawing.baby = null;
            BabyHooks.setDrawnAsAdult(null);
        } else if (baby && !(manager.getEntityRenderObject(entity) instanceof RenderLivingBase)) {
            drawing.scaled = true;
            float scale = babyScale(entity);
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.scale(scale, scale, scale);
            GlStateManager.translate(-x, -y, -z);
        }
    }

    public static void afterDrawing() {
        if (drawing != null) {
            if (drawing.scaled) {
                GlStateManager.popMatrix();
            }
            drawing = drawing.outer;
            BabyHooks.setDrawnAsAdult(drawing == null ? null : drawing.baby);
        }
    }

    /** Scales inside the living renderer, so that name tags keep their size. */
    public static void scaleBaby(EntityLivingBase entity) {
        if (BabyHooks.isDrawnAsAdult(entity)) {
            float scale = babyScale(entity);
            GlStateManager.scale(scale, scale, scale);
        }
    }

    private static float babyScale(Entity entity) {
        float newborn = (float) ManyTweaksConfig.babyMobs.size * (entity instanceof EntityRabbit ? 2.0F / 3.0F : 0.5F);
        return grown(newborn, entity);
    }

    /** For the few places that still have to know that a mob drawn as an adult is a baby. */
    public static boolean isBaby(boolean child, Entity entity) {
        return child || BabyHooks.isDrawnAsAdult(entity);
    }

    /** Moves a factor that only applies to babies, such as the size of the shadow, towards 1 as the baby grows. */
    public static float grown(float factor, Entity entity) {
        return factor + (1.0F - factor) * BabyGrowth.progress(entity);
    }

    private static final class Drawing {

        private Entity baby;
        private boolean scaled;
        private final Drawing outer;

        Drawing(Entity baby, Drawing outer) {
            this.baby = baby;
            this.outer = outer;
        }
    }

    public static ResourceLocation entityTexture(ResourceLocation texture, Entity entity) {
        EnumDyeColor color = texture == null ? null : SlimeColors.get(entity);
        return color == null ? texture : SlimeTextures.recolor(texture, color);
    }

    public static double maxRenderDistanceSquared(double original, TileEntity tile) {
        if (tile instanceof TileEntityBanner && ManyTweaksConfig.banners.enabled) {
            double blocks = Minecraft.getMinecraft().gameSettings.renderDistanceChunks * 16.0;
            return Math.max(original, blocks * blocks);
        }
        return original;
    }

    /** Spectators inside a block see the terrain around them; anyone else sees only their own chunk section. */
    public static boolean seesThroughBlocks(boolean spectator) {
        return spectator || CreativeNoclip.isActive(Minecraft.getMinecraft().player);
    }
}
