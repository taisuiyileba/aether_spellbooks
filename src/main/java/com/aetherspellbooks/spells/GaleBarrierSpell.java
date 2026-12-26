package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.GaleBarrier;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Raises a sweeping curtain of Aether wind in front of the caster that reflects hostile projectiles
 * back at their senders, accelerates allied shots, and repels encroaching enemies.
 */
public class GaleBarrierSpell extends AetherSpell {
    private static final double WALL_OFFSET = 2.2;

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.EVOCATION_RESOURCE)
            .setMaxLevel(6)
            .setCooldownSeconds(18)
            .build();

    public GaleBarrierSpell() {
        super("gale_barrier");
        this.baseManaCost = 35;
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
        return Optional.of(AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get());
    }

    public static float getWidth(int spellLevel) {
        return 3.2f + 0.45f * spellLevel;
    }

    public static float getHeight(int spellLevel) {
        return 2.8f + 0.2f * spellLevel;
    }

    public int getDurationTicks(int spellLevel, LivingEntity caster) {
        double base = (4.0 + 0.8 * spellLevel) * 20.0;
        double scaled = base * Mth.clamp(0.8 + 0.2 * getEntityPowerMultiplier(caster), 0.8, 1.35);
        return (int) Math.round(scaled);
    }

    public static int getMaxCharges(int spellLevel) {
        return 5 + 2 * spellLevel;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.aether_spellbooks.wall_size",
                        Utils.stringTruncation(getWidth(spellLevel), 1),
                        Utils.stringTruncation(getHeight(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getDurationTicks(spellLevel, caster), 1)),
                Component.translatable("ui.aether_spellbooks.barrier_charges", getMaxCharges(spellLevel)),
                Component.translatable("ui.aether_spellbooks.reflects_projectiles")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = caster.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            Vec3 forward = flat.lengthSqr() > 1.0e-5 ? flat.normalize() : Vec3.directionFromRotation(0, caster.getYRot());
            Vec3 center = caster.position().add(forward.scale(WALL_OFFSET));
            float width = getWidth(spellLevel);
            float height = getHeight(spellLevel);
            int duration = getDurationTicks(spellLevel, caster);

            GaleBarrier barrier = new GaleBarrier(server, caster, center, forward, width, height, duration, getMaxCharges(spellLevel));
            server.addFreshEntity(barrier);

            ASFx.blastwave(server, ASFx.CLOUD_WHITE, center.add(0, 0.5, 0), width * 0.55f);
            ASFx.ring(server, ASParticles.CLOUD_PUFF.get(), center.add(0, 0.4, 0), width * 0.35, 16, 0.14);
        }
        super.onCast(level, spellLevel, caster, castSource, playerMagicData);
    }
}
