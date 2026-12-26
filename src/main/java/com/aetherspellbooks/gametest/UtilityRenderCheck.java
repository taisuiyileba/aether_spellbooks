package com.aetherspellbooks.gametest;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.registry.ASBlocks;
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

import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

/** ASB_RENDER_CHECK=utility. Captures real in-game casts of the 5 utility & defense spells. */
final class UtilityRenderCheck {
    private static final int LENGTH = 52;
    private static final int CAST = 16;
    private static ArmorStand camera;
    private static final int[] samples = new int[5];

    static void tick(Minecraft mc, MinecraftServer server, int tick) {
        int scene = (tick - 1) / LENGTH;
        int frame = (tick - 1) % LENGTH;
        Vec3 field = new Vec3(0.5, 264, 0.5);
        UUID playerId = mc.player.getUUID();

        if (tick == 1) {
            camera = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
            server.execute(() -> prepare(server, field));
        }

        if (scene >= 5) {
            mc.setCameraEntity(mc.player);
            if (Arrays.stream(samples).anyMatch(c -> c == 0)) {
                throw new IllegalStateException("Missing utility spell visuals " + Arrays.toString(samples));
            }
            AetherSpellbooks.LOGGER.info("Utility render check complete. Client samples {}", Arrays.toString(samples));
            mc.stop();
            return;
        }

        AbstractSpell spell = switch (scene) {
            case 0 -> ASSpells.SLIDER_CHARGE.get();
            case 1 -> ASSpells.GALE_BARRIER.get();
            case 2 -> ASSpells.SKY_ANCHOR.get();
            case 3 -> ASSpells.AMBROSIUM_WELLSPRING.get();
            default -> ASSpells.AMBROSIUM_LANTERN.get();
        };

        if (frame == 0) {
            server.execute(() -> {
                var level = server.overworld();
                for (var type : new EntityType<?>[]{ASEntities.SLIDER_CHARGE_SHELL.get(), ASEntities.GALE_BARRIER.get(),
                        ASEntities.SKY_ANCHOR.get(), ASEntities.AMBROSIUM_WELLSPRING.get(), ASEntities.AMBROSIUM_LANTERN_ORB.get()}) {
                    level.getEntities(type, e -> true).forEach(Entity::discard);
                }
                level.getEntities(EntityType.HUSK, e -> e.getTags().contains("asb_nature_target")).forEach(Entity::discard);
                var player = server.getPlayerList().getPlayer(playerId);
                MagicData.getPlayerMagicData(player).getPlayerRecasts().removeRecast(spell.getSpellId());
                player.teleportTo(level, field.x, field.y, field.z + 3.5, 180, scene == 4 ? 4 : 0);
                if (scene == 0) {
                    NatureRenderCheck.target(server, field.add(0, 0, -2.5));
                }
            });
        }

        Vec3 focus = switch (scene) {
            case 0 -> field.add(0, 1.2, 0.5);
            case 1 -> field.add(0, 1.4, 1.3);
            case 2 -> field.add(0, 1.1, 3.5);
            case 3 -> field.add(0, 0.7, 3.5);
            default -> field.add(0, 1.4, -1.5);
        };
        Vec3 offset = switch (scene) {
            case 0 -> new Vec3(5.8, 2.2, 1.5);
            case 1 -> new Vec3(4.8, 1.8, -3.2);
            case 2 -> new Vec3(4.2, 1.8, 3.0);
            case 3 -> new Vec3(5.2, 3.4, 4.0);
            default -> new Vec3(5.5, 2.0, 2.2);
        };
        aim(mc, focus, offset);

        if (frame == CAST) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                MagicData.getPlayerMagicData(player).setMana(500);
                if (!spell.attemptInitiateCast(player.getMainHandItem(), 3, player.level(), player, CastSource.COMMAND, false, "mainhand")) {
                    throw new IllegalStateException("Cannot cast " + spell.getSpellId());
                }
            });
        }
        if (scene == 2 && frame == CAST + 4) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(playerId);
                player.teleportTo(server.overworld(), field.x - 2.2, field.y, field.z + 3.5, -90, 0);
            });
        }

        if (frame >= CAST && frame <= CAST + 28) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e.getType() == ASEntities.SLIDER_CHARGE_SHELL.get()) samples[0]++;
                if (e.getType() == ASEntities.GALE_BARRIER.get()) samples[1]++;
                if (e.getType() == ASEntities.SKY_ANCHOR.get()) samples[2]++;
                if (e.getType() == ASEntities.AMBROSIUM_WELLSPRING.get()) samples[3]++;
                if (e.getType() == ASEntities.AMBROSIUM_LANTERN_ORB.get()) samples[4]++;
            }
            if (scene == 4 && mc.level.getBlockState(BlockPos.containing(field.x, field.y + 1, field.z - 5)).is(ASBlocks.AMBROSIUM_LANTERN.get())) {
                samples[4]++;
            }
            int shotFrame = switch (scene) {
                case 0 -> CAST + 5;
                case 1 -> CAST + 10;
                case 2 -> CAST + 12;
                case 3 -> CAST + 22;
                default -> CAST + 6;
            };
            if (frame == shotFrame || (scene == 4 && frame == CAST + 18)) {
                String name = String.format(Locale.ROOT, "asb_utility_%d_%s_%02d.png", scene, spell.getSpellResource().getPath(), frame);
                Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), ignored -> {});
            }
        }
    }

    private static void prepare(MinecraftServer server, Vec3 origin) {
        String at = String.format(Locale.ROOT, "execute positioned %.1f %.1f %.1f run ", origin.x, origin.y, origin.z);
        NatureRenderCheck.command(server, at + "fill ~-12 ~ ~-10 ~12 ~12 ~12 minecraft:air");
        NatureRenderCheck.command(server, at + "fill ~-10 ~-2 ~-8 ~10 ~-1 ~10 aether:aether_grass_block");
        NatureRenderCheck.command(server, at + "fill ~-4 ~ ~-6 ~4 ~4 ~-6 aether:carved_stone");
        NatureRenderCheck.command(server, "time set noon");
        NatureRenderCheck.command(server, "gamerule doDaylightCycle false");
        NatureRenderCheck.command(server, "gamerule doMobSpawning false");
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
