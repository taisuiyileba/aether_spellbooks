package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.SkyAnchor;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.util.ASFx;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.PlayerRecasts;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * First cast plants a floating Gravitite anchor at the caster's position.
 * Recasting before it expires snaps the caster straight back to the anchor, clearing fall momentum
 * and granting brief Slow Falling—ideal for island leaps and aggressive skirmishes.
 */
public class SkyAnchorSpell extends AetherSpell {
    public static final int RECALL_SLOW_FALL_TICKS = 60;

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.ENDER_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(18)
            .build();

    public SkyAnchorSpell() {
        super("sky_anchor");
        this.baseManaCost = 40;
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 1;
        this.spellPowerPerLevel = 0;
        this.castTime = 0;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST_FINISH;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME);
    }

    @Override
    public int getRecastCount(int spellLevel, @Nullable LivingEntity entity) {
        return 2;
    }

    public static int getDurationTicks(int spellLevel) {
        return (15 + 5 * spellLevel) * 20;
    }

    public static float getMaxRange(int spellLevel) {
        return 48f + 16f * spellLevel;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getDurationTicks(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(getMaxRange(spellLevel), 0)),
                Component.translatable("ui.aether_spellbooks.slow_fall", Utils.timeFromTicks(RECALL_SLOW_FALL_TICKS, 1))
        );
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity entity, MagicData playerMagicData) {
        if (!level.isClientSide && entity instanceof ServerPlayer player
                && playerMagicData.getPlayerRecasts().hasRecastForSpell(getSpellId())) {
            SkyAnchor anchor = SkyAnchor.findFor(player);
            if (anchor == null || anchor.level() != level) {
                player.displayClientMessage(Component.translatable("message.aether_spellbooks.sky_anchor.missing")
                        .withStyle(ChatFormatting.RED), true);
                playerMagicData.getPlayerRecasts().removeRecast(getSpellId());
                return false;
            }
            if (anchor.position().distanceTo(player.position()) > anchor.getMaxRange()) {
                player.displayClientMessage(Component.translatable("message.aether_spellbooks.sky_anchor.out_of_range")
                        .withStyle(ChatFormatting.RED), true);
                return false;
            }
            if (recallPosition(level, player, anchor) == null) {
                player.displayClientMessage(Component.translatable("message.aether_spellbooks.sky_anchor.blocked")
                        .withStyle(ChatFormatting.RED), true);
                return false;
            }
        }
        return super.checkPreCastConditions(level, spellLevel, entity, playerMagicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            boolean recalling = false;
            if (caster instanceof ServerPlayer) {
                PlayerRecasts recasts = playerMagicData.getPlayerRecasts();
                if (recasts.hasRecastForSpell(getSpellId())) {
                    recalling = true;
                } else {
                    int duration = getDurationTicks(spellLevel);
                    recasts.addRecast(new RecastInstance(getSpellId(), spellLevel, 2, duration, castSource, null), playerMagicData);
                }
            } else if (SkyAnchor.findFor(caster) != null) {
                recalling = true;
            }

            if (recalling) {
                recallToAnchor(server, caster, playerMagicData);
            } else {
                placeAnchor(server, spellLevel, caster);
            }
        }
        super.onCast(level, spellLevel, caster, castSource, playerMagicData);
    }

    private void placeAnchor(ServerLevel server, int spellLevel, LivingEntity caster) {
        int duration = getDurationTicks(spellLevel);
        float maxRange = getMaxRange(spellLevel);
        SkyAnchor anchor = new SkyAnchor(server, caster, duration, maxRange);
        server.addFreshEntity(anchor);

        Vec3 pos = anchor.position();
        ASFx.blastwave(server, ASFx.GRAVITITE_PINK, pos, 1.8f);
        ASFx.ring(server, ASParticles.GRAVITY_MOTE.get(), pos.add(0, 0.25, 0), 0.7, 16, 0.1);
        server.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
    }

    @Nullable
    private Vec3 recallPosition(Level level, LivingEntity caster, SkyAnchor anchor) {
        Vec3 origin = anchor.position();
        // Allow intentionally airborne anchors, but only divert to supported positions.
        if (fits(level, caster, origin)) return origin;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = anchor.blockPosition().relative(side);
            Vec3 next = Vec3.atBottomCenterOf(pos);
            if (level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    && next.distanceTo(caster.position()) <= anchor.getMaxRange()
                    && fits(level, caster, next)) return next;
        }
        return null;
    }

    private boolean fits(Level level, LivingEntity caster, Vec3 pos) {
        var box = caster.getDimensions(Pose.STANDING).makeBoundingBox(pos);
        return box.minY >= level.getMinBuildHeight() && box.maxY <= level.getMaxBuildHeight()
                && level.getWorldBorder().isWithinBounds(box) && level.noCollision(caster, box)
                && !level.containsAnyLiquid(box);
    }

    private void recallToAnchor(ServerLevel server, LivingEntity caster, MagicData magicData) {
        SkyAnchor anchor = SkyAnchor.findFor(caster);
        if (anchor == null || anchor.level() != server) {
            if (caster instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.aether_spellbooks.sky_anchor.missing")
                        .withStyle(ChatFormatting.RED), true);
            }
            return;
        }
        if (anchor.position().distanceTo(caster.position()) > anchor.getMaxRange()) {
            if (caster instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.aether_spellbooks.sky_anchor.out_of_range")
                        .withStyle(ChatFormatting.RED), true);
            }
            return;
        }

        Vec3 departure = caster.position();
        Vec3 dest = recallPosition(server, caster, anchor);
        if (dest == null) return;

        ASFx.blastwave(server, ASFx.GRAVITITE_PINK, departure, 1.6f);
        ASFx.burst(server, ASParticles.GRAVITY_MOTE.get(), departure.add(0, 0.8, 0), 14, 0.4, 0.08);
        server.playSound(null, departure.x, departure.y, departure.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 1.3f);

        caster.stopRiding();
        caster.setDeltaMovement(Vec3.ZERO);
        caster.hurtMarked = true;
        caster.resetFallDistance();
        if (caster instanceof FakePlayer) {
            caster.moveTo(dest.x, dest.y, dest.z, caster.getYRot(), caster.getXRot());
        } else if (caster instanceof ServerPlayer player) {
            player.teleportTo(server, dest.x, dest.y, dest.z, caster.getYRot(), caster.getXRot());
        } else {
            caster.teleportTo(dest.x, dest.y, dest.z);
        }
        caster.resetFallDistance();
        caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, RECALL_SLOW_FALL_TICKS, 0, false, false, true));

        ASFx.blastwave(server, ASFx.GRAVITITE_PINK, dest, 2.0f);
        ASFx.helix(server, ASParticles.GRAVITY_MOTE.get(), dest, 0.75, 2.2, 24, 1.5);
        ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), dest.add(0, 0.9, 0), 12, 0.4, 0.05);
        server.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.55f);
        server.playSound(null, dest.x, dest.y, dest.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.7f);

        anchor.discard();
    }
}
