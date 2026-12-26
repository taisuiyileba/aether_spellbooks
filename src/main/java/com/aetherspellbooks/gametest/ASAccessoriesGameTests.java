package com.aetherspellbooks.gametest;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.config.ASConfig;
import com.aetherspellbooks.event.ASEvents;
import com.aetherspellbooks.item.ZaniteFocusPendantItem;
import com.aetherspellbooks.registry.ASItems;
import com.aetherspellbooks.registry.ASSpells;
import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.slot.SlotReference;
import io.wispforest.accessories.impl.PlayerEquipControl;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@GameTestHolder(AetherSpellbooks.MODID)
@PrefixGameTestTemplate(false)
public class ASAccessoriesGameTests {
    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 40)
    public static void accessoriesEquipFromUseInCuriosSlots(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "asb-right-click"));
        level.addNewPlayer(player);
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        Map<Item, List<String>> expected = Map.of(
                ASItems.AMBROSIUM_RING.get(), List.of("aether:ring_slot", "ring"),
                ASItems.ZANITE_FOCUS_PENDANT.get(), List.of("aether:pendant_slot", "necklace"),
                ASItems.GRAVITITE_CASTING_GLOVES.get(), List.of("aether:gloves_slot", "hands"),
                ASItems.VALKYRIE_MANTLE.get(), List.of("aether:cape_slot", "back"));
        expected.forEach((item, slots) -> {
            if (ASConfig.hasCuriosCompatLayer()) {
                var accessories = AccessoriesCapability.get(player);
                accessories.getHolder().equipControl(PlayerEquipControl.MUST_NOT_CROUCH);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
                helper.assertTrue(player.getMainHandItem().isEmpty() && accessories.getContainers().values().stream()
                                .anyMatch(c -> c.getSize() > 0 && c.getAccessories().getItem(0).is(item)),
                        item + " must equip via Accessories from use, hand=" + player.getMainHandItem());
                return;
            }
            // With the bridge disabled, occupy the native slot so Accessories cannot intercept use.
            var nativeSlot = AccessoriesCapability.get(player).getContainers().get(slots.getFirst());
            if (nativeSlot != null) {
                for (int i = 0; i < nativeSlot.getSize(); i++) {
                    nativeSlot.getAccessories().setItem(i, new ItemStack(item));
                }
            }
            for (String target : List.of(slots.get(1), "curio")) {
                inventory.getCurios().values().forEach(handler -> {
                    for (int i = 0; i < handler.getSlots(); i++) {
                        handler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
                    }
                });
                // Force the real right-click event to use this slot rather than another matching slot.
                for (String other : List.of(slots.get(1), "curio")) {
                    if (!other.equals(target)) {
                        var occupied = inventory.getStacksHandler(other).orElseThrow().getStacks();
                        for (int i = 0; i < occupied.getSlots(); i++) occupied.setStackInSlot(i, new ItemStack(item));
                    }
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
                var use = new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND);
                NeoForge.EVENT_BUS.post(use);
                helper.assertTrue(use.isCanceled() && player.getMainHandItem().isEmpty()
                                && inventory.getStacksHandler(target).orElseThrow().getStacks().getStackInSlot(0).is(item),
                        item + " should equip from use into " + target + " and leave the survival hotbar");
            }
        });
        level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 60)
    public static void aetherAccessoriesGrantStatsAndPendantWears(GameTestHelper helper) {
        if (ASConfig.useCuriosSlots()) {
            checkEffects(helper, false, "necklace", "back");
        } else {
            checkEffects(helper, true, "aether:pendant_slot", "aether:cape_slot");
        }
    }

    /** Both accessory systems accept the matching slot and provide the same attributes. */
    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 40)
    public static void accessoriesFitAetherAndCuriosSlots(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "asb-slots"));
        level.addNewPlayer(player);
        var inventory = AccessoriesCapability.get(player);
        Map<Item, List<String>> expected = Map.of(
                ASItems.AMBROSIUM_RING.get(), List.of("aether:ring_slot", "ring"),
                ASItems.ZANITE_FOCUS_PENDANT.get(), List.of("aether:pendant_slot", "necklace"),
                ASItems.GRAVITITE_CASTING_GLOVES.get(), List.of("aether:gloves_slot", "hands"),
                ASItems.VALKYRIE_MANTLE.get(), List.of("aether:cape_slot", "back"));
        var curios = CuriosApi.getCuriosInventory(player).orElseThrow();
        boolean usesCurios = ASConfig.useCuriosSlots();
        expected.forEach((item, slots) -> {
            String aetherSlot = slots.get(0);
            String curiosSlot = slots.get(1);
            var stack = new ItemStack(item);
            if (ASConfig.hasCuriosCompatLayer()) {
                String mapped = curiosSlot.equals("hands") ? "hand" : curiosSlot;
                var types = AccessoriesAPI.getStackSlotTypes(player, stack).stream().map(t -> t.name()).toList();
                for (String id : List.of(aetherSlot, mapped)) {
                    var ref = SlotReference.of(player, id, 0);
                    helper.assertTrue(types.contains(id) && AccessoriesAPI.canInsertIntoSlot(stack, ref),
                            item + " must fit " + id + ", got " + types);
                    helper.assertTrue(!AccessoriesAPI.getAttributeModifiers(stack, ref).getAttributeModifiers(true).isEmpty(),
                            item + " must grant attributes in " + id);
                }
                return;
            }
            var types = AccessoriesAPI.getStackSlotTypes(player, stack).stream().map(t -> t.name()).toList();
            helper.assertTrue(usesCurios ? !types.contains(aetherSlot) : types.equals(List.of(aetherSlot)),
                    item + " has unexpected Accessories slots " + types);
            // Curios' generic curio slot deliberately accepts every tagged curio.
            CuriosApi.getSlots(level).keySet().stream().filter(id -> !id.equals("curio")).forEach(id -> helper.assertTrue(
                    CuriosApi.isStackValid(new SlotContext(id, player, 0, false, true), stack) == id.equals(curiosSlot),
                    item + " should fit only the Curios slot " + curiosSlot + ", checked " + id));
            var context = new SlotContext(curiosSlot, player, 0, false, true);
            var curiosModifiers = CuriosApi.getAttributeModifiers(context, CuriosApi.getSlotId(context), stack);
            helper.assertTrue(!curiosModifiers.isEmpty(), item + " should grant Curios attributes");
            if (!usesCurios) {
                var equipped = inventory.attemptToEquipAccessory(stack.copy());
                helper.assertTrue(equipped != null && equipped.slotName().equals(aetherSlot),
                        item + " should equip into " + aetherSlot + ", went to " + (equipped == null ? "nothing" : equipped.slotName()));
                var aetherModifiers = AccessoriesAPI.getAttributeModifiers(equipped.getStack(), equipped).getAttributeModifiers(true);
                helper.assertTrue(curiosModifiers.size() == aetherModifiers.size(), item + " should grant the same number of modifiers");
                curiosModifiers.forEach((attribute, modifier) -> helper.assertTrue(
                        aetherModifiers.get(attribute).stream().anyMatch(other ->
                                Math.abs(other.amount() - modifier.amount()) < 1e-6 && other.operation() == modifier.operation()),
                        item + " should grant the same " + attribute + " bonus in both systems"));
            }
            var handler = curios.getStacksHandler(curiosSlot).orElseThrow();
            helper.assertTrue(handler.getStacks().isItemValid(0, stack), item + " should be accepted by its Curios inventory slot");
            curios.setEquippedCurio(curiosSlot, 0, stack.copy());
            helper.assertTrue(curios.isEquipped(item), item + " should equip in Curios");
        });
        helper.assertTrue(CuriosApi.isStackValid(new SlotContext("spellbook", player, 0, false, true),
                new ItemStack(ASItems.VALKYRIE_GRIMOIRE.get())), "spellbooks keep the Curios spellbook slot");
        level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 60)
    public static void curiosPendantWearsAndMantleSoftensFalls(GameTestHelper helper) {
        checkEffects(helper, false, "necklace", "back");
    }


    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 60)
    public static void genericCuriosPendantWearsAndMantleSoftensFalls(GameTestHelper helper) {
        if (ASConfig.hasCuriosCompatLayer()) {
            // No generic curio in the layer. Exercise explicit insertion into both native slots instead.
            checkEffects(helper, false, "aether:pendant_slot", "aether:cape_slot");
        } else {
            checkEffects(helper, false, "curio", "curio");
        }
    }

    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 40)
    public static void unsupportedSlotsDoNotActivateEffects(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "asb-wrong-slots"));
        level.addNewPlayer(player);
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        var pendant = new ItemStack(ASItems.ZANITE_FOCUS_PENDANT.get());
        // Force unsupported slots, as a pack could do by overriding its validators.
        inventory.setEquippedCurio("ring", 0, pendant);
        inventory.setEquippedCurio("hands", 0, new ItemStack(ASItems.VALKYRIE_MANTLE.get()));
        castEvent(player);
        helper.assertTrue(pendant.getDamageValue() == 0, "an inactive pendant must not wear");
        assertFall(helper, player, 1, "an inactive mantle must not soften falls");
        level.removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "aether_spellbooks_accessories", timeoutTicks = 40)
    public static void genericCuriosAccessoriesApplyAndRemoveLiveAttributes(GameTestHelper helper) {
        var player = tickingPlayer(helper);
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        var attrs = List.of(AttributeRegistry.MANA_REGEN, AttributeRegistry.SPELL_POWER,
                AttributeRegistry.CAST_TIME_REDUCTION, AttributeRegistry.ENDER_SPELL_POWER,
                AttributeRegistry.HOLY_SPELL_POWER, AttributeRegistry.MAX_MANA);
        double[] baseline = attrs.stream().mapToDouble(player::getAttributeValue).toArray();
        var items = List.of(ASItems.AMBROSIUM_RING.get(), ASItems.ZANITE_FOCUS_PENDANT.get(),
                ASItems.GRAVITITE_CASTING_GLOVES.get(), ASItems.VALKYRIE_MANTLE.get());
        // The layer exposes the shared Accessories inventory through Curios, without a generic curio.
        boolean shared = ASConfig.hasCuriosCompatLayer();
        var slots = shared ? List.of("ring", "necklace", "hands", "back")
                : java.util.Collections.nCopies(items.size(), "curio");
        for (int i = 0; i < items.size(); i++) {
            int index = shared ? 0 : i;
            var stack = new ItemStack(items.get(i));
            var handler = inventory.getStacksHandler(slots.get(i)).orElseThrow().getStacks();
            helper.assertTrue(handler.isItemValid(index, stack), items.get(i) + " must fit " + slots.get(i));
            inventory.setEquippedCurio(slots.get(i), index, stack);
        }
        helper.runAfterDelay(4, () -> {
            var pendant = inventory.getStacksHandler(slots.get(1)).orElseThrow().getStacks().getStackInSlot(shared ? 0 : 1);
            double[] bonuses = {0.15, ZaniteFocusPendantItem.getSpellPowerBonus(pendant), 0.10, 0.08, 0.10, 50};
            for (int i = 0; i < attrs.size(); i++) {
                double expected = baseline[i] + bonuses[i] * (i == 5 ? 1 : player.getAttribute(attrs.get(i)).getBaseValue());
                assertAttribute(helper, player, attrs.get(i), expected, "generic curio equipped attribute " + i);
            }
            for (int i = 0; i < items.size(); i++) inventory.setEquippedCurio(slots.get(i), shared ? 0 : i, ItemStack.EMPTY);
        });
        helper.runAfterDelay(8, () -> {
            for (int i = 0; i < attrs.size(); i++) assertAttribute(helper, player, attrs.get(i), baseline[i], "removed generic attribute " + i);
            helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            helper.succeed();
        });
    }

    private static void checkEffects(GameTestHelper helper, boolean aetherAccessories, String pendantSlot, String mantleSlot) {
        var player = tickingPlayer(helper);
        double baseline = player.getAttributeValue(AttributeRegistry.SPELL_POWER);
        double base = player.getAttribute(AttributeRegistry.SPELL_POWER).getBaseValue();
        var equipped = equipEffects(helper, player, aetherAccessories, pendantSlot, mantleSlot,
                new ItemStack(ASItems.ZANITE_FOCUS_PENDANT.get()), new ItemStack(ASItems.VALKYRIE_MANTLE.get()));
        var pendant = equipped.pendant();
        helper.runAfterDelay(4, () -> {
            assertAttribute(helper, player, AttributeRegistry.SPELL_POWER, baseline + base * ZaniteFocusPendantItem.getSpellPowerBonus(pendant), "fresh pendant");
            assertFall(helper, player, ASEvents.MANTLE_FALL_DAMAGE_MULTIPLIER, "equipped mantle");
            castEvent(player);
            helper.assertTrue(pendant.getDamageValue() == 1, "one cast must wear the pendant exactly once");
        });
        helper.runAfterDelay(8, () -> {
            assertAttribute(helper, player, AttributeRegistry.SPELL_POWER, baseline + base * ZaniteFocusPendantItem.getSpellPowerBonus(pendant), "worn pendant");
            helper.assertTrue(player.getAttributeValue(AttributeRegistry.SPELL_POWER) > baseline + base * com.aetherspellbooks.config.ASConfig.PENDANT_MIN_SPELL_POWER.get(),
                    "wear must increase the player's actual spell power");
            pendant.setDamageValue(pendant.getMaxDamage() - 2);
        });
        helper.runAfterDelay(12, () -> {
            assertAttribute(helper, player, AttributeRegistry.SPELL_POWER, baseline + base * ZaniteFocusPendantItem.getSpellPowerBonus(pendant), "nearly depleted pendant");
            castEvent(player);
            helper.assertTrue(ZaniteFocusPendantItem.isDepleted(pendant), "the final cast must deplete the pendant");
        });
        helper.runAfterDelay(16, () -> {
            assertAttribute(helper, player, AttributeRegistry.SPELL_POWER, baseline, "depletion must remove the player's modifier");
            pendant.setDamageValue(0);
        });
        helper.runAfterDelay(20, () -> {
            assertAttribute(helper, player, AttributeRegistry.SPELL_POWER, baseline + base * ZaniteFocusPendantItem.getSpellPowerBonus(pendant), "repair must restore the player's modifier");
            equipped.unequip().run();
        });
        helper.runAfterDelay(24, () -> {
            assertAttribute(helper, player, AttributeRegistry.SPELL_POWER, baseline, "unequipping must remove the player's modifier");
            assertFall(helper, player, 1, "unequipped mantle");
            helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "aether_spellbooks_accessories")
    public static void accessorySurvivesPlayerReload(GameTestHelper helper) {
        var player = tickingPlayer(helper);
        var item = ASItems.ZANITE_FOCUS_PENDANT.get();
        var pendant = new ItemStack(item);
        pendant.setDamageValue(17);
        if (ASConfig.useCuriosSlots()) {
            CuriosApi.getCuriosInventory(player).orElseThrow().setEquippedCurio("necklace", 0, pendant);
        } else {
            AccessoriesCapability.get(player).getContainers().get("aether:pendant_slot").getAccessories().setItem(0, pendant);
        }
        helper.runAfterDelay(3, () -> {
            var data = player.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            var restored = new FakePlayer(helper.getLevel(), player.getGameProfile());
            helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            restored.load(data);
            helper.getLevel().addNewPlayer(restored);
            helper.runAfterDelay(3, () -> {
                var matches = new java.util.ArrayList<ItemStack>();
                com.aetherspellbooks.compat.AccessoriesCompat.forEachEquipped(restored, s -> s.is(item), matches::add);
                helper.assertTrue(matches.size() == 1 && matches.getFirst().getDamageValue() == 17
                                && restored.getInventory().countItem(item) == 0,
                        "reload must retain one worn pendant with its original damage");
                helper.getLevel().removePlayerImmediately(restored, Entity.RemovalReason.DISCARDED);
                helper.succeed();
            });
        });
    }

    /** A disconnected GameTest player has no connection tick; run vanilla doTick from its world tick. */
    static FakePlayer tickingPlayer(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "asb-live-stats")) {
            @Override
            public void tick() {
                doTick();
            }
        };
        var pos = helper.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 4.5));
        player.moveTo(pos.x, pos.y, pos.z, 0, 0);
        player.setNoGravity(true);
        helper.getLevel().addNewPlayer(player);
        return player;
    }

    private static void castEvent(FakePlayer player) {
        var spell = ASSpells.STONEBREAKER_SHARD.get();
        NeoForge.EVENT_BUS.post(new SpellOnCastEvent(player, spell.getSpellId(), 1, 10, spell.getSchoolType(), CastSource.SPELLBOOK));
    }

    private static void assertFall(GameTestHelper helper, FakePlayer player, float expected, String message) {
        var fall = new LivingFallEvent(player, 10, 1);
        NeoForge.EVENT_BUS.post(fall);
        helper.assertTrue(Math.abs(fall.getDamageMultiplier() - expected) < 1e-6, message);
    }

    private static void assertAttribute(GameTestHelper helper, FakePlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double expected, String message) {
        double actual = player.getAttributeValue(attribute);
        helper.assertTrue(Math.abs(actual - expected) < 1e-6, message + ": expected=" + expected + ", actual=" + actual);
    }

    private record EquippedEffects(ItemStack pendant, Runnable unequip) {}

    private static EquippedEffects equipEffects(GameTestHelper helper, FakePlayer player, boolean aetherAccessories,
                                         String pendantSlot, String mantleSlot, ItemStack pendant, ItemStack mantle) {
        if (aetherAccessories) {
            var inventory = AccessoriesCapability.get(player);
            var pendantRef = inventory.attemptToEquipAccessory(pendant);
            var mantleRef = inventory.attemptToEquipAccessory(mantle);
            helper.assertTrue(pendantRef != null && mantleRef != null, "Aether must accept both accessories");
            return new EquippedEffects(pendantRef.getStack(), () -> {
                inventory.getContainers().get(pendantRef.slotName()).getAccessories().setItem(pendantRef.slot(), ItemStack.EMPTY);
                inventory.getContainers().get(mantleRef.slotName()).getAccessories().setItem(mantleRef.slot(), ItemStack.EMPTY);
            });
        }
        var inventory = CuriosApi.getCuriosInventory(player).orElseThrow();
        int mantleIndex = pendantSlot.equals(mantleSlot) ? 1 : 0;
        inventory.setEquippedCurio(pendantSlot, 0, pendant);
        inventory.setEquippedCurio(mantleSlot, mantleIndex, mantle);
        return new EquippedEffects(pendant, () -> {
            inventory.setEquippedCurio(pendantSlot, 0, ItemStack.EMPTY);
            inventory.setEquippedCurio(mantleSlot, mantleIndex, ItemStack.EMPTY);
        });
    }
}
