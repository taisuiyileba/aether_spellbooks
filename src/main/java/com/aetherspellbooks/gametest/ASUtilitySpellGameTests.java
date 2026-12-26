package com.aetherspellbooks.gametest;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.config.ASConfig;
import com.aetherspellbooks.entity.AmbrosiumWellspring;
import com.aetherspellbooks.entity.AmbrosiumLanternOrb;
import com.aetherspellbooks.entity.GaleBarrier;
import com.aetherspellbooks.entity.HolyHalo;
import com.aetherspellbooks.entity.SkyAnchor;
import com.aetherspellbooks.entity.SliderChargeShell;
import com.aetherspellbooks.item.AercloudCharmItem;
import com.aetherspellbooks.registry.ASBlocks;
import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASItems;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherteam.aether.block.AetherBlocks;
import com.aetherteam.aether.block.dungeon.ChestMimicBlock;
import com.aetherteam.aether.effect.AetherEffects;
import com.aetherteam.aether.entity.AetherEntityTypes;
import com.aetherteam.aether.entity.monster.dungeon.Mimic;
import com.aetherteam.aether.entity.monster.dungeon.boss.Slider;
import com.aetherteam.aether.entity.projectile.ZephyrSnowball;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import io.wispforest.accessories.api.AccessoriesCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashSet;
import java.util.Set;

import static com.aetherspellbooks.gametest.ASSpellGameTests.cast;
import static com.aetherspellbooks.gametest.ASSpellGameTests.casterAt;
import static com.aetherspellbooks.gametest.ASSpellGameTests.floor;
import static com.aetherspellbooks.gametest.ASSpellGameTests.husk;

@GameTestHolder(AetherSpellbooks.MODID)
@PrefixGameTestTemplate(false)
public class ASUtilitySpellGameTests {
    private static final String BATCH = "aether_utility_spells";

