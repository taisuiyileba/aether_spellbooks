package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.AetherBolt;
import com.aetherspellbooks.registry.ASEntities;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

public class ThornShardSpell extends SingleProjectileSpell {
    public static final int SLOW_TICKS = 20;

    public ThornShardSpell() {
        super("thorn_shard", new DefaultConfig()
                        .setMinRarity(SpellRarity.COMMON).setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
                        .setMaxLevel(10).setCooldownSeconds(1).build(), SoundRegistry.POISON_ARROW_CAST::get,
                level -> new AetherBolt(ASEntities.THORN_SHARD.get(), level));
        baseManaCost = 9;
        manaCostPerLevel = 2;
        baseSpellPower = 5;
        spellPowerPerLevel = 1;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(damageInfo(spellLevel, caster),
                Component.translatable("ui.aether_spellbooks.slow_duration", Utils.timeFromTicks(SLOW_TICKS, 1)));
    }
}
