package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.AmbrosiumWellspring;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Renders Ambrosium Wellspring as a radiant golden consecration circle with a soft rising mist rim.
 */
public class AmbrosiumWellspringRenderer extends EntityRenderer<AmbrosiumWellspring> {
    private static final ResourceLocation RING = AetherSpellbooks.id("textures/entity/ambrosium_wellspring.png");
    private static final int RIM_SIDES = 18;

    public AmbrosiumWellspringRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AmbrosiumWellspring well, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = well.tickCount + partial;
        float life = Math.max(1f, well.getLifetime());
        float fade = Math.min(Mth.clamp(age / 8f, 0f, 1f), Mth.clamp((life - age) / 12f, 0f, 1f));
        if (fade <= 0.02f) return;

        float pulse = 0.96f + 0.04f * Mth.sin(age * Mth.TWO_PI / AmbrosiumWellspring.PULSE_INTERVAL);
        float radius = well.getRadius() * pulse;

        // 1. Primary golden consecration circle flush with ground.
        drawDisk(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(RING)),
                radius, age * 0.9f, 0.03f, 255, 216, 108, (int) (195 * fade));
        // 2. Counter-rotating cyan-gold remedy shimmer overlay.
        drawDisk(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(RING)),
                radius * 0.78f, -age * 1.4f, 0.045f, 125, 238, 250, (int) (115 * fade));

        // 3. Soft rising golden sanctuary veil around the circle perimeter.
        VertexConsumer veil = buffer.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        float veilHeight = 1.15f * fade;
        float baseAlpha = 0.24f * fade;
        for (int i = 0; i < RIM_SIDES; i++) {
            float a0 = i * Mth.TWO_PI / RIM_SIDES;
            float a1 = (i + 1) * Mth.TWO_PI / RIM_SIDES;
            float x0 = Mth.cos(a0) * radius;
            float z0 = Mth.sin(a0) * radius;
            float x1 = Mth.cos(a1) * radius;
            float z1 = Mth.sin(a1) * radius;

            // Outside
            veil.addVertex(m, x0, 0.04f, z0).setColor(1.0f, 0.84f, 0.34f, baseAlpha);
            veil.addVertex(m, x1, 0.04f, z1).setColor(1.0f, 0.84f, 0.34f, baseAlpha);
            veil.addVertex(m, x1, veilHeight, z1).setColor(0.55f, 0.95f, 1.0f, 0f);
            veil.addVertex(m, x0, veilHeight, z0).setColor(0.55f, 0.95f, 1.0f, 0f);
            // Inside
            veil.addVertex(m, x1, 0.04f, z1).setColor(1.0f, 0.84f, 0.34f, baseAlpha);
            veil.addVertex(m, x0, 0.04f, z0).setColor(1.0f, 0.84f, 0.34f, baseAlpha);
            veil.addVertex(m, x0, veilHeight, z0).setColor(0.55f, 0.95f, 1.0f, 0f);
            veil.addVertex(m, x1, veilHeight, z1).setColor(0.55f, 0.95f, 1.0f, 0f);
        }

        super.render(well, yaw, partial, pose, buffer, light);
    }

    private static void drawDisk(PoseStack pose, VertexConsumer vc, float radius, float spin,
                                 float y, int r, int g, int b, int a) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        Matrix4f m = pose.last().pose();
        RenderHelper.vertex(vc, m, -radius, y, -radius, 0f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, -radius, y, radius, 0f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, radius, y, radius, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, radius, y, -radius, 1f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, -radius, y, -radius, 0f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, radius, y, -radius, 1f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, radius, y, radius, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, -radius, y, radius, 0f, 1f, r, g, b, a);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(AmbrosiumWellspring entity) {
        return RING;
    }
}