    private static ServerPlayer caster(GameTestHelper h) {
        floor(h);
        return casterAt(h, 1.5, 1, 4.5, -90);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sliderChargeSweepsReducesDamageAndSlamsWall(GameTestHelper h) {
        var player = caster(h);
        Husk pathFoe = husk(h, 4, 4);
        Husk wallFoe = husk(h, 6, 5);
        pathFoe.setNoAi(true);
        wallFoe.setNoAi(true);
        for (int y = 1; y <= 3; y++) {
            for (int z = 3; z <= 5; z++) {
                h.setBlock(new BlockPos(7, y, z), Blocks.STONE);
            }
        }
        cast(ASSpells.SLIDER_CHARGE.get(), 3, player);
        h.assertTrue(SliderChargeShell.isCharging(player), "Caster should be wrapped in a Slider Charge shell");

        var dmg = new LivingIncomingDamageEvent(player, new DamageContainer(h.getLevel().damageSources().magic(), 10f));
        NeoForge.EVENT_BUS.post(dmg);
        h.assertTrue(dmg.getAmount() > 0f && dmg.getAmount() < 6.0f,
                "Slider Charge should sharply reduce incoming damage, reduced=" + dmg.getAmount());
        var fall = new LivingFallEvent(player, 12f, 1f);
        NeoForge.EVENT_BUS.post(fall);
        h.assertTrue(fall.getDamageMultiplier() == 0f, "Slider Charge must cushion falls while charging");

        h.runAfterDelay(10, () -> {
            h.assertTrue(pathFoe.getHealth() < pathFoe.getMaxHealth(), "Charge must hit foes along its path");
            h.assertTrue(pathFoe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Charge must stagger struck foes");
            h.assertTrue(wallFoe.getHealth() < wallFoe.getMaxHealth(), "Wall slam shockwave must hit nearby foes");
            h.assertFalse(SliderChargeShell.isCharging(player), "Shell should dissipate after wall slam");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sliderChargeStruckTargetTakesControlledWallSlamBonus(GameTestHelper h) {
        var player = caster(h);
        Cow pathCow = h.spawn(EntityType.COW, new BlockPos(5, 1, 4));
        Cow sideCow = h.spawn(EntityType.COW, new BlockPos(6, 1, 6));
        pathCow.setNoAi(true);
        sideCow.setNoAi(true);
        for (int y = 1; y <= 3; y++) {
            for (int z = 3; z <= 5; z++) {
                h.setBlock(new BlockPos(7, y, z), Blocks.STONE);
            }
        }
        cast(ASSpells.SLIDER_CHARGE.get(), 1, player);
        h.runAfterDelay(10, () -> {
            float pathTaken = pathCow.getMaxHealth() - pathCow.getHealth();
            float sideTaken = sideCow.getMaxHealth() - sideCow.getHealth();
            float expectedPath = 7f * (1f + SliderChargeShell.STRUCK_WALL_SLAM_RATIO);
            float expectedSide = 7f * SliderChargeShell.WALL_SLAM_RATIO;
            h.assertTrue(pathCow.isAlive() && Math.abs(pathTaken - expectedPath) < 0.05f,
                    "Struck target must take controlled 1.35x total (ram + 0-iframe wall slam), taken=" + pathTaken);
            h.assertTrue(Math.abs(sideTaken - expectedSide) < 0.05f,
                    "Unstruck nearby target must take full 0.75x wall slam, taken=" + sideTaken);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sliderChargeCanDamageSliderAndStopsOnSneak(GameTestHelper h) {
        var player = caster(h);
        Slider slider = h.spawn(AetherEntityTypes.SLIDER.get(), new BlockPos(4, 1, 4));
        slider.setAwake(true);
        slider.setBossFight(true);
        slider.setNoAi(true);
        float startHp = slider.getHealth();
        cast(ASSpells.SLIDER_CHARGE.get(), 4, player);
        h.runAfterDelay(6, () -> {
            h.assertTrue(slider.getHealth() < startHp, "Slider Charge shell must damage the Slider boss, hp=" + slider.getHealth());
            player.setShiftKeyDown(true);
        });
        h.runAfterDelay(9, () -> {
            h.assertFalse(SliderChargeShell.isCharging(player), "Sneaking must brake Slider Charge early");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void galeBarrierReflectsZephyrAndArrowAndBoostsAlly(GameTestHelper h) {
        var player = caster(h);
        Husk shooterA = husk(h, 8, 3);
        Husk shooterB = husk(h, 8, 5);
        shooterA.setNoAi(true);
        shooterB.setNoAi(true);
        cast(ASSpells.GALE_BARRIER.get(), 3, player);

        var walls = h.getLevel().getEntitiesOfClass(GaleBarrier.class, player.getBoundingBox().inflate(5));
        h.assertTrue(walls.size() == 1, "Expected one Gale Barrier");

        // Hostile Zephyr Snowball heading toward caster (-X)
        Vec3 wallPos = walls.get(0).position();
        ZephyrSnowball snowball = new ZephyrSnowball(h.getLevel(), shooterA, -1.0, 0, 0);
        snowball.setPos(wallPos.x + 1.0, wallPos.y + 1.2, wallPos.z - 0.8);
        snowball.setDeltaMovement(-0.8, 0, 0);
        h.getLevel().addFreshEntity(snowball);

        // Hostile Arrow heading toward caster (-X), on a separate lane so it doesn't hit the pickable snowball midair
        Arrow hostileArrow = new Arrow(h.getLevel(), shooterB, new ItemStack(Items.ARROW), null);
        hostileArrow.setPos(wallPos.x + 0.9, wallPos.y + 1.4, wallPos.z + 0.8);
        hostileArrow.setDeltaMovement(-1.0, 0, 0);
        h.getLevel().addFreshEntity(hostileArrow);

        // Friendly Arrow heading away from caster (+X)
        Arrow allyArrow = new Arrow(h.getLevel(), player, new ItemStack(Items.ARROW), null);
        allyArrow.setPos(wallPos.x - 0.5, wallPos.y + 1.3, wallPos.z);
        allyArrow.setDeltaMovement(0.8, 0, 0);
        h.getLevel().addFreshEntity(allyArrow);

        h.runAfterDelay(2, () -> {
            h.assertTrue(snowball.getDeltaMovement().x > 0.5 && snowball.getOwner() == player,
                    "Zephyr snowball must be reflected back with caster as owner, vel=" + snowball.getDeltaMovement());
            h.assertTrue(hostileArrow.getDeltaMovement().x > 0.5 && hostileArrow.getOwner() == player,
                    "Hostile arrow must be reflected back, vel=" + hostileArrow.getDeltaMovement());
            h.assertTrue(allyArrow.getDeltaMovement().x > 0.9,
                    "Allied arrow passing through Gale Barrier should accelerate, vel=" + allyArrow.getDeltaMovement());
        });
        h.runAfterDelay(7, () -> {
            h.assertTrue(shooterB.getHealth() < shooterB.getMaxHealth(),
                    "Reflected hostile arrow should strike its original shooter, hp=" + shooterB.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void galeBarrierEnforcesSingleActiveAndChargeBudget(GameTestHelper h) {
        var player = caster(h);
        Husk shooter = husk(h, 8, 4);
        shooter.setNoAi(true);
        cast(ASSpells.GALE_BARRIER.get(), 1, player);
        cast(ASSpells.GALE_BARRIER.get(), 1, player);

        var walls = h.getLevel().getEntitiesOfClass(GaleBarrier.class, player.getBoundingBox().inflate(5));
        h.assertTrue(walls.size() == 1, "Caster may only keep one Gale Barrier active, found=" + walls.size());
        GaleBarrier barrier = walls.get(0);
        Vec3 wallPos = barrier.position();

        int maxCharges = com.aetherspellbooks.spells.GaleBarrierSpell.getMaxCharges(1);
        for (int i = 0; i < maxCharges; i++) {
            Arrow arrow = new Arrow(h.getLevel(), shooter, new ItemStack(Items.ARROW), null);
            double zOff = ((i % 5) - 2) * 0.45;
            double yOff = 0.8 + (i / 5) * 0.9;
            arrow.setPos(wallPos.x + 0.8, wallPos.y + yOff, wallPos.z + zOff);
            arrow.setDeltaMovement(-1.0, 0, 0);
            h.getLevel().addFreshEntity(arrow);
        }

        h.runAfterDelay(4, () -> {
            h.assertTrue(barrier.isRemoved(), "Gale Barrier must disperse once interception charges are exhausted, remaining="
                    + barrier.getRemainingCharges());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void galeBarrierRedirectsHaloAndPreservesFastShots(GameTestHelper h) {
        var player = caster(h);
        Husk shooter = husk(h, 8, 4);
        shooter.setNoAi(true);
        cast(ASSpells.GALE_BARRIER.get(), 3, player);
        GaleBarrier barrier = h.getLevel().getEntitiesOfClass(GaleBarrier.class, player.getBoundingBox().inflate(5)).get(0);
        Vec3 wall = barrier.position();
        HolyHalo halo = new HolyHalo(ASEntities.HOLY_HALO.get(), h.getLevel());
        halo.setOwner(shooter);
        halo.setPos(wall.add(0.8, 1.3, 0));
        halo.shoot(new Vec3(-1, 0, 0));
        h.getLevel().addFreshEntity(halo);
        Arrow fast = new Arrow(h.getLevel(), player, new ItemStack(Items.ARROW), null);
        fast.setPos(wall.add(-0.4, 1.5, 1.4));
        fast.setDeltaMovement(3, 0, 0);
        h.getLevel().addFreshEntity(fast);
        // Inspect the arrow before it can collide with the edge of the test structure.
        barrier.tick();
        h.assertTrue(fast.getDeltaMovement().x >= 3.0, "Barrier must not slow a fast allied arrow");
        fast.discard();
        halo.tick();
        h.assertTrue(halo.getOwner() == player && halo.getX() > wall.x + 1 && halo.getDeltaMovement().x > 0,
                "Halo must keep flying toward its original shooter after reflection");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void skyAnchorAvoidsObstructedDestinations(GameTestHelper h) {
        var player = caster(h);
        cast(ASSpells.SKY_ANCHOR.get(), 2, player);
        SkyAnchor anchor = SkyAnchor.findFor(player);
        Vec3 far = h.absoluteVec(new Vec3(7.5, 1, 4.5));
        player.moveTo(far.x, far.y, far.z, -90, 0);
        BlockPos head = new BlockPos(1, 2, 4);
        h.setBlock(head, Blocks.STONE);
        for (Direction side : Direction.Plane.HORIZONTAL) h.setBlock(head.relative(side), Blocks.STONE);
        var spell = ASSpells.SKY_ANCHOR.get();
        h.assertTrue(!spell.checkPreCastConditions(h.getLevel(), 2, player, MagicData.getPlayerMagicData(player)),
                "Blocked recall must fail before consuming the recast");
        h.assertTrue(SkyAnchor.findFor(player) == anchor && player.position().distanceTo(far) < 0.1,
                "Blocked recall must preserve player and anchor");
        h.setBlock(head.east(), Blocks.AIR);
        cast(spell, 2, player);
        h.assertTrue(player.blockPosition().equals(h.absolutePos(head.east().below())) && SkyAnchor.findFor(player) == null,
                "Recall should use the only clear neighboring position");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void lanternRefreshReplacesOldExpiry(GameTestHelper h) {
        var player = caster(h);
        BlockPos lamp = new BlockPos(5, 2, 4);
        h.setBlock(lamp.east(), Blocks.STONE);
        Runnable light = () -> {
            var orb = new AmbrosiumLanternOrb(h.getLevel(), player);
            orb.setPos(player.getEyePosition().add(0.45, -0.1, 0));
            orb.shoot(new Vec3(1, 0, 0));
            orb.configure(5, 20, 4, 20);
            h.getLevel().addFreshEntity(orb);
        };
        light.run();
        h.runAfterDelay(12, () -> {
            h.assertTrue(h.getBlockState(lamp).is(ASBlocks.AMBROSIUM_LANTERN.get()), "First lamp missing");
            light.run();
        });
        h.runAfterDelay(29, () -> h.assertTrue(h.getBlockState(lamp).is(ASBlocks.AMBROSIUM_LANTERN.get()),
                "Refreshed lamp vanished at the original deadline"));
        h.runAfterDelay(42, () -> {
            h.assertTrue(h.getBlockState(lamp).isAir(), "Refreshed lamp must still expire");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void skyAnchorPlantsAndRecallsSafely(GameTestHelper h) {
        var player = caster(h);
        Vec3 start = player.position();
        cast(ASSpells.SKY_ANCHOR.get(), 2, player);
        SkyAnchor anchor = SkyAnchor.findFor(player);
        h.assertTrue(anchor != null && anchor.position().distanceTo(start) < 0.2, "First cast must place Sky Anchor");

        // Move away and simulate falling
        Vec3 far = h.absoluteVec(new Vec3(7.5, 5.0, 4.5));
        player.moveTo(far.x, far.y, far.z, -90, 0);
        player.fallDistance = 14f;
        player.setDeltaMovement(0, -1.2, 0);

        // Recast returns to anchor
        cast(ASSpells.SKY_ANCHOR.get(), 2, player);
        h.assertTrue(player.position().distanceTo(start) < 0.3, "Recast must teleport caster back to Sky Anchor");
        h.assertTrue(player.fallDistance == 0f && player.hasEffect(MobEffects.SLOW_FALLING),
                "Recall must reset fall distance and grant Slow Falling");
        h.assertTrue(SkyAnchor.findFor(player) == null, "Anchor must be consumed on recall");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void ambrosiumWellspringCleansesInebriationAndHealsAlliesOnly(GameTestHelper h) {
        var player = caster(h);
        player.setHealth(12f);
        player.getFoodData().setFoodLevel(10);
        player.igniteForSeconds(5);
        player.addEffect(new MobEffectInstance(AetherEffects.INEBRIATION, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));

        Husk foe = husk(h, 3, 4);
        foe.setNoAi(true);
        foe.setHealth(10f);
        foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0));

        cast(ASSpells.AMBROSIUM_WELLSPRING.get(), 3, player);
        h.runAfterDelay(3, () -> {
            h.assertFalse(player.hasEffect(AetherEffects.INEBRIATION), "Wellspring must cure Aether Inebriation");
            h.assertFalse(player.hasEffect(MobEffects.POISON) || player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Wellspring initial burst must cleanse all harmful effects");
            h.assertFalse(player.isOnFire(), "Wellspring must extinguish fire");
            h.assertTrue(player.hasEffect(AetherEffects.REMEDY), "Wellspring must grant Aether Remedy immunity");
            h.assertTrue(player.getHealth() > 12f, "Wellspring must heal caster, hp=" + player.getHealth());
            h.assertTrue(player.getFoodData().getFoodLevel() == 11, "Wellspring initial pulse must restore 1 hunger, got "
                    + player.getFoodData().getFoodLevel());
            h.assertTrue(foe.getHealth() == 10f && foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && !foe.hasEffect(AetherEffects.REMEDY),
                    "Hostile enemies must not benefit from Wellspring");
            player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        });
        h.runAfterDelay(24, () -> {
            int remaining = (player.hasEffect(MobEffects.POISON) ? 1 : 0) + (player.hasEffect(MobEffects.WEAKNESS) ? 1 : 0);
            h.assertTrue(remaining == 1, "Follow-up Wellspring pulse should cleanse at most one non-inebriation debuff, remaining=" + remaining);
            h.assertTrue(player.getFoodData().getFoodLevel() == 11, "Follow-up pulse before stride should not restore hunger again, got "
                    + player.getFoodData().getFoodLevel());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void ambrosiumLanternLightsWallRevealsFoesAndPurifiesMimicBlock(GameTestHelper h) {
        var player = caster(h);
        // Place a solid wall at x=6 and a disguised Chest Mimic block on a second cast
        for (int y = 1; y <= 3; y++) {
            h.setBlock(new BlockPos(6, y, 4), Blocks.STONE);
        }
        Husk bystander = husk(h, 4, 4);
        bystander.setNoAi(true);
        Husk nearby = husk(h, 5, 6);
        nearby.setNoAi(true);

        cast(ASSpells.AMBROSIUM_LANTERN.get(), 2, player);
        h.runAfterDelay(8, () -> {
            h.assertTrue(h.getBlockState(new BlockPos(5, 2, 4)).is(ASBlocks.AMBROSIUM_LANTERN.get()),
                    "Lantern orb should pass bystander mob and place glowing lantern on the wall, got " + h.getBlockState(new BlockPos(5, 2, 4)));
            h.assertTrue(nearby.hasEffect(MobEffects.GLOWING), "Revelation pulse should highlight nearby hostiles");

            // Now test direct Mimic block purification
            h.setBlock(new BlockPos(5, 2, 4), Blocks.AIR);
            h.setBlock(new BlockPos(4, 2, 4), AetherBlocks.CHEST_MIMIC.get().defaultBlockState().setValue(ChestMimicBlock.FACING, Direction.WEST));
            cast(ASSpells.AMBROSIUM_LANTERN.get(), 2, player);
        });
        h.runAfterDelay(15, () -> {
            var state = h.getBlockState(new BlockPos(4, 2, 4));
            h.assertTrue(state.is(Blocks.CHEST) && state.getValue(ChestBlock.FACING) == Direction.WEST,
                    "Direct orb hit must purify ChestMimicBlock into a facing-matched real Chest, got " + state);
            h.assertTrue(h.getBlockEntity(new BlockPos(4, 2, 4)) instanceof ChestBlockEntity,
                    "Purified chest must have a ChestBlockEntity");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void ambrosiumLanternPurifiesWeakenedAwakenedMimic(GameTestHelper h) {
        var player = caster(h);
        Mimic mimic = h.spawn(AetherEntityTypes.MIMIC.get(), new BlockPos(4, 1, 4));
        mimic.setNoAi(true);
        mimic.setHealth(5f);
        BlockPos mimicPos = mimic.blockPosition();
        cast(ASSpells.AMBROSIUM_LANTERN.get(), 2, player);
        h.runAfterDelay(6, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, mimic.getBoundingBox().inflate(2)).isEmpty(),
                    "Purification must not also produce normal death drops");
            h.assertTrue(mimic.isRemoved(), "Weakened Mimic struck by Ambrosium Lantern should be transmuted");
            h.assertTrue(h.getLevel().getBlockState(mimicPos).is(Blocks.CHEST),
                    "Transmuted Mimic should become a real Chest at its feet, got " + h.getLevel().getBlockState(mimicPos));
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aercloudCharmGrantsStatsAndRescuesPlungeWithSynergy(GameTestHelper h) {
        var player = ASAccessoriesGameTests.tickingPlayer(h);
        double baseMana = player.getAttributeValue(AttributeRegistry.MAX_MANA);
        ItemStack charm = new ItemStack(ASItems.AERCLOUD_CHARM.get());
        if (ASConfig.useCuriosSlots()) {
            var curios = CuriosApi.getCuriosInventory(player).orElseThrow();
            curios.getStacksHandler("charm").orElseThrow().getStacks().setStackInSlot(0, charm);
        } else {
            AccessoriesCapability.get(player).getContainers().get("aether:accessory_slot").getAccessories().setItem(0, charm);
        }

        // Equip a spellbook containing Sky Anchor for synergy check
        ItemStack book = new ItemStack(ASItems.SLIDER_CODEX.get());
        ISpellContainer.get(book).mutableCopy();
        var mutable = ISpellContainer.get(book).mutableCopy();
        mutable.addSpell(ASSpells.SKY_ANCHOR.get(), 1, true);
        ISpellContainer.set(book, mutable.toImmutable());
        CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("spellbook").orElseThrow().getStacks().setStackInSlot(0, book);

        h.runAfterDelay(3, () -> {
            h.assertTrue(player.getAttributeValue(AttributeRegistry.MAX_MANA) > baseMana, "Aercloud Charm must grant Max Mana");
            h.assertTrue(AercloudCharmItem.hasCloudSpellSynergy(player), "Spellbook with Sky Anchor must activate charm synergy");

            MagicData magic = MagicData.getPlayerMagicData(player);
            magic.setMana(50f);
            player.setPos(player.getX(), player.getY() + 10, player.getZ());
            player.setOnGround(false);
            player.fallDistance = 8.0f;
            player.setDeltaMovement(0, -0.8, 0);

            boolean rescued = AercloudCharmItem.tryRescue(player);
            h.assertTrue(rescued, "Aercloud Charm must rescue a plunging survival player");
            h.assertTrue(player.fallDistance == 0f && player.getDeltaMovement().y > 0.4 && player.hasEffect(MobEffects.SLOW_FALLING),
                    "Rescue must zero fall distance, lift player, and grant Slow Falling");
            h.assertTrue(Math.abs(magic.getMana() - (50f - AercloudCharmItem.SYNERGY_MANA_COST)) < 0.1f,
                    "Synergy must halve rescue mana cost, mana=" + magic.getMana());
            h.assertTrue(player.getCooldowns().isOnCooldown(ASItems.AERCLOUD_CHARM.get()), "Charm must enter cooldown after rescue");
            h.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void utilityScrollsKeepEveryLevelAndDropInDungeons(GameTestHelper h) {
        checkScroll(h, ASSpells.SLIDER_CHARGE.get(), SchoolRegistry.ENDER_RESOURCE, 6, 240, 35, 65);
        checkScroll(h, ASSpells.GALE_BARRIER.get(), SchoolRegistry.EVOCATION_RESOURCE, 6, 360, 35, 65);
        checkScroll(h, ASSpells.SKY_ANCHOR.get(), SchoolRegistry.ENDER_RESOURCE, 5, 360, 40, 64);
        checkScroll(h, ASSpells.AMBROSIUM_WELLSPRING.get(), SchoolRegistry.HOLY_RESOURCE, 5, 720, 55, 95);
        checkScroll(h, ASSpells.AMBROSIUM_LANTERN.get(), SchoolRegistry.HOLY_RESOURCE, 5, 160, 20, 36);

        verifyScrolls(h, "bronze", ASSpells.SLIDER_CHARGE.get(), ASSpells.GALE_BARRIER.get(),
                ASSpells.AMBROSIUM_WELLSPRING.get(), ASSpells.AMBROSIUM_LANTERN.get());
        verifyScrolls(h, "silver", ASSpells.SKY_ANCHOR.get(), ASSpells.GALE_BARRIER.get(), ASSpells.AMBROSIUM_WELLSPRING.get());
        verifyScrolls(h, "gold", ASSpells.SKY_ANCHOR.get());
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void spellAnimationsAreValidAndMobCompatible(GameTestHelper h) {
        Set<AbstractSpell> mobCastSpells = Set.of(
                ASSpells.THUNDER_CRYSTAL.get(),
                ASSpells.RADIANT_JAVELIN.get(),
                ASSpells.ZEPHYR_BLAST.get(),
                ASSpells.GRAVITITE_SURGE.get(),
                ASSpells.VALKYRIE_LUNGE.get(),
                ASSpells.SOLAR_FLARE.get(),
                ASSpells.SUMMON_FIRE_MINION.get()
        );
        for (var entry : ASSpells.SPELLS.getEntries()) {
            AbstractSpell spell = entry.get();
            AnimationHolder start = spell.getCastStartAnimation();
            AnimationHolder finish = spell.getCastFinishAnimation();
            h.assertTrue(start != null && start.getForPlayer().isPresent(),
                    "Spell must define a start player animation: " + spell.getSpellId());
            h.assertTrue(finish != null, "Spell must define a non-null finish animation: " + spell.getSpellId());
            if (spell.getCastType() == CastType.INSTANT) {
                h.assertTrue(finish.isPass || finish.getForPlayer().isEmpty(),
                        "Instant spell must not overwrite its start animation with a finish animation: " + spell.getSpellId());
            }
            if (mobCastSpells.contains(spell)) {
                h.assertTrue("irons_spellbooks".equals(start.getForPlayer().orElseThrow().getNamespace()),
                        "Mob-cast spell start animation must use irons_spellbooks namespace for GeckoLib compatibility: " + spell.getSpellId());
                finish.getForPlayer().ifPresent(id -> h.assertTrue("irons_spellbooks".equals(id.getNamespace()),
                        "Mob-cast spell finish animation must use irons_spellbooks namespace: " + spell.getSpellId()));
            }
        }
        h.assertTrue(ASSpells.AMBROSIUM_WELLSPRING.get().getCastStartAnimation() == SpellAnimations.ANIMATION_LONG_CAST
                        && ASSpells.AMBROSIUM_WELLSPRING.get().getCastFinishAnimation() == SpellAnimations.ANIMATION_LONG_CAST_FINISH,
                "Ambrosium Wellspring must use Fortify's LONG cast animations");
        h.assertTrue(ASSpells.SKY_ANCHOR.get().getCastStartAnimation() == SpellAnimations.ANIMATION_LONG_CAST_FINISH
                        && ASSpells.GALE_BARRIER.get().getCastStartAnimation() == SpellAnimations.ANIMATION_LONG_CAST_FINISH,
                "Sky Anchor and Gale Barrier must use Fortify's cast release animation");
        h.assertTrue(ASSpells.AMBROSIUM_LANTERN.get().getCastStartAnimation() == SpellAnimations.SLASH_ANIMATION,
                "Ambrosium Lantern must match Holy Halo's SLASH_ANIMATION");
        h.assertTrue(ASSpells.THORN_SPIKES.get().getCastFinishAnimation().isPass,
                "Thorn Spikes must use pass() on finish so TOUCH_GROUND does not snap up");
        h.assertTrue(ASSpells.SUMMON_MOA.get().getCastFinishAnimation().getForPlayer().isEmpty()
                        && !ASSpells.SUMMON_MOA.get().getCastFinishAnimation().isPass,
                "Summon Moa must cancel cast pose cleanly on mount with AnimationHolder.none()");
        h.succeed();
    }

    private static void checkScroll(GameTestHelper h, AbstractSpell spell, ResourceLocation school, int maxLevel,
                                    int cooldownTicks, int minMana, int maxMana) {
        var defaults = spell.getDefaultConfig();
        h.assertTrue(defaults.schoolResource.equals(school) && defaults.cooldownInSeconds * 20 == cooldownTicks,
                "Unexpected defaults for " + spell.getSpellId());
        h.assertTrue(spell.getMinLevel() == 1 && defaults.maxLevel == maxLevel && spell.getManaCost(1) == minMana
                && spell.getManaCost(maxLevel) == maxMana, "Unexpected levels or mana for " + spell.getSpellId());
        for (int level = 1; level <= maxLevel; level++) {
            var stack = new ItemStack(ItemRegistry.SCROLL.get());
            ISpellContainer.createScrollContainer(spell, level, stack);
            var slot = ISpellContainer.get(stack.copy()).getSpellAtIndex(0);
            h.assertTrue(slot.getSpell() == spell && slot.getLevel() == level,
                    "Scroll did not retain " + spell.getSpellId() + " level " + level);
        }
    }

    private static void verifyScrolls(GameTestHelper h, String tier, AbstractSpell... expected) {
        var id = ResourceLocation.fromNamespaceAndPath("aether", "chests/dungeon/" + tier + "/" + tier + "_dungeon_reward");
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id));
        var params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, h.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        var missing = new HashSet<>(Set.of(expected));
        for (int i = 0; i < 800 && !missing.isEmpty(); i++) {
            for (var stack : table.getRandomItems(params)) {
                if (stack.is(ItemRegistry.SCROLL.get())) {
                    for (var slot : ISpellContainer.get(stack).getActiveSpells()) {
                        missing.remove(slot.getSpell());
                    }
                }
            }
        }
        h.assertTrue(missing.isEmpty(), "New scrolls missing from " + tier + " rewards: " + missing);
    }
}
