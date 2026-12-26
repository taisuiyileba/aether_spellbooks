package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.HolyHalo;
import com.aetherspellbooks.registry.ASEntities;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Discus of Light inspired holy ring: slices forward swiftly, pauses in a brief radiant flare,
 * then curves back to the caster, striking every foe once per leg.
 */
public class HolyHaloSpell extends SingleProjectileSpell {
    public HolyHaloSpell() {
        super("holy_halo", new DefaultConfig()
                        .setMinRarity(SpellRarity.UNCOMMON).setSchoolResource(SchoolRegistry.HOLY_RESOURCE)
                        .setMaxLevel(6).setCooldownSeconds(5).build(), SoundRegistry.GUIDING_BOLT_CAST::get,
                level -> new HolyHalo(ASEntities.HOLY_HALO.get(), level));
        baseManaCost = 20;
        manaCostPerLevel = 4;
        baseSpellPower = 4;
        spellPowerPerLevel = 1;
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.SLASH_ANIMATION;
    }

    @Override
    public SpellDamageSource getDamageSource(Entity direct, Entity caster) {
        // Each leg tracks struck UUIDs explicitly, so zero i-frames keeps quick wall reversals reliable.
        return super.getDamageSource(direct, caster).setIFrames(0);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        float dmg = damage(spellLevel, caster);
        return List.of(Component.translatable("ui.aether_spellbooks.halo_damage", Utils.stringTruncation(dmg, 1)),
                Component.translatable("ui.aether_spellbooks.halo_return_damage", Utils.stringTruncation(dmg * HolyHalo.REPEAT_RETURN_RATIO, 1)),
                Component.translatable("ui.irons_spellbooks.distance", HolyHalo.RANGE),
                Component.translatable("ui.aether_spellbooks.pierces_all"));
    }
}
