package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.AetherBolt;
import com.aetherspellbooks.registry.ASEntities;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/** A ranged echo of the Aether's Vampire Blade. Iron's Spells handles healing on a damaging hit. */
public class CrimsonBoltSpell extends SingleProjectileSpell {
    private static final int LIFESTEAL_PERCENT = 15;

    public CrimsonBoltSpell() {
        super("crimson_bolt", new DefaultConfig()
                        .setMinRarity(SpellRarity.COMMON).setSchoolResource(SchoolRegistry.BLOOD_RESOURCE)
                        .setMaxLevel(8).setCooldownSeconds(2).build(), SoundRegistry.BLOOD_CAST::get,
                level -> new AetherBolt(ASEntities.CRIMSON_BOLT.get(), level));
        baseManaCost = 14;
        manaCostPerLevel = 2;
        baseSpellPower = 6;
        spellPowerPerLevel = 1;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return ASSpellAnimations.CRIMSON_FLICK;
    }

    @Override
    public SpellDamageSource getDamageSource(Entity direct, Entity caster) {
        return super.getDamageSource(direct, caster).setLifestealPercent(LIFESTEAL_PERCENT / 100f);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(damageInfo(spellLevel, caster),
                Component.translatable("ui.aether_spellbooks.lifesteal", LIFESTEAL_PERCENT));
    }
}
