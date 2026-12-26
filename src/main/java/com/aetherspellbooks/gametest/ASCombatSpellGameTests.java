package com.aetherspellbooks.gametest;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.entity.AetherBolt;
import com.aetherspellbooks.entity.HolyHalo;
import com.aetherspellbooks.entity.ThornArc;
import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.spells.ThornSlashSpell;
import com.aetherteam.aether.effect.AetherEffects;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.Set;

import static com.aetherspellbooks.gametest.ASSpellGameTests.cast;
import static com.aetherspellbooks.gametest.ASSpellGameTests.casterAt;
import static com.aetherspellbooks.gametest.ASSpellGameTests.floor;
import static com.aetherspellbooks.gametest.ASSpellGameTests.husk;

@GameTestHolder(AetherSpellbooks.MODID)
@PrefixGameTestTemplate(false)
public class ASCombatSpellGameTests {
    private static final String BATCH = "aether_combat_spells";

    private static ServerPlayer caster(GameTestHelper h) {
        floor(h);
        return casterAt(h, 1.5, 1, 4.5, -90);
    }

    private static Husk stillHusk(GameTestHelper h, int x, int z) {
        Husk target = husk(h, x, z);
        target.setBaby(false);
        target.setNoAi(true);
        return target;
    }

    private static Cow cow(GameTestHelper h, int x, int z) {
        Cow target = h.spawn(EntityType.COW, new BlockPos(x, 1, z));
        target.setNoAi(true);
        return target;
    }

    private static void wall(GameTestHelper h, int x) {
        for (int y = 1; y <= 3; y++) h.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
    }

