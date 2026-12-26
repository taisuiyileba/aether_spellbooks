package com.aetherspellbooks.gametest;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.spells.ASSpellAnimations;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.render.animation.AnimationHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * ASB_RENDER_CHECK=animations. Verifies every Aether Spellbooks animation resolves in PlayerAnimationRegistry,
 * exercises real server-to-client instant & long casts, and captures unobstructed 3/4 third-person close-ups
 * of the custom and upgraded spell poses for visual review.
 */
final class AnimationRenderCheck {
    private record PoseShot(String label, AnimationHolder holder, int captureFrame) {
    }

    private static final List<PoseShot> POSES = List.of(
            new PoseShot("slider_charge_rush", ASSpellAnimations.SLIDER_CHARGE_RUSH, 4),
            new PoseShot("gale_barrier_fortify", SpellAnimations.ANIMATION_LONG_CAST_FINISH, 2),
            new PoseShot("wellspring_fortify", SpellAnimations.ANIMATION_LONG_CAST, 10),
            new PoseShot("lantern_slash", SpellAnimations.SLASH_ANIMATION, 4),
            new PoseShot("aercloud_hop", ASSpellAnimations.AERCLOUD_STEP_HOP, 4),
            new PoseShot("whirlwind_swirl", ASSpellAnimations.AETHER_WHIRLWIND_SWIRL, 6),
            new PoseShot("cloud_sentinels", ASSpellAnimations.CLOUD_SENTINELS_BECKON, 4),
            new PoseShot("sky_call_channel", ASSpellAnimations.SKY_CALL_CHANNEL, 8),
            new PoseShot("sky_call_descend", ASSpellAnimations.SKY_CALL_DESCEND, 4),
            new PoseShot("aerwhale_channel", ASSpellAnimations.AERWHALE_SONG_CHANNEL, 12),
            new PoseShot("frost_bat", ASSpellAnimations.FROST_BAT_STRIKE, 5),
            new PoseShot("stone_hurl", ASSpellAnimations.STONE_HURL, 5),
            new PoseShot("moa_call", ASSpellAnimations.MOA_CALL_CHANNEL, 8),
            new PoseShot("valkyrie_lunge", ASSpellAnimations.VALKYRIE_LUNGE_STAB, 8)
    );

    private static final int POSE_LEN = 18;
    private static final int LIVE_LEN = 36;
    private static ArmorStand camera;
    private static boolean verifiedRegistry;
    private static int captured;

