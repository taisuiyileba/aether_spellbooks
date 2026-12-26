package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.AmbrosiumLanternOrb;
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
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Fires a radiant Ambrosium orb that places a floating light source (bypassing the Aether's torch ban),
 * pulses to expose nearby hostiles, chests and disguised Mimics, and purifies directly struck Chest Mimics
 * into genuine Silver Dungeon chests.
 */
public class AmbrosiumLanternSpell extends AetherSpell {
    private final DefaultConfig defaultConfig = new DefaultConfig()
            .setMinRarity(SpellRarity.COMMON)
            .setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
            .setMaxLevel(5)
            .setCooldownSeconds(8)
            .build();

    public AmbrosiumLanternSpell() {
        super("ambrosium_lantern");
        this.baseManaCost = 20;
        this.manaCostPerLevel = 4;
        this.baseSpellPower = 4;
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
        return SpellAnimations.SLASH_ANIMATION;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(AetherSoundEvents.ITEM_AMBROSIUM_SHARD.get());
    }

    public static int getLanternDurationTicks(int spellLevel) {
        return (60 + 45 * spellLevel) * 20;
    }

    public static int getRevealRadius(int spellLevel) {
        return 8 + 2 * spellLevel;
    }

    public static int getGlowTicks(int spellLevel) {
        return (5 + spellLevel) * 20;
    }

    public float getMimicDamage(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.radius", getRevealRadius(spellLevel)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getLanternDurationTicks(spellLevel), 1)),
                Component.translatable("ui.aether_spellbooks.purifies_mimics")
        );
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource castSource, MagicData playerMagicData) {
        if (level instanceof ServerLevel server) {
            Vec3 look = caster.getLookAngle();
            Vec3 eye = caster.getEyePosition().add(0, -0.1, 0);
            AmbrosiumLanternOrb orb = new AmbrosiumLanternOrb(server, caster);
            orb.setPos(eye.add(look.scale(0.45)));
            orb.shoot(look);
            orb.configure(getMimicDamage(spellLevel, caster), getLanternDurationTicks(spellLevel),
                    getRevealRadius(spellLevel), getGlowTicks(spellLevel));
            server.addFreshEntity(orb);
        }
        super.onCast(level, spellLevel, caster, castSource, playerMagicData);
    }
}
