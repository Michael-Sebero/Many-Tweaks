package com.michaelsebero.manytweaks.client;

import java.util.List;

import com.michaelsebero.manytweaks.cats.CatLoafing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelOcelot;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityOcelot;

public final class LoafPose {

    private static final float QUARTER_TURN = (float) Math.PI / 2.0F;

    private LoafPose() { }

    public static void receive(int entityId, boolean loafing) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            Entity entity = mc.world == null ? null : mc.world.getEntityByID(entityId);
            if (entity instanceof EntityOcelot) {
                CatLoafing.setClientLoafing((EntityOcelot) entity, loafing);
            }
        });
    }

    /**
     * Called by the living renderer right after setLivingAnimations, and changes the sitting pose that has just been set.
     * The model sets everything that is changed here again for the next cat.
     */
    @SuppressWarnings("unused")
    public static void apply(RenderLivingBase<?> renderer, EntityLivingBase entity) {
        ModelBase model = renderer.getMainModel();
        if (!(model instanceof ModelOcelot) || !(entity instanceof EntityOcelot) || !CatLoafing.isLoafing((EntityOcelot) entity)
                || entity.isSneaking() || entity.isSprinting() || model.boxList.size() < 8) {
            return;
        }
        List<ModelRenderer> parts = model.boxList;
        ModelRenderer head = parts.get(0);
        ModelRenderer body = parts.get(1);
        head.rotationPointY = 16.8F;
        head.rotationPointZ = -6.8F;
        body.rotateAngleX = QUARTER_TURN;
        body.rotationPointY = 16.0F;
        body.rotationPointZ = -10.0F;
        flatten(parts.get(2), QUARTER_TURN, 23.9F, 5.0F);
        flatten(parts.get(3), QUARTER_TURN, 23.8F, 12.5F);
        for (int leg = 4; leg < 8; leg++) {
            boolean back = leg < 6;
            flatten(parts.get(leg), back ? -QUARTER_TURN : QUARTER_TURN, back ? 20.9F : 23.9F, back ? 8.6F : -7.4F);
        }
    }

    /** Lays a leg or the tail on the ground along the body. Only the edges of the legs show from under it. */
    private static void flatten(ModelRenderer part, float angle, float y, float z) {
        part.rotateAngleX = angle;
        part.rotationPointY = y;
        part.rotationPointZ = z;
    }
}