    static void tick(Minecraft mc, MinecraftServer server, int tick) {
        Vec3 stage = new Vec3(0.5, 264, 0.5);
        UUID playerId = mc.player.getUUID();

        if (tick == 1) {
            verifyRegistry();
            camera = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            server.execute(() -> {
                String at = String.format(Locale.ROOT, "execute positioned %.1f %.1f %.1f run ", stage.x, stage.y, stage.z);
                NatureRenderCheck.command(server, at + "fill ~-8 ~ ~-8 ~8 ~8 ~8 minecraft:air");
                NatureRenderCheck.command(server, at + "fill ~-6 ~-2 ~-6 ~6 ~-1 ~6 aether:aether_grass_block");
                NatureRenderCheck.command(server, "time set noon");
                NatureRenderCheck.command(server, "gamerule doDaylightCycle false");
                NatureRenderCheck.command(server, "gamerule doMobSpawning false");
                NatureRenderCheck.command(server, "item replace entity @p weapon.mainhand with aether_spellbooks:zanite_staff");
                var player = server.getPlayerList().getPlayer(playerId);
                player.teleportTo(server.overworld(), stage.x, stage.y, stage.z, 0, 0);
            });
        }

        // Keep player planted facing south (yaw 0) with camera at a crisp 3/4 front-right angle
        Vec3 playerFocus = mc.player.position().add(0, 1.05, 0);
        aim(mc, playerFocus, new Vec3(-2.1, 0.45, 2.7));

        int posesEnd = 10 + POSES.size() * POSE_LEN;
        if (tick < 10) {
            return;
        }
        if (tick < posesEnd) {
            int rel = tick - 10;
            int idx = rel / POSE_LEN;
            int frame = rel % POSE_LEN;
            PoseShot shot = POSES.get(idx);
            if (frame == 0) {
                AnimationHelper.cancelPlayerAnimation(mc.player);
            } else if (frame == 2) {
                ResourceLocation id = shot.holder().getForPlayer().orElseThrow();
                AnimationHelper.animatePlayerStart(mc.player, id);
            } else if (frame == 2 + shot.captureFrame()) {
                String name = String.format(Locale.ROOT, "asb_anim_%02d_%s.png", idx, shot.label());
                Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), ignored -> {});
                captured++;
            }
            return;
        }

        // End-to-end live server->client cast check (LONG cast charge + finish bloom on Ambrosium Wellspring)
        int liveTick = tick - posesEnd;
        if (liveTick == 0) {
            AnimationHelper.cancelPlayerAnimation(mc.player);
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                player.teleportTo(server.overworld(), stage.x, stage.y, stage.z, 0, 0);
                MagicData.getPlayerMagicData(player).setMana(500);
                AbstractSpell spell = ASSpells.AMBROSIUM_WELLSPRING.get();
                if (!spell.attemptInitiateCast(player.getMainHandItem(), 3, player.level(), player, CastSource.COMMAND, false, "mainhand")) {
                    throw new IllegalStateException("Live cast failed for " + spell.getSpellId());
                }
            });
        } else if (liveTick == 10) {
            Screenshot.grab(mc.gameDirectory, "asb_anim_live_wellspring_charge.png", mc.getMainRenderTarget(), ignored -> {});
            captured++;
        } else if (liveTick == 20) {
            Screenshot.grab(mc.gameDirectory, "asb_anim_live_wellspring_bloom.png", mc.getMainRenderTarget(), ignored -> {});
            captured++;
        } else if (liveTick >= LIVE_LEN) {
            mc.setCameraEntity(mc.player);
            if (!verifiedRegistry || captured < POSES.size() + 2) {
                throw new IllegalStateException("Animation check incomplete: captured=" + captured);
            }
            AetherSpellbooks.LOGGER.info("Animation render check complete. Verified all spells & captured {} poses.", captured);
            mc.stop();
        }
    }

    private static void verifyRegistry() {
        for (AnimationHolder holder : ASSpellAnimations.ALL_CUSTOM) {
            ResourceLocation id = holder.getForPlayer().orElseThrow();
            if (PlayerAnimationRegistry.getAnimation(id) == null) {
                throw new IllegalStateException("Missing custom PlayerAnimator animation: " + id);
            }
        }
        for (var entry : ASSpells.SPELLS.getEntries()) {
            AbstractSpell spell = entry.get();
            checkHolder(spell, "start", spell.getCastStartAnimation());
            checkHolder(spell, "finish", spell.getCastFinishAnimation());
        }
        verifiedRegistry = true;
        AetherSpellbooks.LOGGER.info("Verified all {} custom animations and {} registered spells in PlayerAnimationRegistry.",
                ASSpellAnimations.ALL_CUSTOM.size(), ASSpells.SPELLS.getEntries().size());
    }

    private static void checkHolder(AbstractSpell spell, String phase, AnimationHolder holder) {
        holder.getForPlayer().ifPresent(id -> {
            if (PlayerAnimationRegistry.getAnimation(id) == null) {
                throw new IllegalStateException("Spell " + spell.getSpellId() + " " + phase + " animation missing in PlayerAnimationRegistry: " + id);
            }
        });
    }

    private static void aim(Minecraft mc, Vec3 focus, Vec3 offset) {
        Vec3 eye = focus.add(offset);
        float yaw = (float) (-Mth.atan2(-offset.x, -offset.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (Mth.atan2(offset.y, offset.horizontalDistance()) * Mth.RAD_TO_DEG);
        camera.moveTo(eye.x, eye.y - camera.getEyeHeight(), eye.z, yaw, pitch);
        camera.setYHeadRot(yaw);
        camera.yHeadRotO = yaw;
        camera.setOldPosAndRot();
        if (mc.getCameraEntity() != camera) mc.setCameraEntity(camera);
    }
}