    private static HolyHalo throwHalo(GameTestHelper h, ServerPlayer player) {
        cast(ASSpells.HOLY_HALO.get(), 1, player);
        var halos = h.getLevel().getEntitiesOfClass(HolyHalo.class, player.getBoundingBox().inflate(2), e -> e.getOwner() == player);
        h.assertTrue(halos.size() == 1, "Exactly one halo should leave the caster");
        return halos.get(0);
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void thornShardIsSingleStraightAndNonPoisonous(GameTestHelper h) {
        var player = caster(h);
        var first = cow(h, 4, 4);
        var second = stillHusk(h, 7, 4);
        cast(ASSpells.THORN_SHARD.get(), 10, player);
        var bolts = h.getLevel().getEntitiesOfClass(AetherBolt.class, player.getBoundingBox().inflate(2), b -> b.getOwner() == player);
        h.assertTrue(bolts.size() == 1 && bolts.get(0).isThorn() && bolts.get(0).isNoGravity(), "Max level still fires one straight thorn");
        h.runAfterDelay(6, () -> {
            h.assertTrue(first.getHealth() < first.getMaxHealth() && first.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Thorn must damage and slow");
            h.assertFalse(first.hasEffect(MobEffects.POISON) || first.hasEffect(AetherEffects.INEBRIATION), "Thorn must not poison");
            h.assertTrue(second.getHealth() == second.getMaxHealth() && bolts.get(0).isRemoved(), "Thorn should stop at the first hit");
        });
        h.runAfterDelay(25, () -> {
            h.assertFalse(first.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Thorn's slow should be brief");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void pointBlankThornCannotMissOrPierce(GameTestHelper h) {
        var player = caster(h);
        var first = stillHusk(h, 2, 4);
        first.setPos(player.position().add(0.50, 0, 0));
        var second = stillHusk(h, 3, 4);
        cast(ASSpells.THORN_SHARD.get(), 1, player);
        h.runAfterDelay(4, () -> {
            h.assertTrue(first.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Starting inside the inflated hit box must count");
            h.assertTrue(second.getHealth() == second.getMaxHealth(), "A second nearby mob must be spared");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void mobThornAimsPastAnAlly(GameTestHelper h) {
        floor(h);
        var caster = h.spawn(ASEntities.VALKYRIE_SORCERESS.get(), new BlockPos(1, 1, 4));
        var ally = h.spawn(ASEntities.SOLAR_ACOLYTE.get(), new BlockPos(4, 1, 4));
        caster.setNoAi(true);
        ally.setNoAi(true);
        var target = stillHusk(h, 7, 4);
        caster.setTarget(target);
        caster.setYRot(90);
        ASSpells.THORN_SHARD.get().onCast(h.getLevel(), 1, caster, CastSource.MOB, caster.getMagicData());
        h.runAfterDelay(8, () -> {
            h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "A mob should fire at its target even before its body turns");
            h.assertTrue(ally.getHealth() == ally.getMaxHealth() && !ally.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Ally must be unharmed");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void crimsonBoltLeechesOnlyOnce(GameTestHelper h) {
        var player = caster(h);
        player.setHealth(8);
        var first = stillHusk(h, 4, 4);
        var second = stillHusk(h, 6, 4);
        cast(ASSpells.CRIMSON_BOLT.get(), 1, player);
        h.assertTrue(player.getHealth() == 8, "Casting alone must not heal");
        h.runAfterDelay(8, () -> {
            h.assertTrue(first.getHealth() < first.getMaxHealth() && second.getHealth() == second.getMaxHealth(), "Bolt must hit a single target");
            h.assertTrue(player.getHealth() > 8 && player.getHealth() < 9.1, "Expected one small leech, got " + player.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void wallBlocksBothBoltsAndHealing(GameTestHelper h) {
        var player = caster(h);
        player.setHealth(8);
        wall(h, 2);
        var target = stillHusk(h, 4, 4);
        cast(ASSpells.THORN_SHARD.get(), 1, player);
        cast(ASSpells.CRIMSON_BOLT.get(), 1, player);
        h.runAfterDelay(6, () -> {
            h.assertTrue(target.getHealth() == target.getMaxHealth() && player.getHealth() == 8, "A blocked bolt cannot drain health");
            h.assertTrue(h.getLevel().getEntitiesOfClass(AetherBolt.class, player.getBoundingBox().inflate(10), b -> b.getOwner() == player).isEmpty(),
                    "Both bolts should disappear on block impact");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void blockedDamageHasNoSecondaryEffects(GameTestHelper h) {
        var player = caster(h);
        player.setHealth(8);
        Cow target = cow(h, 3, 4);
        target.setInvulnerable(true);
        cast(ASSpells.CRIMSON_BOLT.get(), 1, player);
        cast(ASSpells.THORN_SHARD.get(), 1, player);
        cast(ASSpells.THORN_SLASH.get(), 1, player);
        h.runAfterDelay(6, () -> {
            h.assertTrue(player.getHealth() == 8 && target.getHealth() == target.getMaxHealth(), "No damage must mean no healing");
            h.assertFalse(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || target.hasEffect(MobEffects.POISON),
                    "Resisted hits must not apply debuffs");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void haloPiercesOncePerLegEvenNextToWall(GameTestHelper h) {
        var player = caster(h);
        var near = cow(h, 3, 4);
        var far = cow(h, 6, 4);
        var behind = stillHusk(h, 8, 4);
        wall(h, 7);
        var halo = throwHalo(h, player);
        h.runAfterDelay(6, () -> {
            h.assertTrue(halo.isTurning(), "Halo must stop at wall before reversing");
            double clearance = h.absoluteVec(new Vec3(7, 1, 4)).x - halo.getX();
            h.assertTrue(clearance > 0.65 && clearance < 0.9, "The ring should flip clear of the wall, got " + clearance);
            for (Cow target : new Cow[]{near, far}) {
                h.assertTrue(Math.abs(target.getMaxHealth() - target.getHealth() - 4) < 0.01, "Expected one outbound hit, HP " + target.getHealth());
            }
        });
        h.runAfterDelay(20, () -> {
            float expectedTotal = 4f + 4f * HolyHalo.REPEAT_RETURN_RATIO;
            for (Cow target : new Cow[]{near, far}) {
                h.assertTrue(Math.abs(target.getMaxHealth() - target.getHealth() - expectedTotal) < 0.02,
                        "Expected outbound + reduced repeat return (" + expectedTotal + "), HP " + target.getHealth() + " at " + target.position() + ", ring " + halo.position());
            }
            h.assertTrue(behind.getHealth() == behind.getMaxHealth() && player.getHealth() == player.getMaxHealth(), "Wall and owner must be safe");
            h.assertTrue(halo.isRemoved(), "Returned halo must vanish");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void haloTurnsAtRangeInOpenSky(GameTestHelper h) {
        // A reused Forge test world can have a deepslate ceiling just above the cleared template.
        int sky = h.getLevel().getMaxBuildHeight() - 36 - h.absolutePos(BlockPos.ZERO).getY();
        var player = casterAt(h, 4.5, sky, 4.5, 0);
        player.setNoGravity(true);
        player.setXRot(-90);
        var halo = throwHalo(h, player);
        Vec3 start = halo.position();
        h.runAfterDelay(15, () -> {
            h.assertTrue(halo.isTurning() && Math.abs(halo.distanceToSqr(start) - HolyHalo.RANGE * HolyHalo.RANGE) < 0.25,
                    "Expected the full flight from " + start + " to " + halo.position() + ", squared distance "
                            + halo.distanceToSqr(start) + ", tick " + halo.tickCount + ", removed " + halo.isRemoved()
                            + ", turning " + halo.isTurning() + ", owner " + player.position());
        });
        h.runAfterDelay(38, () -> {
            h.assertTrue(halo.isRemoved() && halo.distanceToSqr(start) < 1, "A vertical shot should reach the caster again");
            h.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void haloFollowsASidestep(GameTestHelper h) {
        var player = caster(h);
        wall(h, 7);
        var flank = stillHusk(h, 3, 6);
        var halo = throwHalo(h, player);
        h.runAfterDelay(6, () -> {
            h.assertTrue(flank.getHealth() == flank.getMaxHealth(), "Target must be clear of the outbound path");
            player.moveTo(player.getX(), player.getY(), player.getZ() + 3, -90, 0);
        });
        h.runAfterDelay(22, () -> {
            float taken = flank.getMaxHealth() - flank.getHealth();
            h.assertTrue(halo.isRemoved() && taken > 3.2f,
                    "Fresh return target should take full damage (not reduced repeat), taken=" + taken + " at " + player.position() + ", " + halo.position() + ", " + flank.position());
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void haloCannotTunnelOnReturn(GameTestHelper h) {
        var player = caster(h);
        wall(h, 7);
        var halo = throwHalo(h, player);
        h.runAfterDelay(6, () -> wall(h, 4));
        h.runAfterDelay(20, () -> {
            h.assertTrue(halo.isRemoved() && halo.getX() >= h.absoluteVec(new Vec3(4, 1, 4)).x, "New wall must block the returning halo");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void haloEndsWithCaster(GameTestHelper h) {
        var player = caster(h);
        var halo = throwHalo(h, player);
        h.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        h.runAfterDelay(3, () -> {
            h.assertTrue(halo.isRemoved(), "A lost owner should end the halo");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void thornSlashChecksArcCoverAndPoison(GameTestHelper h) {
        var player = caster(h);
        var front = cow(h, 3, 3);
        var side = cow(h, 2, 6);
        var behind = cow(h, 0, 4);
        var distant = cow(h, 6, 4);
        var sheltered = cow(h, 4, 4);
        wall(h, 3);
        cast(ASSpells.THORN_SLASH.get(), 1, player);
        for (Cow victim : new Cow[]{front, side}) {
            var effect = victim.getEffect(MobEffects.POISON);
            h.assertTrue(victim.getHealth() < victim.getMaxHealth() && effect != null && effect.getDuration() == ThornSlashSpell.POISON_TICKS
                            && effect.getAmplifier() == 1,
                    "Both sides of the sweep should take a single hit and short Poison II");
        }
        for (Cow safe : new Cow[]{behind, distant, sheltered}) {
            h.assertTrue(safe.getHealth() == safe.getMaxHealth() && !safe.hasEffect(MobEffects.POISON), "Respect facing, range and solid walls");
        }
        h.runAfterDelay(15, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(ThornArc.class, player.getBoundingBox().inflate(2)).isEmpty(), "Slash visual should expire");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void thornSlashGainsWeaponDamageButRespectsUndead(GameTestHelper h) {
        var player = caster(h);
        var target = stillHusk(h, 3, 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        player.doTick(); // A disconnected FakePlayer has no connection tick to apply equipment modifiers.
        h.runAfterDelay(2, () -> {
            cast(ASSpells.THORN_SLASH.get(), 1, player);
            h.assertTrue(target.getHealth() < target.getMaxHealth() - 5, "Weapon damage should improve the sweep, HP " + target.getHealth());
            h.assertFalse(target.hasEffect(MobEffects.POISON), "Vanilla undead immunity must be preserved");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void alliedCastersAreSafeFromTheSweep(GameTestHelper h) {
        floor(h);
        var caster = h.spawn(ASEntities.VALKYRIE_SORCERESS.get(), new BlockPos(2, 1, 4));
        var ally = h.spawn(ASEntities.SOLAR_ACOLYTE.get(), new BlockPos(4, 1, 3));
        caster.setNoAi(true);
        ally.setNoAi(true);
        caster.setYHeadRot(-90);
        var victim = cow(h, 4, 5);
        ASSpells.THORN_SLASH.get().onCast(h.getLevel(), 1, caster, CastSource.MOB, caster.getMagicData());
        h.assertTrue(victim.hasEffect(MobEffects.POISON), "A mob should be able to sweep");
        h.assertTrue(ally.getHealth() == ally.getMaxHealth() && !ally.hasEffect(MobEffects.POISON), "The sweep must ignore allies");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void combatSpellScrollsKeepEveryLevel(GameTestHelper h) {
        checkScroll(h, ASSpells.THORN_SHARD.get(), SchoolRegistry.NATURE_RESOURCE, 10, 20, 9, 27);
        checkScroll(h, ASSpells.HOLY_HALO.get(), SchoolRegistry.HOLY_RESOURCE, 6, 100, 20, 40);
        checkScroll(h, ASSpells.THORN_SLASH.get(), SchoolRegistry.NATURE_RESOURCE, 5, 200, 28, 56);
        checkScroll(h, ASSpells.CRIMSON_BOLT.get(), SchoolRegistry.BLOOD_RESOURCE, 8, 40, 14, 28);
        h.succeed();
    }

    private static void checkScroll(GameTestHelper h, AbstractSpell spell, ResourceLocation school, int maxLevel,
                                    int cooldownTicks, int minMana, int maxMana) {
        // Standalone GameTests run without player login. CombatRenderCheck also checks the live, synced values.
        var defaults = spell.getDefaultConfig();
        h.assertTrue(defaults.schoolResource.equals(school) && defaults.cooldownInSeconds * 20 == cooldownTicks,
                "Unexpected defaults for " + spell.getSpellId());
        h.assertTrue(spell.getMinLevel() == 1 && defaults.maxLevel == maxLevel && spell.getManaCost(1) == minMana
                        && spell.getManaCost(maxLevel) == maxMana, "Unexpected default levels or mana on " + spell.getSpellId());
        for (int level = 1; level <= maxLevel; level++) {
            var stack = new ItemStack(ItemRegistry.SCROLL.get());
            ISpellContainer.createScrollContainer(spell, level, stack);
            var slot = ISpellContainer.get(stack.copy()).getSpellAtIndex(0);
            h.assertTrue(slot.getSpell() == spell && slot.getLevel() == level,
                    "Scroll did not retain " + spell.getSpellId() + " level " + level);
        }
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void combatScrollsInDungeonRewards(GameTestHelper h) {
        verifyScrolls(h, "bronze", ASSpells.THORN_SHARD.get(), ASSpells.CRIMSON_BOLT.get());
        verifyScrolls(h, "silver", ASSpells.HOLY_HALO.get(), ASSpells.THORN_SLASH.get());
        h.succeed();
    }

    private static void verifyScrolls(GameTestHelper h, String tier, AbstractSpell first, AbstractSpell second) {
        var id = ResourceLocation.fromNamespaceAndPath("aether", "chests/dungeon/" + tier + "/" + tier + "_dungeon_reward");
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, id));
        var params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, h.absoluteVec(Vec3.ZERO))
                .create(LootContextParamSets.CHEST);
        var missing = new HashSet<>(Set.of(first, second));
        for (int i = 0; i < 500 && !missing.isEmpty(); i++) {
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
