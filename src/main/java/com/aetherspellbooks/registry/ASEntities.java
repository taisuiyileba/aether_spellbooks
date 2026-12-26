package com.aetherspellbooks.registry;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.AechorFlower;
import com.aetherspellbooks.entity.AechorNeedle;
import com.aetherspellbooks.entity.AetherBolt;
import com.aetherspellbooks.entity.AetherWhirlwind;
import com.aetherspellbooks.entity.AmbrosiumLanternOrb;
import com.aetherspellbooks.entity.AmbrosiumWellspring;
import com.aetherspellbooks.entity.GaleBarrier;
import com.aetherspellbooks.entity.GuardianSoul;
import com.aetherspellbooks.entity.HolyHalo;
import com.aetherspellbooks.entity.IcestoneMeteor;
import com.aetherspellbooks.entity.RadiantJavelin;
import com.aetherspellbooks.entity.SkyAnchor;
import com.aetherspellbooks.entity.SliderChargeShell;
import com.aetherspellbooks.entity.SolarBoltProjectile;
import com.aetherspellbooks.entity.SolarOrb;
import com.aetherspellbooks.entity.SpectralAerwhale;
import com.aetherspellbooks.entity.StonebreakerShard;
import com.aetherspellbooks.entity.StormBolt;
import com.aetherspellbooks.entity.StormCloud;
import com.aetherspellbooks.entity.SummonedFireMinion;
import com.aetherspellbooks.entity.SummonedMoa;
import com.aetherspellbooks.entity.ThornArc;
import com.aetherspellbooks.entity.ThornTrail;
import com.aetherspellbooks.entity.ThunderCrystalProjectile;
import com.aetherspellbooks.entity.ZephyrOrbProjectile;
import com.aetherspellbooks.entity.mob.AetherSpellcaster;
import com.aetherspellbooks.entity.mob.SolarAcolyte;
import com.aetherspellbooks.entity.mob.ValkyrieSorceress;
import com.aetherteam.aether.data.resources.AetherMobCategory;
import com.aetherteam.aether.entity.monster.dungeon.FireMinion;
import com.aetherteam.aether.entity.passive.Aerwhale;
import com.aetherteam.aether.entity.passive.Moa;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ASEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, AetherSpellbooks.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<AetherBolt>> THORN_SHARD = ENTITIES.register("thorn_shard",
            () -> EntityType.Builder.<AetherBolt>of(AetherBolt::new, MobCategory.MISC)
                    .sized(0.24f, 0.24f).noSave().clientTrackingRange(8).updateInterval(1)
                    .build(AetherSpellbooks.id("thorn_shard").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AetherBolt>> CRIMSON_BOLT = ENTITIES.register("crimson_bolt",
            () -> EntityType.Builder.<AetherBolt>of(AetherBolt::new, MobCategory.MISC)
                    .sized(0.3f, 0.3f).noSave().clientTrackingRange(8).updateInterval(1)
                    .build(AetherSpellbooks.id("crimson_bolt").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<HolyHalo>> HOLY_HALO = ENTITIES.register("holy_halo",
            () -> EntityType.Builder.<HolyHalo>of(HolyHalo::new, MobCategory.MISC)
                    .sized(0.9f, 0.36f).noSave().clientTrackingRange(8).updateInterval(1)
                    .build(AetherSpellbooks.id("holy_halo").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ThornArc>> THORN_ARC = ENTITIES.register("thorn_arc",
            () -> EntityType.Builder.<ThornArc>of(ThornArc::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f).noSave().clientTrackingRange(8).updateInterval(1)
                    .build(AetherSpellbooks.id("thorn_arc").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ThornTrail>> THORN_TRAIL = ENTITIES.register("thorn_trail",
            () -> EntityType.Builder.<ThornTrail>of(ThornTrail::new, MobCategory.MISC)
                    .sized(1, 1).noSave().clientTrackingRange(8)
                    .build(AetherSpellbooks.id("thorn_trail").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AechorFlower>> AECHOR_FLOWER = ENTITIES.register("aechor_flower",
            () -> EntityType.Builder.<AechorFlower>of(AechorFlower::new, MobCategory.MISC)
                    .sized(0.75f, 0.55f).noSave().clientTrackingRange(8).updateInterval(1)
                    .build(AetherSpellbooks.id("aechor_flower").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AechorNeedle>> AECHOR_NEEDLE = ENTITIES.register("aechor_needle",
            () -> EntityType.Builder.<AechorNeedle>of(AechorNeedle::new, MobCategory.MISC)
                    .sized(0.15f, 0.15f).noSave().clientTrackingRange(8).updateInterval(1)
                    .build(AetherSpellbooks.id("aechor_needle").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<StonebreakerShard>> STONEBREAKER_SHARD = ENTITIES.register("stonebreaker_shard",
            () -> EntityType.Builder.<StonebreakerShard>of(StonebreakerShard::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("stonebreaker_shard").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ThunderCrystalProjectile>> THUNDER_CRYSTAL = ENTITIES.register("thunder_crystal",
            () -> EntityType.Builder.<ThunderCrystalProjectile>of(ThunderCrystalProjectile::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("thunder_crystal").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SummonedFireMinion>> SUMMONED_FIRE_MINION = ENTITIES.register("summoned_fire_minion",
            () -> EntityType.Builder.<SummonedFireMinion>of(SummonedFireMinion::new, MobCategory.MISC)
                    .sized(1.1f, 1.95f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build(AetherSpellbooks.id("summoned_fire_minion").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SummonedMoa>> SUMMONED_MOA = ENTITIES.register("summoned_moa",
            () -> EntityType.Builder.<SummonedMoa>of(SummonedMoa::new, MobCategory.MISC)
                    .sized(0.9f, 2.15f)
                    .clientTrackingRange(10)
                    .build(AetherSpellbooks.id("summoned_moa").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ZephyrOrbProjectile>> ZEPHYR_ORB = ENTITIES.register("zephyr_orb",
            () -> EntityType.Builder.<ZephyrOrbProjectile>of(ZephyrOrbProjectile::new, MobCategory.MISC)
                    .sized(0.6f, 0.6f)
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("zephyr_orb").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SolarBoltProjectile>> SOLAR_BOLT = ENTITIES.register("solar_bolt",
            () -> EntityType.Builder.<SolarBoltProjectile>of(SolarBoltProjectile::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("solar_bolt").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AetherWhirlwind>> AETHER_WHIRLWIND = ENTITIES.register("aether_whirlwind",
            () -> EntityType.Builder.<AetherWhirlwind>of(AetherWhirlwind::new, MobCategory.MISC)
                    .sized(1.5f, 4.5f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("aether_whirlwind").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SolarOrb>> SOLAR_ORB = ENTITIES.register("solar_orb",
            () -> EntityType.Builder.<SolarOrb>of(SolarOrb::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("solar_orb").toString()));

    // --- v1.5 spell entities ---
    public static final DeferredHolder<EntityType<?>, EntityType<RadiantJavelin>> RADIANT_JAVELIN = ENTITIES.register("radiant_javelin",
            () -> EntityType.Builder.<RadiantJavelin>of(RadiantJavelin::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("radiant_javelin").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<StormCloud>> STORM_CLOUD = ENTITIES.register("storm_cloud",
            () -> EntityType.Builder.<StormCloud>of(StormCloud::new, MobCategory.MISC)
                    .sized(3f, 1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("storm_cloud").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<StormBolt>> STORM_BOLT = ENTITIES.register("storm_bolt",
            () -> EntityType.Builder.<StormBolt>of(StormBolt::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("storm_bolt").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SpectralAerwhale>> SPECTRAL_AERWHALE = ENTITIES.register("spectral_aerwhale",
            () -> EntityType.Builder.<SpectralAerwhale>of(SpectralAerwhale::new, MobCategory.MISC)
                    .sized(3f, 2f)
                    .noSave()
                    .clientTrackingRange(80)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("spectral_aerwhale").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<IcestoneMeteor>> ICESTONE_METEOR = ENTITIES.register("icestone_meteor",
            () -> EntityType.Builder.<IcestoneMeteor>of(IcestoneMeteor::new, MobCategory.MISC)
                    .sized(1.2f, 1.2f)
                    .clientTrackingRange(80)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("icestone_meteor").toString()));

    // --- Utility & defense spell entities ---
    public static final DeferredHolder<EntityType<?>, EntityType<SliderChargeShell>> SLIDER_CHARGE_SHELL = ENTITIES.register("slider_charge_shell",
            () -> EntityType.Builder.<SliderChargeShell>of(SliderChargeShell::new, MobCategory.MISC)
                    .sized(1.6f, 2.0f)
                    .noSave()
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("slider_charge_shell").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<GaleBarrier>> GALE_BARRIER = ENTITIES.register("gale_barrier",
            () -> EntityType.Builder.<GaleBarrier>of(GaleBarrier::new, MobCategory.MISC)
                    .sized(1.0f, 3.0f)
                    .noSave()
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("gale_barrier").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SkyAnchor>> SKY_ANCHOR = ENTITIES.register("sky_anchor",
            () -> EntityType.Builder.<SkyAnchor>of(SkyAnchor::new, MobCategory.MISC)
                    .sized(0.8f, 1.8f)
                    .noSave()
                    .clientTrackingRange(12)
                    .updateInterval(2)
                    .build(AetherSpellbooks.id("sky_anchor").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AmbrosiumWellspring>> AMBROSIUM_WELLSPRING = ENTITIES.register("ambrosium_wellspring",
            () -> EntityType.Builder.<AmbrosiumWellspring>of(AmbrosiumWellspring::new, MobCategory.MISC)
                    .sized(1.0f, 0.5f)
                    .noSave()
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(AetherSpellbooks.id("ambrosium_wellspring").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<AmbrosiumLanternOrb>> AMBROSIUM_LANTERN_ORB = ENTITIES.register("ambrosium_lantern_orb",
            () -> EntityType.Builder.<AmbrosiumLanternOrb>of(AmbrosiumLanternOrb::new, MobCategory.MISC)
                    .sized(0.35f, 0.35f)
                    .noSave()
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build(AetherSpellbooks.id("ambrosium_lantern_orb").toString()));

    // --- What a defeated dungeon boss leaves behind ---
    public static final DeferredHolder<EntityType<?>, EntityType<GuardianSoul>> GUARDIAN_SOUL = ENTITIES.register("guardian_soul",
            () -> EntityType.Builder.<GuardianSoul>of(GuardianSoul::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build(AetherSpellbooks.id("guardian_soul").toString()));

    // --- Spellcasting mobs: counted against the Aether's surface monster cap, like Swets and Whirlwinds ---
    public static final DeferredHolder<EntityType<?>, EntityType<ValkyrieSorceress>> VALKYRIE_SORCERESS = ENTITIES.register("valkyrie_sorceress",
            () -> EntityType.Builder.<ValkyrieSorceress>of(ValkyrieSorceress::new, AetherMobCategory.AETHER_SURFACE_MONSTER)
                    .sized(.6f, 2f)
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("valkyrie_sorceress").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<SolarAcolyte>> SOLAR_ACOLYTE = ENTITIES.register("solar_acolyte",
            () -> EntityType.Builder.<SolarAcolyte>of(SolarAcolyte::new, AetherMobCategory.AETHER_SURFACE_MONSTER)
                    .sized(.6f, 2f)
                    .fireImmune()
                    .clientTrackingRange(64)
                    .build(AetherSpellbooks.id("solar_acolyte").toString()));

    public static void onAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(SUMMONED_FIRE_MINION.get(), FireMinion.createMobAttributes().build());
        event.put(SUMMONED_MOA.get(), Moa.createMobAttributes().build());
        event.put(SPECTRAL_AERWHALE.get(), Aerwhale.createMobAttributes().build());
        event.put(VALKYRIE_SORCERESS.get(), ValkyrieSorceress.prepareAttributes().build());
        event.put(SOLAR_ACOLYTE.get(), SolarAcolyte.prepareAttributes().build());
    }

    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(VALKYRIE_SORCERESS.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AetherSpellcaster::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(SOLAR_ACOLYTE.get(), net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                AetherSpellcaster::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
