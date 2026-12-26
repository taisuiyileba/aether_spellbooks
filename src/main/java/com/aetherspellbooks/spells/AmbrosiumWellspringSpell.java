package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.AmbrosiumWellspring;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * Consecrates a golden Ambrosium sanctuary underfoot that bursts to cleanse Inebriation and all
 * harmful effects, then maintains Aether's Remedy immunity, light ally healing, and modest nourishment.
 */
public class AmbrosiumWellspringSpell extends AetherSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.RARE)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(36)
            .build();

    public AmbrosiumWellspringSpell() {
        super("ambrosium_wellspring");
        this.baseManaCost = 55;
        this.manaCostPerLevel = 10;
        this.baseSpellPower = 2;
        this.spellPowerPerLevel = 1;
        this.castTime = 25;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return defaultConfig;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST_FINISH;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(AetherSoundEvents.BLOCK_ALTAR_CRACKLE.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(AetherSoundEvents.ITEM_AMBROSIUM_SHARD.get());
    }

    public static float getRadius(int spellLevel) {
        return 3.0f + 0.5f * spellLevel;
    }

    public static int getDurationTicks(int spellLevel) {
        return (4 + spellLevel) * 20;
    }

    public static int getRemedyTicks(int spellLevel) {
        return (3 + spellLevel) * 20;
    }

    public float getHealPerPulse(int spellLevel, LivingEntity caster) {
        return 0.5f + 0.25f * getSpellPower(spellLevel, caster);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.healing", Utils.stringTruncation(getHealPerPulse(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(getRadius(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getDurationTicks(spellLevel), 1)),
                Component.translatable("ui.aether_spellbooks.remedy_duration", Utils.timeFromTicks(getRemedyTicks(spellLevel), 1))
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            AmbrosiumWellspring circle = new AmbrosiumWellspring(
                    server, caster,
                    getRadius(spellLevel),
                    getDurationTicks(spellLevel),
                    getHealPerPulse(spellLevel, caster),
                    getRemedyTicks(spellLevel));
            server.addFreshEntity(circle);
        }
        super.onCast(level, spellLevel, caster, castSource, playerMagicData);
    }
}
