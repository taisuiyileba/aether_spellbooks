package com.aetherspellbooks.client;

import com.aetherspellbooks.AetherSpellbooks;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/** Look up the baked mesh at render time so a resource reload replaces it. */
final class SpellEffectModels {
    static final ModelResourceLocation HOOK = ModelResourceLocation.standalone(AetherSpellbooks.id("effect/briar_hook"));
    static final ModelResourceLocation RUNNER = ModelResourceLocation.standalone(AetherSpellbooks.id("effect/briar_runner"));
    static final ModelResourceLocation THORN = ModelResourceLocation.standalone(AetherSpellbooks.id("effect/thorn_shard"));
    static final ModelResourceLocation CRIMSON = ModelResourceLocation.standalone(AetherSpellbooks.id("effect/crimson_bolt"));
    static final ModelResourceLocation HALO = ModelResourceLocation.standalone(AetherSpellbooks.id("effect/holy_halo"));

    private SpellEffectModels() {
    }

    /** Shrink the visual right in front of the camera lens without hiding launches or close catches. */
    static float cameraScale(Entity projectile, float partial) {
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = camera.distanceTo(projectile.getPosition(partial));
        return (float) Mth.smoothstep(Mth.clamp((distance - 0.25) / 0.85, 0, 1));
    }

    static void draw(ModelResourceLocation id, PoseStack pose, MultiBufferSource buffer, int light) {
        var minecraft = Minecraft.getInstance();
        var model = minecraft.getModelManager().getModel(id);
        minecraft.getItemRenderer().renderModelLists(model, ItemStack.EMPTY, light, OverlayTexture.NO_OVERLAY,
                pose, buffer.getBuffer(Sheets.cutoutBlockSheet()));
    }
}
