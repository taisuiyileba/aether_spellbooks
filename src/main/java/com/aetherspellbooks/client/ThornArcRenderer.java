package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.ThornArc;
import com.aetherspellbooks.spells.ThornSlashSpell;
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
import org.joml.Matrix4f;

/**
 * Renders Thorn Slash as a swift, crescent-tapered venomous briar wave:
 * a non-self-intersecting dynamic sweeping ribbon matched to the horizontal swing animation,
 * a tilted dimensional rim fin so first-person views keep bold silhouette depth,
 * and sleek tangential briar darts flinging off the cutting edge.
 */
public class ThornArcRenderer extends EntityRenderer<ThornArc> {
    private static final ResourceLocation EDGE = AetherSpellbooks.id("textures/entity/thorn_arc.png");
    private static final int SEGMENTS = 28;
    private static final float VISUAL_HALF_ANGLE = ThornSlashSpell.HALF_ANGLE + 4f;
    private static final float[] THORN_SLOTS = {0.17f, 0.32f, 0.48f, 0.63f, 0.77f, 0.89f};
    private static final float[] THORN_Y_OFFSETS = {0.06f, -0.05f, 0.08f, -0.04f, 0.05f, -0.03f};
    private static final float[] THORN_PITCH = {-6f, 7f, -4f, 8f, -5f, 4f};

    public ThornArcRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ThornArc arc, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float age = arc.tickCount + partial;
        if (age > ThornArc.DURATION + 0.5f) {
            return;
        }

        // Right-handed ONE_HANDED_HORIZONTAL_SWING_ANIMATION swings from caster's left (+X) to right (-X).
        // Left-handed mirrors from right (-X) to left (+X).
        int sweepSign = arc.isLeftHanded() ? 1 : -1;

        float expandT = Mth.clamp(age / 4.4f, 0f, 1f);
        float expand = 1f - (1f - expandT) * (1f - expandT) * (1f - expandT);

        float headT = Mth.clamp((age + 0.18f) / 2.75f, 0f, 1f);
        float uHead = 1f - (float) Math.pow(1f - headT, 2.35);
        float tailT = Mth.clamp((age - 1.30f) / 6.10f, 0f, 1f);
        float uTail = tailT * tailT;
        if (uHead <= uTail + 0.004f) {
            return;
        }

