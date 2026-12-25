package com.michaelsebero.manytweaks.babies;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;

/** Called from code that {@link com.michaelsebero.manytweaks.core.ManyTweaksTransformer} inserts, on both sides. */
public final class BabyHooks {

    /** Only set by the client while it draws this mob. */
    private static Entity drawnAsAdult;

    private BabyHooks() { }

    public static void setDrawnAsAdult(Entity entity) {
        drawnAsAdult = entity;
    }

    public static boolean isDrawnAsAdult(Entity entity) {
        return entity != null && entity == drawnAsAdult;
    }

    @SuppressWarnings("unused")
    public static int growingAge(int age, Entity entity) {
        return age < 0 && isDrawnAsAdult(entity) ? 1 : age;
    }

    @SuppressWarnings("unused")
    public static boolean isChild(boolean child, Entity entity) {
        return child && !isDrawnAsAdult(entity);
    }

    @SuppressWarnings("unused")
    public static float hitboxScale(float scale, EntityAgeable entity) {
        return scale < 1.0F ? scale + (1.0F - scale) * BabyGrowth.hitboxProgress(entity) : scale;
    }
}
