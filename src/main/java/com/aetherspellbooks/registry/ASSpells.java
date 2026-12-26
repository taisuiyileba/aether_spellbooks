package com.aetherspellbooks.registry;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.spells.AechorFlowerSpell;
import com.aetherspellbooks.spells.AercloudStepSpell;
import com.aetherspellbooks.spells.AerwhaleSongSpell;
import com.aetherspellbooks.spells.AetherWhirlwindSpell;
import com.aetherspellbooks.spells.AmbrosiumLanternSpell;
import com.aetherspellbooks.spells.AmbrosiumWellspringSpell;
import com.aetherspellbooks.spells.CloudSentinelsSpell;
import com.aetherspellbooks.spells.CrimsonBoltSpell;
import com.aetherspellbooks.spells.FrostboundCrystalSpell;
import com.aetherspellbooks.spells.GaleBarrierSpell;
import com.aetherspellbooks.spells.GravititeSurgeSpell;
import com.aetherspellbooks.spells.HolyHaloSpell;
import com.aetherspellbooks.spells.IcestoneMeteorSpell;
import com.aetherspellbooks.spells.RadiantJavelinSpell;
import com.aetherspellbooks.spells.SkyAnchorSpell;
import com.aetherspellbooks.spells.SliderChargeSpell;
import com.aetherspellbooks.spells.SolarFlareSpell;
import com.aetherspellbooks.spells.StonebreakerShardSpell;
import com.aetherspellbooks.spells.SummonFireMinionSpell;
import com.aetherspellbooks.spells.SummonMoaSpell;
import com.aetherspellbooks.spells.ThornShardSpell;
import com.aetherspellbooks.spells.ThornSlashSpell;
import com.aetherspellbooks.spells.ThornSpikesSpell;
import com.aetherspellbooks.spells.ThunderCrystalSpell;
import com.aetherspellbooks.spells.ThunderheadSpell;
import com.aetherspellbooks.spells.ValkyrieLungeSpell;
import com.aetherspellbooks.spells.ZephyrBlastSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ASSpells {
    public static final DeferredRegister<AbstractSpell> SPELLS = DeferredRegister.create(SpellRegistry.SPELL_REGISTRY_KEY, AetherSpellbooks.MODID);

    public static final RegistryObject<AbstractSpell> THORN_SHARD = SPELLS.register("thorn_shard", ThornShardSpell::new);
    public static final RegistryObject<AbstractSpell> HOLY_HALO = SPELLS.register("holy_halo", HolyHaloSpell::new);
    public static final RegistryObject<AbstractSpell> THORN_SLASH = SPELLS.register("thorn_slash", ThornSlashSpell::new);
    public static final RegistryObject<AbstractSpell> CRIMSON_BOLT = SPELLS.register("crimson_bolt", CrimsonBoltSpell::new);
    public static final RegistryObject<AbstractSpell> THORN_SPIKES = SPELLS.register("thorn_spikes", ThornSpikesSpell::new);
    public static final RegistryObject<AbstractSpell> AECHOR_FLOWER = SPELLS.register("aechor_flower", AechorFlowerSpell::new);
    public static final RegistryObject<AbstractSpell> AERCLOUD_STEP = SPELLS.register("aercloud_step", AercloudStepSpell::new);
    public static final RegistryObject<AbstractSpell> STONEBREAKER_SHARD = SPELLS.register("stonebreaker_shard", StonebreakerShardSpell::new);
    public static final RegistryObject<AbstractSpell> THUNDER_CRYSTAL = SPELLS.register("thunder_crystal", ThunderCrystalSpell::new);
    public static final RegistryObject<AbstractSpell> FROSTBOUND_CRYSTAL = SPELLS.register("frostbound_crystal", FrostboundCrystalSpell::new);
    public static final RegistryObject<AbstractSpell> SUMMON_FIRE_MINION = SPELLS.register("summon_fire_minion", SummonFireMinionSpell::new);
    public static final RegistryObject<AbstractSpell> SUMMON_MOA = SPELLS.register("summon_moa", SummonMoaSpell::new);

    public static final RegistryObject<AbstractSpell> GRAVITITE_SURGE = SPELLS.register("gravitite_surge", GravititeSurgeSpell::new);
    public static final RegistryObject<AbstractSpell> VALKYRIE_LUNGE = SPELLS.register("valkyrie_lunge", ValkyrieLungeSpell::new);
    public static final RegistryObject<AbstractSpell> ZEPHYR_BLAST = SPELLS.register("zephyr_blast", ZephyrBlastSpell::new);
    public static final RegistryObject<AbstractSpell> AETHER_WHIRLWIND = SPELLS.register("aether_whirlwind", AetherWhirlwindSpell::new);
    public static final RegistryObject<AbstractSpell> SOLAR_FLARE = SPELLS.register("solar_flare", SolarFlareSpell::new);
    public static final RegistryObject<AbstractSpell> CLOUD_SENTINELS = SPELLS.register("cloud_sentinels", CloudSentinelsSpell::new);

    // v1.5
    public static final RegistryObject<AbstractSpell> RADIANT_JAVELIN = SPELLS.register("radiant_javelin", RadiantJavelinSpell::new);
    public static final RegistryObject<AbstractSpell> THUNDERHEAD = SPELLS.register("thunderhead", ThunderheadSpell::new);
    public static final RegistryObject<AbstractSpell> AERWHALE_SONG = SPELLS.register("aerwhale_song", AerwhaleSongSpell::new);
    public static final RegistryObject<AbstractSpell> ICESTONE_METEOR = SPELLS.register("icestone_meteor", IcestoneMeteorSpell::new);

    // Utility & defense spells
    public static final RegistryObject<AbstractSpell> SLIDER_CHARGE = SPELLS.register("slider_charge", SliderChargeSpell::new);
    public static final RegistryObject<AbstractSpell> GALE_BARRIER = SPELLS.register("gale_barrier", GaleBarrierSpell::new);
    public static final RegistryObject<AbstractSpell> SKY_ANCHOR = SPELLS.register("sky_anchor", SkyAnchorSpell::new);
    public static final RegistryObject<AbstractSpell> AMBROSIUM_WELLSPRING = SPELLS.register("ambrosium_wellspring", AmbrosiumWellspringSpell::new);
    public static final RegistryObject<AbstractSpell> AMBROSIUM_LANTERN = SPELLS.register("ambrosium_lantern", AmbrosiumLanternSpell::new);

    public static void register(IEventBus bus) {
        SPELLS.register(bus);
    }
}
