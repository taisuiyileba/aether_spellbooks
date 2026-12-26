package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.HolyHalo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders Holy Halo as a flight-aligned blazing discus of golden light:
 * a razor-thin filigree gold chakram core wrapped in double-sided additive light rings,
 * a counter-rotating inner sacred sigil, an apex flare, and a sweeping golden light ribbon trail.
 */
public class HolyHaloRenderer extends EntityRenderer<HolyHalo> {
    private static final ResourceLocation DISC = AetherSpellbooks.id("textures/entity/holy_halo_disc.png");
    private static final ResourceLocation GLOW = AetherSpellbooks.id("textures/entity/thunder_glow.png");

    public HolyHaloRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HolyHalo halo, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float scale = SpellEffectModels.cameraScale(halo, partial);
        if (scale <= 0.001f) return;

        Vec3 dir = halo.getRenderDirection(partial);
        float flightYaw = (float) Mth.atan2(dir.x, dir.z);
        float flightPitch = (float) -Mth.atan2(dir.y, dir.horizontalDistance());
        float turn = halo.turnProgress(partial);
        float pulse = halo.isTurning() ? Mth.sin(turn * Mth.PI) : 0f;
        float spin = halo.getSpinAngle(partial);
        float age = halo.tickCount + partial;
        float discScale = (1.08f + 0.24f * pulse) * scale;

        // 1. World-space golden light ribbon trailing behind the discus.
        renderTrail(halo, partial, dir, pose, buffer, scale);

