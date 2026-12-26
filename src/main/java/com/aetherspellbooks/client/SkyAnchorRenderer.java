package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.SkyAnchor;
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

public class SkyAnchorRenderer extends EntityRenderer<SkyAnchor> {
    private static final ResourceLocation RING = AetherSpellbooks.id("textures/entity/sky_anchor_ring.png");

    public SkyAnchorRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SkyAnchor anchor, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = anchor.tickCount + partial;
        float life = Math.max(1f, anchor.getLifetime());
        float fade = Math.min(Mth.clamp(age / 6f, 0f, 1f), Mth.clamp((life - age) / 10f, 0f, 1f));
        if (fade <= 0.02f) return;

        drawGroundRing(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(RING)),
                1.65f * fade, age * 1.8f, 0.04f, 235, 165, 255, (int) (220 * fade));
        drawGroundRing(pose, buffer.getBuffer(RenderType.eyes(RING)),
                1.85f * fade, -age * 1.1f, 0.055f, 255, 220, 145, (int) (145 * fade));

        VertexConsumer beam = buffer.getBuffer(RenderType.lightning());
        drawBeam(pose, beam, 0.14f * fade, 2.5f * fade, 0.85f, 0.42f, 0.96f, 0.42f * fade);
        drawBeam(pose, beam, 0.055f * fade, 2.5f * fade, 1.0f, 0.92f, 1.0f, 0.65f * fade);

        pose.pushPose();
        float bob = 1.60f + 0.14f * Mth.sin(age * 0.14f);
        pose.translate(0, bob, 0);
        pose.mulPose(Axis.YP.rotationDegrees(age * 3.8f));
        pose.mulPose(Axis.ZP.rotationDegrees(8f * Mth.sin(age * 0.1f)));
        Matrix4f cm = pose.last().pose();
        RenderHelper.octahedron(beam, cm, 0.34f * fade, 0.52f * fade, 215, 78, 245, (int) (235 * fade));
        RenderHelper.octahedron(beam, cm, 0.16f * fade, 0.28f * fade, 255, 240, 255, (int) (245 * fade));
        pose.popPose();

        super.render(anchor, yaw, partial, pose, buffer, light);
    }

    private static void drawGroundRing(PoseStack pose, VertexConsumer vc, float diameter, float spin,
                                       float y, int r, int g, int b, int a) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        Matrix4f m = pose.last().pose();
        float h = diameter * 0.5f;
        RenderHelper.vertex(vc, m, -h, y, -h, 0f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, -h, y, h, 0f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, h, y, h, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, h, y, -h, 1f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, -h, y, -h, 0f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, h, y, -h, 1f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, h, y, h, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, -h, y, h, 0f, 1f, r, g, b, a);
        pose.popPose();
    }

    private static void drawBeam(PoseStack pose, VertexConsumer vc, float w, float height,
                                 float r, float g, float b, float a) {
        Matrix4f m = pose.last().pose();
        for (int p = 0; p < 2; p++) {
            float x0 = p == 0 ? -w : 0;
            float x1 = p == 0 ? w : 0;
            float z0 = p == 0 ? 0 : -w;
            float z1 = p == 0 ? 0 : w;
            vc.vertex(m, x0, 0.05f, z0).color(r, g, b, a).endVertex();
            vc.vertex(m, x1, 0.05f, z1).color(r, g, b, a).endVertex();
            vc.vertex(m, x1, height, z1).color(r, g, b, 0f).endVertex();
            vc.vertex(m, x0, height, z0).color(r, g, b, 0f).endVertex();

            vc.vertex(m, x1, 0.05f, z1).color(r, g, b, a).endVertex();
            vc.vertex(m, x0, 0.05f, z0).color(r, g, b, a).endVertex();
            vc.vertex(m, x0, height, z0).color(r, g, b, 0f).endVertex();
            vc.vertex(m, x1, height, z1).color(r, g, b, 0f).endVertex();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SkyAnchor entity) {
        return RING;
    }
}
