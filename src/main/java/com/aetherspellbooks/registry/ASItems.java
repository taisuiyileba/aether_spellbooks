package com.aetherspellbooks.registry;

import com.aetherspellbooks.AetherSpellbooks;
import com.aetherspellbooks.dungeon.GuardianKind;
import com.aetherspellbooks.item.AercloudCharmItem;
import com.aetherspellbooks.item.AetherMageArmorItem;
import com.aetherspellbooks.item.GuardianRelicItem;
import com.aetherspellbooks.item.MultiSlotCurioItem;
import com.aetherspellbooks.item.ZaniteFocusPendantItem;
import com.aetherspellbooks.item.weapon.ASWeaponTiers;
import com.aetherspellbooks.item.weapon.AetherSpellbladeItem;
import com.aetherspellbooks.item.weapon.AetherStaffItem;
import io.redspace.ironsspellbooks.api.registry.SpellDataRegistryHolder;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import io.redspace.ironsspellbooks.util.ItemPropertiesHelper;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;
import java.util.Set;

public class ASItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, AetherSpellbooks.MODID);

    // --- Boss spellbooks (bronze / silver / gold dungeon) ---
    public static final DeferredHolder<Item, Item> SLIDER_CODEX = ITEMS.register("slider_codex",
            () -> new SpellBook(8, bookProperties(Rarity.UNCOMMON)).withSpellbookAttributes(
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 100, Operation.ADD_VALUE),
                    new AttributeContainer(AttributeRegistry.NATURE_SPELL_POWER, 0.10, Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(Attributes.KNOCKBACK_RESISTANCE, 0.2, Operation.ADD_VALUE)));
    public static final DeferredHolder<Item, Item> VALKYRIE_GRIMOIRE = ITEMS.register("valkyrie_grimoire",
            () -> new SpellBook(10, bookProperties(Rarity.RARE)).withSpellbookAttributes(
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 150, Operation.ADD_VALUE),
                    new AttributeContainer(AttributeRegistry.HOLY_SPELL_POWER, 0.10, Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.LIGHTNING_SPELL_POWER, 0.10, Operation.ADD_MULTIPLIED_BASE)));
    public static final DeferredHolder<Item, Item> SOLAR_CODEX = ITEMS.register("solar_codex",
            () -> new SpellBook(12, bookProperties(Rarity.EPIC)).withSpellbookAttributes(
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 200, Operation.ADD_VALUE),
                    new AttributeContainer(AttributeRegistry.FIRE_SPELL_POWER, 0.15, Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.ICE_SPELL_POWER, 0.10, Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION, 0.05, Operation.ADD_MULTIPLIED_BASE)));

    // --- Mage accessories (work in both Aether and default Curios slots) ---
    public static final DeferredHolder<Item, Item> AMBROSIUM_RING = ITEMS.register("ambrosium_ring",
            () -> new MultiSlotCurioItem(ItemPropertiesHelper.equipment(1).rarity(Rarity.UNCOMMON), Set.of("aether_ring", "ring"),
                    new AttributeContainer(AttributeRegistry.MANA_REGEN, 0.15, Operation.ADD_MULTIPLIED_BASE)));
    public static final DeferredHolder<Item, Item> ZANITE_FOCUS_PENDANT = ITEMS.register("zanite_focus_pendant",
            () -> new ZaniteFocusPendantItem(new Item.Properties().durability(300).rarity(Rarity.UNCOMMON)));

    public static final DeferredHolder<Item, Item> GRAVITITE_CASTING_GLOVES = ITEMS.register("gravitite_casting_gloves",
            () -> new MultiSlotCurioItem(ItemPropertiesHelper.equipment(1).rarity(Rarity.RARE), Set.of("aether_gloves", "hands"),
                    new AttributeContainer(AttributeRegistry.CAST_TIME_REDUCTION, 0.10, Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.ENDER_SPELL_POWER, 0.08, Operation.ADD_MULTIPLIED_BASE)));
    public static final DeferredHolder<Item, Item> VALKYRIE_MANTLE = ITEMS.register("valkyrie_mantle",
            () -> new MultiSlotCurioItem(ItemPropertiesHelper.equipment(1).rarity(Rarity.RARE), Set.of("aether_cape", "back"),
                    new AttributeContainer(AttributeRegistry.HOLY_SPELL_POWER, 0.10, Operation.ADD_MULTIPLIED_BASE),
                    new AttributeContainer(AttributeRegistry.MAX_MANA, 50, Operation.ADD_VALUE)));
    public static final DeferredHolder<Item, Item> AERCLOUD_CHARM = ITEMS.register("aercloud_charm",
            AercloudCharmItem::new);

    // --- Mage armour: the Aether's Valkyrie and Phoenix sets reforged on a smithing table ---
    public static final DeferredHolder<Item, Item> VALKYRIE_MAGE_HELMET = mageArmor("valkyrie_mage_helmet", ASArmorMaterials.VALKYRIE_MAGE, ArmorItem.Type.HELMET);
    public static final DeferredHolder<Item, Item> VALKYRIE_MAGE_CHESTPLATE = mageArmor("valkyrie_mage_chestplate", ASArmorMaterials.VALKYRIE_MAGE, ArmorItem.Type.CHESTPLATE);
    public static final DeferredHolder<Item, Item> VALKYRIE_MAGE_LEGGINGS = mageArmor("valkyrie_mage_leggings", ASArmorMaterials.VALKYRIE_MAGE, ArmorItem.Type.LEGGINGS);
    public static final DeferredHolder<Item, Item> VALKYRIE_MAGE_BOOTS = mageArmor("valkyrie_mage_boots", ASArmorMaterials.VALKYRIE_MAGE, ArmorItem.Type.BOOTS);
    public static final DeferredHolder<Item, Item> PHOENIX_MAGE_HELMET = mageArmor("phoenix_mage_helmet", ASArmorMaterials.PHOENIX_MAGE, ArmorItem.Type.HELMET);
    public static final DeferredHolder<Item, Item> PHOENIX_MAGE_CHESTPLATE = mageArmor("phoenix_mage_chestplate", ASArmorMaterials.PHOENIX_MAGE, ArmorItem.Type.CHESTPLATE);
    public static final DeferredHolder<Item, Item> PHOENIX_MAGE_LEGGINGS = mageArmor("phoenix_mage_leggings", ASArmorMaterials.PHOENIX_MAGE, ArmorItem.Type.LEGGINGS);
    public static final DeferredHolder<Item, Item> PHOENIX_MAGE_BOOTS = mageArmor("phoenix_mage_boots", ASArmorMaterials.PHOENIX_MAGE, ArmorItem.Type.BOOTS);

    // --- Spellblades: the Aether's dungeon swords reforged on a smithing table, each with an imbued spell ---
    public static final DeferredHolder<Item, Item> SUNFIRE_SPELLBLADE = ITEMS.register("sunfire_spellblade", () -> new AetherSpellbladeItem(
            ASWeaponTiers.SUNFIRE, AetherSpellbladeItem.Ability.FLAMING, weaponProperties(Rarity.EPIC).fireResistant(),
            new SpellDataRegistryHolder(ASSpells.SOLAR_FLARE, 2)));
    public static final DeferredHolder<Item, Item> STORMCALLER_SPELLBLADE = ITEMS.register("stormcaller_spellblade", () -> new AetherSpellbladeItem(
            ASWeaponTiers.STORMCALLER, AetherSpellbladeItem.Ability.LIGHTNING, weaponProperties(Rarity.EPIC),
            new SpellDataRegistryHolder(ASSpells.THUNDER_CRYSTAL, 4)));
    public static final DeferredHolder<Item, Item> HALLOWED_SPELLBLADE = ITEMS.register("hallowed_spellblade", () -> new AetherSpellbladeItem(
            ASWeaponTiers.HALLOWED, AetherSpellbladeItem.Ability.HOLY, weaponProperties(Rarity.EPIC),
            new SpellDataRegistryHolder(ASSpells.VALKYRIE_LUNGE, 4)));
    public static final DeferredHolder<Item, Item> SANGUINE_SPELLBLADE = ITEMS.register("sanguine_spellblade", () -> new AetherSpellbladeItem(
            ASWeaponTiers.SANGUINE, AetherSpellbladeItem.Ability.VAMPIRE, weaponProperties(Rarity.EPIC),
            new SpellDataRegistryHolder(SpellRegistry.BLOOD_SLASH_SPELL, 4)));

    // --- Staffs: right-click casts the selected spell, school power while held ---
    public static final DeferredHolder<Item, Item> ZANITE_STAFF = ITEMS.register("zanite_staff",
            () -> new AetherStaffItem(ASWeaponTiers.ZANITE_STAFF, AetherStaffItem.Trait.NONE, weaponProperties(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> AERCLOUD_STAFF = ITEMS.register("aercloud_staff",
            () -> new AetherStaffItem(ASWeaponTiers.AERCLOUD_STAFF, AetherStaffItem.Trait.CLOUD_MINIONS, weaponProperties(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> GRAVITITE_STAFF = ITEMS.register("gravitite_staff",
            () -> new AetherStaffItem(ASWeaponTiers.GRAVITITE_STAFF, AetherStaffItem.Trait.LAUNCH, weaponProperties(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> VALKYRIE_SCEPTER = ITEMS.register("valkyrie_scepter",
            () -> new AetherStaffItem(ASWeaponTiers.VALKYRIE_SCEPTER, AetherStaffItem.Trait.SPARKLES, weaponProperties(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> SOLAR_SCEPTER = ITEMS.register("solar_scepter",
            () -> new AetherStaffItem(ASWeaponTiers.SOLAR_SCEPTER, AetherStaffItem.Trait.EMBERS, weaponProperties(Rarity.EPIC).fireResistant()));

    /** Smithing template: Aether armour, dungeon swords or the Cloud Staff + a rune -> the spellcaster version (enchantments are kept). */
    public static final DeferredHolder<Item, Item> ARCANE_UPGRADE_TEMPLATE = ITEMS.register("aether_arcane_upgrade_smithing_template", () -> new SmithingTemplateItem(
            Component.translatable("item.aether_spellbooks.smithing_template.arcane_upgrade.applies_to").withStyle(ChatFormatting.BLUE),
            Component.translatable("item.aether_spellbooks.smithing_template.arcane_upgrade.ingredients").withStyle(ChatFormatting.BLUE),
            Component.translatable("upgrade.aether_spellbooks.arcane_upgrade").withStyle(ChatFormatting.GRAY),
            Component.translatable("item.aether_spellbooks.smithing_template.arcane_upgrade.base_slot_description"),
            Component.translatable("item.aether_spellbooks.smithing_template.arcane_upgrade.additions_slot_description"),
            List.of(ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"), ResourceLocation.withDefaultNamespace("item/empty_slot_sword"),
                    ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"), ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
                    ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots")),
            List.of(AetherSpellbooks.id("item/empty_slot_rune"))));

    // --- Dungeon rematches: the relics that call a defeated boss back, and the shards they are made from ---
    public static final DeferredHolder<Item, Item> GUARDIAN_SHARD = ITEMS.register("guardian_shard",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> SENTRY_CORE = ITEMS.register("sentry_core",
            () -> new GuardianRelicItem(GuardianKind.SLIDER, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> VALKYRIE_OATH = ITEMS.register("valkyrie_oath",
            () -> new GuardianRelicItem(GuardianKind.VALKYRIE_QUEEN, new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> SOLAR_EMBER = ITEMS.register("solar_ember",
            () -> new GuardianRelicItem(GuardianKind.SUN_SPIRIT, new Item.Properties().stacksTo(16).rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredHolder<Item, Item> CARVED_VAULT = vault("carved_vault", ASBlocks.CARVED_VAULT, Rarity.UNCOMMON);
    public static final DeferredHolder<Item, Item> ANGELIC_VAULT = vault("angelic_vault", ASBlocks.ANGELIC_VAULT, Rarity.RARE);
    public static final DeferredHolder<Item, Item> HELLFIRE_VAULT = vault("hellfire_vault", ASBlocks.HELLFIRE_VAULT, Rarity.EPIC);

    // --- Spawn eggs ---
    public static final DeferredHolder<Item, Item> VALKYRIE_SORCERESS_SPAWN_EGG = ITEMS.register("valkyrie_sorceress_spawn_egg",
            () -> new DeferredSpawnEggItem(ASEntities.VALKYRIE_SORCERESS, 0xECEFF6, 0xE3B64A, new Item.Properties()));
    public static final DeferredHolder<Item, Item> SOLAR_ACOLYTE_SPAWN_EGG = ITEMS.register("solar_acolyte_spawn_egg",
            () -> new DeferredSpawnEggItem(ASEntities.SOLAR_ACOLYTE, 0x7A2418, 0xFFB43C, new Item.Properties()));

    public static final List<DeferredHolder<Item, Item>> SPELLBOOKS = List.of(SLIDER_CODEX, VALKYRIE_GRIMOIRE, SOLAR_CODEX);

    private static DeferredHolder<Item, Item> mageArmor(String name, ASArmorMaterials set, ArmorItem.Type type) {
        return ITEMS.register(name, () -> {
            Item.Properties properties = ItemPropertiesHelper.equipment(1).rarity(set.rarity());
            return new AetherMageArmorItem(set, type, set == ASArmorMaterials.PHOENIX_MAGE ? properties.fireResistant() : properties);
        });
    }

    private static DeferredHolder<Item, Item> vault(String name, DeferredHolder<Block, Block> block, Rarity rarity) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties().rarity(rarity)));
    }

    private static Item.Properties weaponProperties(Rarity rarity) {
        return ItemPropertiesHelper.equipment(1).rarity(rarity);
    }

    private static Item.Properties bookProperties(Rarity rarity) {
        return ItemPropertiesHelper.equipment().stacksTo(1).fireResistant().rarity(rarity);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
