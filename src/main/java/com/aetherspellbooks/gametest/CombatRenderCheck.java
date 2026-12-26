package com.aetherspellbooks.gametest;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.HolyHalo;
import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASSpells;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.UUID;

/** ASB_RENDER_CHECK=combat. Record real casts from the side, then close up and in first person. */
final class CombatRenderCheck {
    private static final int LENGTH = 68;
    private static final int CAST = 20;
    private static ArmorStand camera;
    private static final int[] samples = new int[4];
    private static boolean returning;

    static void tick(Minecraft mc, MinecraftServer server, int tick) {
        int scene = (tick - 1) / LENGTH;
        int frame = (tick - 1) % LENGTH;
        int index = scene % 4;
        boolean close = scene >= 4;
        boolean slash = index == 3;
        boolean halo = index == 1;
        // Reopening the test save restores the last camera position. Keep the arena below build height.
        Vec3 field = new Vec3(0.5, 264, 0.5);
        UUID playerId = mc.player.getUUID();
        if (tick == 1) {
            camera = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            server.execute(() -> prepare(server, field));
        }
        if (scene >= 11) {
            mc.setCameraEntity(mc.player);
            if (!returning || java.util.Arrays.stream(samples).anyMatch(count -> count == 0)) {
                throw new IllegalStateException("Missing combat visuals " + java.util.Arrays.toString(samples) + ", return " + returning);
            }
            AetherSpellbooks.LOGGER.info("Combat casts complete. Client samples {}, returning halo {}", java.util.Arrays.toString(samples), returning);
            mc.stop();
            return;
        }
        AbstractSpell spell = switch (index) {
            case 0 -> ASSpells.THORN_SHARD.get();
            case 1 -> ASSpells.HOLY_HALO.get();
            case 2 -> ASSpells.CRIMSON_BOLT.get();
            default -> ASSpells.THORN_SLASH.get();
        };
        if (frame == 0) server.execute(() -> {
            server.overworld().getEntities(EntityType.HUSK, e -> e.getTags().contains("asb_nature_target")).forEach(Entity::discard);
            NatureRenderCheck.command(server, "item replace entity @p weapon.mainhand with aether_spellbooks:"
                    + (slash ? "hallowed_spellblade" : index == 2 ? "sanguine_spellblade" : halo ? "valkyrie_scepter" : "zanite_staff"));
            if (slash) {
                NatureRenderCheck.target(server, field.add(-1.7, 0, 2.9));
                NatureRenderCheck.target(server, field.add(1.7, 0, 2.9));
            } else {
                NatureRenderCheck.target(server, field.add(0, 0, -4.7));
                if (halo) NatureRenderCheck.target(server, field.add(0, 0, 0));
            }
            var player = server.getPlayerList().getPlayer(playerId);
            player.teleportTo(server.overworld(), field.x, field.y, field.z + 4.8, 180, halo ? 0 : 2);
        });
        if (scene >= 8 || (close && slash)) {
            mc.setCameraEntity(mc.player);
            if (scene >= 8) mc.options.hideGui = false;
        } else {
            Vec3 focus = field.add(0, slash ? 1 : 1.35, slash ? 3.3 : halo ? -0.7 : 0.2);
            Vec3 offset = slash ? new Vec3(4, 3.1, -3.8) : new Vec3(halo ? 7.5 : 6.6, 1.9, -1.4);
            if (close) {
                focus = field.add(0, 1.4, halo ? -5.6 : 0.6);
                offset = halo ? new Vec3(2.2, 1.35, 0.65) : new Vec3(2.9, 0.9, -1.4);
            }
            aim(mc, focus, offset);
        }
        if (frame == CAST) {
            var defaults = spell.getDefaultConfig();
            if (!spell.getSchoolType().getId().equals(defaults.schoolResource) || spell.getMaxLevel() != defaults.maxLevel
                    || spell.getSpellCooldown() != (int) (20 * defaults.cooldownInSeconds)) {
                throw new IllegalStateException("Unexpected synced configuration for " + spell.getSpellId());
            }
            AetherSpellbooks.LOGGER.info("Combat preview {} {} max level {} cooldown {} ticks {}", spell.getSpellId(),
                    spell.getSchoolType().getId(), spell.getMaxLevel(), spell.getSpellCooldown(),
                    spell.getUniqueInfo(3, mc.player).stream().map(c -> c.getString()).toList());
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                MagicData.getPlayerMagicData(player).setMana(500);
                if (!spell.attemptInitiateCast(player.getMainHandItem(), 3, player.level(), player, CastSource.COMMAND, false, "mainhand")) {
                    throw new IllegalStateException("Cannot cast " + spell.getSpellId());
                }
            });
        }
        if (frame >= CAST - 4 && frame <= CAST + (halo ? 41 : slash ? 25 : 15)) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e.getType() == ASEntities.THORN_SHARD.get()) samples[0]++;
                if (e instanceof HolyHalo ring) {
                    samples[1]++;
                    returning |= ring.isReturning();
                }
                if (e.getType() == ASEntities.CRIMSON_BOLT.get()) samples[2]++;
                if (e.getType() == ASEntities.THORN_ARC.get()) samples[3]++;
            }
            String name = String.format(Locale.ROOT, "asb_combat_%d_%s_%02d.png", scene, spell.getSpellResource().getPath(), frame);
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), ignored -> {});
        }
    }

    private static void prepare(MinecraftServer server, Vec3 origin) {
        String at = String.format(Locale.ROOT, "execute positioned %.1f %.1f %.1f run ", origin.x, origin.y, origin.z);
        NatureRenderCheck.command(server, at + "fill ~-16 ~ ~-13 ~12 ~16 ~18 minecraft:air");
        NatureRenderCheck.prepare(server, origin);
        for (String command : new String[]{
                "fill ~-15 ~-3 ~-12 ~4 ~-2 ~17 aether:holystone",
                "fill ~-15 ~-1 ~-12 ~4 ~-1 ~17 aether:aether_grass_block",
                "fill ~-14 ~ ~-5 ~-8 ~ ~14 aether:mossy_holystone",
                "fill ~-14 ~1 ~-5 ~-9 ~1 ~14 aether:holystone_bricks",
                "fill ~-14 ~2 ~-5 ~-9 ~2 ~14 aether:aether_grass_block",
                "place feature aether:skyroot_tree ~-11 ~3 ~-3",
                "place feature aether:golden_oak_tree ~-11 ~3 ~8",
                "place feature aether:skyroot_tree ~-6 ~ ~12",
                "place feature aether:skyroot_tree ~3 ~ ~13",
                "fill ~-9 ~ ~-4 ~-7 ~ ~10 aether:angelic_stone",
                "fill ~-7 ~ ~-3 ~-7 ~ ~9 aether:angelic_slab",
                "setblock ~-5 ~ ~6 aether:purple_flower", "setblock ~-4 ~ ~5 aether:white_flower",
                "setblock ~-3 ~ ~7 aether:berry_bush", "setblock ~-4 ~ ~8 aether:white_flower",
                "setblock ~-5 ~ ~-2 aether:berry_bush", "setblock ~-6 ~ ~4 aether:purple_flower",
                "setblock ~-4 ~ ~-1 aether:purple_flower", "setblock ~-6 ~ ~1 aether:white_flower",
                "fill ~-8 ~6 ~-4 ~-8 ~6 ~10 aether:angelic_stone"}) {
            NatureRenderCheck.command(server, at + command);
        }
        if (server.overworld().isEmptyBlock(BlockPos.containing(origin).below())) {
            throw new IllegalStateException("Combat preview arena did not load");
        }
        for (int z : new int[]{-3, 1, 5, 9}) {
            NatureRenderCheck.command(server, at + "fill ~-8 ~1 ~" + z + " ~-8 ~4 ~" + z + " aether:pillar");
            NatureRenderCheck.command(server, at + "setblock ~-8 ~5 ~" + z + " aether:pillar_top");
            NatureRenderCheck.command(server, at + "setblock ~-8 ~6 ~" + z + " aether:light_angelic_stone");
        }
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
