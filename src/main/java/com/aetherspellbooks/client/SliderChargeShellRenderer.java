package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.SliderChargeShell;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Renders the spectral Slider monolith cube enveloping the caster during Slider Charge.
 * Anchors to the caster's interpolated position for lag-free motion and hides in local first-person view.
 */
public class SliderChargeShellRenderer extends EntityRenderer<SliderChargeShell> {
    private static final ResourceLocation TEXTURE = AetherSpellbooks.id("textures/entity/slider_shell.png");

    public SliderChargeShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SliderChargeShell shell, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        LivingEntity caster = shell.resolveCaster();
        Minecraft mc = Minecraft.getInstance();
        if (caster != null && caster == mc.player && mc.options.getCameraType().isFirstPerson()
                && mc.getCameraEntity() == mc.player) {
            return;
        }

        float age = shell.tickCount + partial;
        float duration = Math.max(1f, shell.getDuration());
        float fadeIn = Mth.clamp(age / 2.5f, 0f, 1f);
        float fadeOut = Mth.clamp((duration - age) / 2.5f, 0f, 1f);
        float alpha = Math.min(fadeIn, fadeOut);
        if (alpha <= 0.02f) return;

        pose.pushPose();
        if (caster != null) {
            Vec3 entityPos = shell.getPosition(partial);
            Vec3 casterPos = caster.getPosition(partial);
            pose.translate(casterPos.x - entityPos.x, casterPos.y - entityPos.y + caster.getBbHeight() * 0.52, casterPos.z - entityPos.z);
        } else {
            pose.translate(0, 1.0, 0);
        }

        pose.mulPose(Axis.YP.rotationDegrees(-shell.getChargeYaw()));
        float pulse = 1.0f + 0.04f * Mth.sin(age * 0.9f);
        float h = 0.82f * shell.getShellScale() * pulse;

        // Core spectral carved Slider monolith.
        drawCube(pose, buffer.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE)), h,
                210, 232, 255, (int) (195 * alpha));
        // Outer glowing cyan-violet kinetic shell aura.
        drawCube(pose, buffer.getBuffer(RenderType.eyes(TEXTURE)), h * 1.08f,
                125, 225, 255, (int) (120 * alpha));

        pose.popPose();
        super.render(shell, yaw, partial, pose, buffer, light);
    }

    private static void drawCube(PoseStack pose, VertexConsumer vc, float h, int r, int g, int b, int a) {
        Matrix4f m = pose.last().pose();
        // Front (+Z), Back (-Z), Right (+X), Left (-X), Top (+Y), Bottom (-Y)
        face(vc, m, -h, -h, h, h, -h, h, h, h, h, -h, h, h, r, g, b, a);
        face(vc, m, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, r, g, b, a);
        face(vc, m, h, -h, h, h, -h, -h, h, h, -h, h, h, h, r, g, b, a);
        face(vc, m, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, r, g, b, a);
        face(vc, m, -h, h, h, h, h, h, h, h, -h, -h, h, -h, r, g, b, a);
        face(vc, m, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, r, g, b, a);
    }

    private static void face(VertexConsumer vc, Matrix4f m,
                             float x0, float y0, float z0,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             int r, int g, int b, int a) {
        RenderHelper.vertex(vc, m, x0, y0, z0, 0f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, x1, y1, z1, 1f, 1f, r, g, b, a);
        RenderHelper.vertex(vc, m, x2, y2, z2, 1f, 0f, r, g, b, a);
        RenderHelper.vertex(vc, m, x3, y3, z3, 0f, 0f, r, g, b, a);
    }

    @Override
    public ResourceLocation getTextureLocation(SliderChargeShell entity) {
        return TEXTURE;
    }
}