        // 2. Subtle camera-facing golden corona bloom so it radiates light from every viewing angle.
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180f));
        float bloom = (1.05f + 0.65f * pulse) * scale;
        pose.scale(bloom, bloom, bloom);
        RenderHelper.quad(buffer.getBuffer(RenderType.eyes(GLOW)), pose.last(),
                255, 224, 118, (int) (105 + 85 * pulse));
        pose.popPose();

        // 3. Flight-aligned golden discus.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(flightYaw));
        pose.mulPose(Axis.XP.rotation(flightPitch));
        // Sleek aerodynamic discus bank with a subtle readability tilt so the ring reads from dead-behind too.
        float bank = (halo.isReturning() ? -15f : 13f) + 8f * pulse;
        pose.mulPose(Axis.ZP.rotationDegrees(bank));
        pose.mulPose(Axis.XP.rotationDegrees(7f + 4f * Mth.sin(age * 0.45f)));

        // Physical razor-thin golden filigree chakram mesh.
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(discScale, discScale, discScale);
        SpellEffectModels.draw(SpellEffectModels.HALO, pose, buffer, LightTexture.FULL_BRIGHT);
        pose.popPose();

        // Blazing double-sided outer golden light ring + sacred spokes in the disc's XZ plane.
        drawDiscLayer(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(DISC)),
                discScale * 1.38f, spin * 1.15f, 255, 245, 190, 235);
        drawDiscLayer(pose, buffer.getBuffer(RenderType.eyes(DISC)),
                discScale * 1.48f, -spin * 0.7f, 255, 215, 95, (int) (185 + 65 * pulse));

        // Expanding golden light ring during the apex hover/turn.
        if (pulse > 0.02f) {
            float flare = discScale * (1.25f + 0.95f * turn);
            drawDiscLayer(pose, buffer.getBuffer(RenderType.eyes(DISC)),
                    flare, spin * 1.6f, 255, 250, 200, (int) (210 * pulse));
        }

        pose.popPose();
        super.render(halo, yaw, partial, pose, buffer, light);
    }

    private static void drawDiscLayer(PoseStack pose, VertexConsumer consumer, float radius, float spinDeg,
                                      int r, int g, int b, int a) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(spinDeg));
        Matrix4f m = pose.last().pose();
        float h = radius * 0.5f;
        // Top face (+Y)
        RenderHelper.vertex(consumer, m, -h, 0.004f, -h, 0f, 0f, r, g, b, a);
        RenderHelper.vertex(consumer, m, -h, 0.004f, h, 0f, 1f, r, g, b, a);
        RenderHelper.vertex(consumer, m, h, 0.004f, h, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(consumer, m, h, 0.004f, -h, 1f, 0f, r, g, b, a);
        // Bottom face (-Y) so the luminous disc never culls from underneath.
        RenderHelper.vertex(consumer, m, -h, -0.004f, -h, 0f, 0f, r, g, b, a);
        RenderHelper.vertex(consumer, m, h, -0.004f, -h, 1f, 0f, r, g, b, a);
        RenderHelper.vertex(consumer, m, h, -0.004f, h, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(consumer, m, -h, -0.004f, h, 0f, 1f, r, g, b, a);
        pose.popPose();
    }

    private static void renderTrail(HolyHalo halo, float partial, Vec3 dir, PoseStack pose, MultiBufferSource buffer, float scale) {
        if (halo.trailHistory.size() < 2) return;
        Vec3 current = halo.getPosition(partial);
        List<Vec3> points = new ArrayList<>(halo.trailHistory.size() + 1);
        for (Vec3 p : halo.trailHistory) {
            points.add(p.subtract(current));
        }
        points.add(Vec3.ZERO);

        Vec3 upRef = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = dir.cross(upRef).normalize();
        // Slight bank matching the disc plane.
        Vec3 discUp = side.cross(dir).normalize();
        float bankRad = (halo.isReturning() ? -15f : 13f) * Mth.DEG_TO_RAD;
        Vec3 ribbonAxis = side.scale(Mth.cos(bankRad)).add(discUp.scale(Mth.sin(bankRad))).normalize();

        VertexConsumer vc = buffer.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        int count = points.size();
        // Outer amber-gold ribbon + narrow hot sunlit-gold core ribbon
        drawRibbon(vc, m, points, ribbonAxis, 0.44f * scale, 1.0f, 0.64f, 0.12f, 0.50f, count);
        drawRibbon(vc, m, points, ribbonAxis, 0.16f * scale, 1.0f, 0.90f, 0.48f, 0.78f, count);
    }

    private static void drawRibbon(VertexConsumer vc, Matrix4f m, List<Vec3> points, Vec3 axis,
                                   float halfWidth, float r, float g, float b, float maxAlpha, int count) {
        for (int i = 0; i < count - 1; i++) {
            float t0 = i / (float) (count - 1);
            float t1 = (i + 1) / (float) (count - 1);
            float w0 = halfWidth * t0;
            float w1 = halfWidth * t1;
            float a0 = maxAlpha * t0 * t0;
            float a1 = maxAlpha * t1 * t1;
            Vec3 p0 = points.get(i);
            Vec3 p1 = points.get(i + 1);
            Vec3 o0 = axis.scale(w0);
            Vec3 o1 = axis.scale(w1);

            // Top face
            vc.addVertex(m, (float) (p0.x - o0.x), (float) (p0.y - o0.y), (float) (p0.z - o0.z)).setColor(r, g, b, a0);
            vc.addVertex(m, (float) (p0.x + o0.x), (float) (p0.y + o0.y), (float) (p0.z + o0.z)).setColor(r, g, b, a0);
            vc.addVertex(m, (float) (p1.x + o1.x), (float) (p1.y + o1.y), (float) (p1.z + o1.z)).setColor(r, g, b, a1);
            vc.addVertex(m, (float) (p1.x - o1.x), (float) (p1.y - o1.y), (float) (p1.z - o1.z)).setColor(r, g, b, a1);
            // Bottom face (double-sided)
            vc.addVertex(m, (float) (p0.x + o0.x), (float) (p0.y + o0.y), (float) (p0.z + o0.z)).setColor(r, g, b, a0);
            vc.addVertex(m, (float) (p0.x - o0.x), (float) (p0.y - o0.y), (float) (p0.z - o0.z)).setColor(r, g, b, a0);
            vc.addVertex(m, (float) (p1.x - o1.x), (float) (p1.y - o1.y), (float) (p1.z - o1.z)).setColor(r, g, b, a1);
            vc.addVertex(m, (float) (p1.x + o1.x), (float) (p1.y + o1.y), (float) (p1.z + o1.z)).setColor(r, g, b, a1);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(HolyHalo halo) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