        float globalFade = Mth.clamp((ThornArc.DURATION - 0.15f - age) / 3.0f, 0f, 1f);
        float arcSpanScale = Mth.clamp((uHead - uTail) / 0.58f, 0.24f, 1f);
        float radiusScale = 0.86f + 0.16f * expand;
        float baseOuterR = (ThornSlashSpell.REACH - 0.06f) * radiusScale;

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-arc.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(arc.getXRot()));
        // Subtle natural slash cant: high on the wind-up side, dipping slightly through the follow-through.
        pose.mulPose(Axis.ZP.rotationDegrees(-11f * sweepSign));
        // Slight forward surge so the arc cleaves decisively ahead of the caster.
        pose.translate(0f, 0f, 0.22f + 0.22f * expand);

        // 1. Sleek tangential briar thorns flinging off the outer cutting edge in the wake of the blade tip.
        renderSweptThorns(pose, buffer, age, sweepSign, baseOuterR, globalFade);

        Matrix4f m = pose.last().pose();
        float bodyFade = globalFade * (0.62f + 0.38f * arcSpanScale);

        // 2. Main crescent slash body (rich dark-briar vines & translucent emerald wake, strictly rInner <= rOuter).
        drawCrescentRibbon(buffer.getBuffer(RenderType.entityTranslucentEmissive(EDGE)), m,
                uTail, uHead, sweepSign, baseOuterR, 1.92f * radiusScale,
                0.05f, -0.07f, 0.0f, 1.0f,
                255, 255, 255, (int) (245 * bodyFade), arcSpanScale, globalFade);

        // 3. Tight blazing outer cutting edge glow (additive only along the razor rim so the dark vine spine stays crisp).
        drawCrescentRibbon(buffer.getBuffer(RenderType.eyes(EDGE)), m,
                uTail, uHead, sweepSign, baseOuterR + 0.06f, 0.52f * radiusScale,
                0.05f, 0.01f, 0.0f, 0.28f,
                220, 255, 140, (int) (170 * bodyFade), arcSpanScale, globalFade);

        // 4. Tilted dimensional cutting-edge fin: gives bold blade volume from eye-level first-person angles
        // without washing out the mid-blade briar contrast.
        drawDimensionalFin(buffer.getBuffer(RenderType.entityTranslucentEmissive(EDGE)), m,
                uTail, uHead, sweepSign, baseOuterR - 0.05f,
                0.24f * radiusScale, 0.38f * radiusScale,
                245, 255, 200, (int) (185 * bodyFade), arcSpanScale, globalFade);
        drawDimensionalFin(buffer.getBuffer(RenderType.eyes(EDGE)), m,
                uTail, uHead, sweepSign, baseOuterR + 0.01f,
                0.13f * radiusScale, 0.14f * radiusScale,
                215, 255, 135, (int) (125 * bodyFade), arcSpanScale, globalFade);

        pose.popPose();
        super.render(arc, yaw, partial, pose, buffer, light);
    }

    private static void renderSweptThorns(PoseStack pose, MultiBufferSource buffer, float age,
                                          int sweepSign, float baseOuterR, float globalFade) {
        for (int i = 0; i < THORN_SLOTS.length; i++) {
            float tPos = THORN_SLOTS[i];
            // Align each thorn's emergence with the moment the sweeping blade head reaches tPos.
            float arriveAge = 2.75f * (1f - (float) Math.pow(1f - tPos, 1.0 / 2.35)) - 0.18f;
            float local = age - arriveAge;
            if (local <= 0.02f || local >= 3.5f) {
                continue;
            }
            float pop = Mth.clamp(local / 0.50f, 0f, 1f);
            float vanish = Mth.clamp((3.5f - local) / 2.0f, 0f, 1f);
            float size = Mth.sin(pop * Mth.HALF_PI) * vanish * globalFade;
            if (size <= 0.03f) {
                continue;
            }

            // Launch right off the outer razor rim and fling forward-outward along the cut.
            float slideT = Mth.clamp(tPos + local * 0.028f, 0.05f, 0.99f);
            float angleDeg = sweepSign * (2f * slideT - 1f) * VISUAL_HALF_ANGLE;
            float r = baseOuterR + 0.02f + local * 0.16f;
            float y = THORN_Y_OFFSETS[i] * size + local * 0.018f * (i % 2 == 0 ? 1f : -1f);

            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(angleDeg));
            pose.translate(0f, y, r);
            // Point the sleek thorn dart tangentially along the sweep direction, flared ~24 deg outward.
            pose.mulPose(Axis.YP.rotationDegrees(sweepSign * (66f - local * 4.5f)));
            pose.mulPose(Axis.XP.rotationDegrees(THORN_PITCH[i]));
            pose.mulPose(Axis.ZP.rotationDegrees(sweepSign * (22f + i * 37f + local * 18f)));

            float lengthScale = size * (0.92f + 0.18f * Mth.sin(tPos * Mth.PI) + local * 0.07f);
            float widthScale = size * (0.50f - 0.10f * (1f - vanish));
            pose.scale(widthScale, widthScale * 0.82f, lengthScale);
            SpellEffectModels.draw(SpellEffectModels.THORN, pose, buffer, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
    }

    private static float crescentEnvelope(float s) {
        if (s <= 0f || s >= 1f) {
            return 0f;
        }
        // Razor-sharp scimitar silhouette: needle-thin at both ends, bold asymmetric belly toward the leading blade.
        float v = (float) Math.pow(s, 0.78) * (float) Math.pow(1f - s, 0.62) * 2.65f;
        return Mth.clamp(v, 0f, 1f);
    }

    private static void drawCrescentRibbon(VertexConsumer out, Matrix4f m,
                                           float uTail, float uHead, int sweepSign,
                                           float baseOuterR, float maxWidth,
                                           float yOuter, float yInner, float vOuter, float vInner,
                                           int r, int g, int b, int maxAlpha,
                                           float arcSpanScale, float globalFade) {
        if (maxAlpha <= 2) {
            return;
        }
        for (int i = 0; i < SEGMENTS; i++) {
            float s0 = i / (float) SEGMENTS;
            float s1 = (i + 1f) / SEGMENTS;
            emitCrescentQuad(out, m, uTail, uHead, s0, s1, sweepSign, baseOuterR, maxWidth,
                    yOuter, yInner, vOuter, vInner, r, g, b, maxAlpha, arcSpanScale, globalFade, false);
            emitCrescentQuad(out, m, uTail, uHead, s0, s1, sweepSign, baseOuterR, maxWidth,
                    yOuter, yInner, vOuter, vInner, r, g, b, maxAlpha, arcSpanScale, globalFade, true);
        }
    }

    private static void emitCrescentQuad(VertexConsumer out, Matrix4f m,
                                         float uTail, float uHead, float s0, float s1, int sweepSign,
                                         float baseOuterR, float maxWidth,
                                         float yOuter, float yInner, float vOuter, float vInner,
                                         int r, int g, int b, int maxAlpha,
                                         float arcSpanScale, float globalFade, boolean flip) {
        if (!flip) {
            crescentVertex(out, m, uTail, uHead, s0, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
            crescentVertex(out, m, uTail, uHead, s0, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            crescentVertex(out, m, uTail, uHead, s1, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            crescentVertex(out, m, uTail, uHead, s1, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
        } else {
            crescentVertex(out, m, uTail, uHead, s1, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
            crescentVertex(out, m, uTail, uHead, s1, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            crescentVertex(out, m, uTail, uHead, s0, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            crescentVertex(out, m, uTail, uHead, s0, sweepSign, baseOuterR, maxWidth, yOuter, yInner, vOuter, vInner, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
        }
    }

    private static void crescentVertex(VertexConsumer out, Matrix4f m,
                                       float uTail, float uHead, float s, int sweepSign,
                                       float baseOuterR, float maxWidth,
                                       float yOuter, float yInner, float vOuter, float vInner,
                                       boolean outer, int r, int g, int b, int maxAlpha,
                                       float arcSpanScale, float globalFade) {
        float t = Mth.lerp(s, uTail, uHead);
        float shape = crescentEnvelope(s);
        float width = maxWidth * shape * arcSpanScale * (0.48f + 0.52f * globalFade);
        float rOuter = baseOuterR + 0.14f * shape;
        float radius = outer ? rOuter : Math.max(0.25f, rOuter - width);
        float angle = sweepSign * (2f * t - 1f) * VISUAL_HALF_ANGLE * Mth.DEG_TO_RAD;
        float y = outer ? yOuter * shape : yInner * shape;
        float alphaWeight = Mth.clamp(shape * 1.45f, 0f, 1f);
        RenderHelper.vertex(out, m, radius * Mth.sin(angle), y, radius * Mth.cos(angle),
                s, outer ? vOuter : vInner, r, g, b, (int) (maxAlpha * alphaWeight));
    }

    private static void drawDimensionalFin(VertexConsumer out, Matrix4f m,
                                           float uTail, float uHead, int sweepSign,
                                           float rimR, float halfHeight, float radialDepth,
                                           int r, int g, int b, int maxAlpha,
                                           float arcSpanScale, float globalFade) {
        if (maxAlpha <= 2) {
            return;
        }
        for (int i = 0; i < SEGMENTS; i++) {
            float s0 = i / (float) SEGMENTS;
            float s1 = (i + 1f) / SEGMENTS;
            emitFinQuad(out, m, uTail, uHead, s0, s1, sweepSign, rimR, halfHeight, radialDepth, r, g, b, maxAlpha, arcSpanScale, globalFade, false);
            emitFinQuad(out, m, uTail, uHead, s0, s1, sweepSign, rimR, halfHeight, radialDepth, r, g, b, maxAlpha, arcSpanScale, globalFade, true);
        }
    }

    private static void emitFinQuad(VertexConsumer out, Matrix4f m,
                                    float uTail, float uHead, float s0, float s1, int sweepSign,
                                    float rimR, float halfHeight, float radialDepth,
                                    int r, int g, int b, int maxAlpha,
                                    float arcSpanScale, float globalFade, boolean flip) {
        if (!flip) {
            finVertex(out, m, uTail, uHead, s0, sweepSign, rimR, halfHeight, radialDepth, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
            finVertex(out, m, uTail, uHead, s0, sweepSign, rimR, halfHeight, radialDepth, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            finVertex(out, m, uTail, uHead, s1, sweepSign, rimR, halfHeight, radialDepth, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            finVertex(out, m, uTail, uHead, s1, sweepSign, rimR, halfHeight, radialDepth, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
        } else {
            finVertex(out, m, uTail, uHead, s1, sweepSign, rimR, halfHeight, radialDepth, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
            finVertex(out, m, uTail, uHead, s1, sweepSign, rimR, halfHeight, radialDepth, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            finVertex(out, m, uTail, uHead, s0, sweepSign, rimR, halfHeight, radialDepth, false, r, g, b, maxAlpha, arcSpanScale, globalFade);
            finVertex(out, m, uTail, uHead, s0, sweepSign, rimR, halfHeight, radialDepth, true, r, g, b, maxAlpha, arcSpanScale, globalFade);
        }
    }

    private static void finVertex(VertexConsumer out, Matrix4f m,
                                  float uTail, float uHead, float s, int sweepSign,
                                  float rimR, float halfHeight, float radialDepth,
                                  boolean topEdge, int r, int g, int b, int maxAlpha,
                                  float arcSpanScale, float globalFade) {
        float t = Mth.lerp(s, uTail, uHead);
        float shape = crescentEnvelope(s);
        float scale = shape * arcSpanScale * (0.5f + 0.5f * globalFade);
        float rTop = rimR + 0.10f * shape;
        float rBot = Math.max(0.25f, rTop - radialDepth * scale);
        float radius = topEdge ? rTop : rBot;
        float y = topEdge ? halfHeight * scale : -halfHeight * 0.85f * scale;
        float angle = sweepSign * (2f * t - 1f) * VISUAL_HALF_ANGLE * Mth.DEG_TO_RAD;
        float alphaWeight = Mth.clamp(shape * 1.35f, 0f, 1f);
        RenderHelper.vertex(out, m, radius * Mth.sin(angle), y, radius * Mth.cos(angle),
                s, topEdge ? 0.04f : 0.72f, r, g, b, (int) (maxAlpha * alphaWeight));
    }

    @Override
    public ResourceLocation getTextureLocation(ThornArc arc) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
