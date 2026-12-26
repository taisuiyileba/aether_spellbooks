package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.SliderChargeShell;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Wraps the caster in a spectral Slider monolith and bull-rushes forward, reducing incoming damage,
 * bowling through enemies, and detonating in a seismic shockwave upon hitting a wall.
 */
public class SliderChargeSpell extends AetherSpell {
    public static final double MAX_DISTANCE = 20.0;

    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON)
            .setSchoolResource(SchoolRegistry.ENDER_RESOURCE)
            .setMaxLevel(6)
            .setCooldownSeconds(12)
            .build();

    public SliderChargeSpell() {
        super("slider_charge");
        this.baseManaCost = 35;
        this.manaCostPerLevel = 6;
        this.baseSpellPower = 7;
        this.spellPowerPerLevel = 2;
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
        return ASSpellAnimations.SLIDER_CHARGE_RUSH;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(AetherSoundEvents.ENTITY_SLIDER_MOVE.get());
    }

    public float getDamage(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    public double getDistance(int spellLevel, LivingEntity caster) {
        double base = 8.0 + spellLevel * 1.2;
        double scaled = base * (0.75 + 0.25 * getEntityPowerMultiplier(caster));
        return Mth.clamp(scaled, 7.0, MAX_DISTANCE);
    }

    public static float getHalfWidth(int spellLevel) {
        return 0.85f + 0.14f * spellLevel;
    }

    public static float getSlamRadius(int spellLevel) {
        return 2.5f + 0.35f * spellLevel;
    }

    public static float getDamageReduction(int spellLevel) {
        return Math.min(0.55f, 0.37f + 0.03f * spellLevel);
    }

    public static int getDurationTicks(int spellLevel, double distance) {
        return Mth.clamp((int) Math.round(distance / 0.88), 9, 20);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        double dist = getDistance(spellLevel, caster);
        float dmg = getDamage(spellLevel, caster);
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(dmg, 1)),
                Component.translatable("ui.irons_spellbooks.distance", Utils.stringTruncation(dist, 1)),
                Component.translatable("ui.aether_spellbooks.damage_reduction", Math.round(getDamageReduction(spellLevel) * 100)),
                Component.translatable("ui.aether_spellbooks.wall_slam", Utils.stringTruncation(dmg * SliderChargeShell.WALL_SLAM_RATIO, 1),
                        Utils.stringTruncation(getSlamRadius(spellLevel), 1))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = caster.getLookAngle();
            Vec3 flat = new Vec3(look.x, 0, look.z);
            Vec3 direction = flat.lengthSqr() > 1.0e-5 ? flat.normalize() : Vec3.directionFromRotation(0, caster.getYRot());
            double distance = getDistance(spellLevel, caster);
            int duration = getDurationTicks(spellLevel, distance);
            float scale = 0.96f + 0.08f * spellLevel;

            SliderChargeShell shell = new SliderChargeShell(server, caster, direction, duration, scale);
            shell.configure(getDamage(spellLevel, caster), getHalfWidth(spellLevel),
                    getSlamRadius(spellLevel), getDamageReduction(spellLevel), distance);
            server.addFreshEntity(shell);

            ASFx.blastwave(server, ASFx.FROST_CYAN, caster.position(), 1.8f);
            ASFx.ring(server, ASParticles.GRAVITY_MOTE.get(), caster.position().add(0, 0.5, 0), 0.9, 16, 0.16);
            server.playSound(null, caster.getX(), caster.getY(), caster.getZ(),
                    AetherSoundEvents.ENTITY_SLIDER_AWAKEN.get(), SoundSource.PLAYERS, 0.7f, 1.35f);
        }
        super.onCast(level, spellLevel, caster, castSource, playerMagicData);
    }
}
