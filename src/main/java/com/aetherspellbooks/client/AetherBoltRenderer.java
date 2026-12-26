package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.AetherBolt;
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

public class AetherBoltRenderer extends EntityRenderer<AetherBolt> {
    private static final ResourceLocation GLOW = AetherSpellbooks.id("textures/entity/thunder_glow.png");

    public AetherBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AetherBolt bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float scale = SpellEffectModels.cameraScale(bolt, partial);
        if (scale <= 0.001f) return;
        float age = bolt.tickCount + partial;
        boolean thorn = bolt.isThorn();
        Vec3 v = bolt.getDeltaMovement();
        float flightYaw = (float) Mth.atan2(v.x, v.z);
        float flightPitch = (float) -Mth.atan2(v.y, v.horizontalDistance());

        // Sleek tapered energy wake behind the bolt along -Z in flight space.
        pose.pushPose();
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotation(flightYaw));
        pose.mulPose(Axis.XP.rotation(flightPitch));
        drawWake(buffer.getBuffer(RenderType.lightning()), pose.last().pose(), thorn);

        // Faceted shard / ruby lance model spinning around its flight axis.
        pose.mulPose(Axis.ZP.rotationDegrees(age * (thorn ? 28 : -40)));
        if (thorn) pose.scale(1.15f, 1.15f, 1.15f);
        SpellEffectModels.draw(thorn ? SpellEffectModels.THORN : SpellEffectModels.CRIMSON, pose, buffer, LightTexture.FULL_BRIGHT);
        pose.popPose();

        // Compact core glint (avoids a large washed-out circle in first person).
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180f));
        float glow = scale * (thorn ? 0.48f : 0.62f + 0.08f * Mth.sin(age * 1.6f));
        pose.scale(glow, glow, glow);
        RenderHelper.quad(buffer.getBuffer(RenderType.eyes(GLOW)), pose.last(),
                thorn ? 155 : 255, thorn ? 235 : 32, thorn ? 75 : 64, thorn ? 110 : 145);
        pose.popPose();
        super.render(bolt, yaw, partial, pose, buffer, light);
    }

    private static void drawWake(VertexConsumer vc, Matrix4f m, boolean thorn) {
        float r = thorn ? 0.46f : 0.96f;
        float g = thorn ? 1.00f : 0.06f;
        float b = thorn ? 0.28f : 0.16f;
        float a = thorn ? 0.65f : 0.72f;
        float halfW = thorn ? 0.080f : 0.090f;
        float tailZ = thorn ? -1.25f : -1.35f;
        float headZ = 0.05f;
        // Crossed horizontal + vertical tapered fins, double-sided.
        for (int axis = 0; axis < 2; axis++) {
            float dx = axis == 0 ? halfW : 0f;
            float dy = axis == 1 ? halfW : 0f;
            vc.addVertex(m, -dx, -dy, headZ).setColor(r, g, b, a);
            vc.addVertex(m, dx, dy, headZ).setColor(r, g, b, a);
            vc.addVertex(m, 0f, 0f, tailZ).setColor(r, g, b, 0f);
            vc.addVertex(m, 0f, 0f, tailZ).setColor(r, g, b, 0f);

            vc.addVertex(m, dx, dy, headZ).setColor(r, g, b, a);
            vc.addVertex(m, -dx, -dy, headZ).setColor(r, g, b, a);
            vc.addVertex(m, 0f, 0f, tailZ).setColor(r, g, b, 0f);
            vc.addVertex(m, 0f, 0f, tailZ).setColor(r, g, b, 0f);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AetherBolt bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
