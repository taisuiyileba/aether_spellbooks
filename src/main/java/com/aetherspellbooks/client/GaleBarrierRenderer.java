package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.GaleBarrier;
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
 * Renders Gale Barrier as a curved, double-sided translucent curtain of rushing Aether wind.
 */
public class GaleBarrierRenderer extends EntityRenderer<GaleBarrier> {
    private static final ResourceLocation TEXTURE = AetherSpellbooks.id("textures/entity/gale_barrier.png");
    private static final int SEGMENTS = 6;

    public GaleBarrierRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(GaleBarrier wall, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = wall.tickCount + partial;
        float life = Math.max(1f, wall.getLifetime());
        float appear = Mth.clamp(age / 5f, 0f, 1f);
        float vanish = Mth.clamp((life - age) / 6f, 0f, 1f);
        float alpha = Math.min(appear, vanish);
        if (alpha <= 0.02f) return;

        float width = wall.getWallWidth();
        float height = wall.getWallHeight() * (0.25f + 0.75f * appear);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-wall.getWallYaw()));

        // Primary scrolling translucent sky-cyan wind curtain.
        drawCurtain(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)),
                width, height, 0.45f, (age * 0.03f) % 1.0f, 130, 218, 255, (int) (180 * alpha));
        // Secondary subtle counter-drifting pale-cyan gust veil.
        drawCurtain(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)),
                width * 1.02f, height, 0.53f, 1.0f - ((age * 0.045f) % 1.0f), 210, 245, 255, (int) (105 * alpha));

        pose.popPose();
        super.render(wall, yaw, partial, pose, buffer, light);
    }

    private static void drawCurtain(PoseStack pose, VertexConsumer vc, float width, float height,
                                    float curveDepth, float uScroll, int r, int g, int b, int a) {
        Matrix4f m = pose.last().pose();
        float halfW = width * 0.5f;
        for (int i = 0; i < SEGMENTS; i++) {
            float t0 = i / (float) SEGMENTS;
            float t1 = (i + 1) / (float) SEGMENTS;
            float s0 = t0 * 2f - 1f;
            float s1 = t1 * 2f - 1f;
            float x0 = s0 * halfW;
            float x1 = s1 * halfW;
            float z0 = -curveDepth * s0 * s0;
            float z1 = -curveDepth * s1 * s1;
            float u0 = t0 + uScroll;
            float u1 = t1 + uScroll;

            // Front side
            RenderHelper.vertex(vc, m, x0, 0f, z0, u0, 1f, r, g, b, a);
            RenderHelper.vertex(vc, m, x1, 0f, z1, u1, 1f, r, g, b, a);
            RenderHelper.vertex(vc, m, x1, height, z1, u1, 0f, r, g, b, a);
            RenderHelper.vertex(vc, m, x0, height, z0, u0, 0f, r, g, b, a);
            // Back side (double-sided)
            RenderHelper.vertex(vc, m, x1, 0f, z1, u1, 1f, r, g, b, a);
            RenderHelper.vertex(vc, m, x0, 0f, z0, u0, 1f, r, g, b, a);
            RenderHelper.vertex(vc, m, x0, height, z0, u0, 0f, r, g, b, a);
            RenderHelper.vertex(vc, m, x1, height, z1, u1, 0f, r, g, b, a);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(GaleBarrier entity) {
        return TEXTURE;
    }
}
