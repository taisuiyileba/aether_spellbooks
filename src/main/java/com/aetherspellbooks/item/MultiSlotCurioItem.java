package com.aetherspellbooks.item;

import com.aetherspellbooks.compat.AccessoriesCompat;
import com.aetherspellbooks.config.ASConfig;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;

import java.util.List;
import java.util.Set;

/**
 * An accessory that grants its attributes in its Aether slot, matching standard Curios slot and generic curio slot.
 * The Aether uses Accessories ({@code aether:ring_slot} and friends), mapped to {@code aether_ring} etc.
 * by AccessoriesCompat; Curios uses {@code ring}, {@code necklace}, {@code hands}, and {@code back}.
 */
public class MultiSlotCurioItem extends CurioBaseItem {
    private final Set<String> slots;
    private final AttributeContainer[] attributes;

    public MultiSlotCurioItem(Properties properties, Set<String> slots, AttributeContainer... attributes) {
        super(properties);
        this.slots = slots;
        this.attributes = attributes;
    }

    protected boolean appliesTo(SlotContext slotContext) {
        return supportsSlot(slotContext.identifier());
    }

    /** Attributes and active effects use the same policy, including Curios' generic slot. */
    public boolean supportsSlot(String identifier) {
        return "curio".equals(identifier) || slots.contains(AccessoriesCompat.curioSlotName(identifier));
    }

    @Override
    public boolean canEquipFromUse(SlotContext slotContext, ItemStack stack) {
        // The layer checks use before selecting a slot. Accessories validates the destination afterwards.
        return slotContext == null ? ASConfig.hasCuriosCompatLayer() : appliesTo(slotContext);
    }

    @Override
    public Multimap<net.minecraft.core.Holder<Attribute>, AttributeModifier> getAttributeModifiers(SlotContext slotContext, ResourceLocation id, ItemStack stack) {
        if (!appliesTo(slotContext)) {
            return ImmutableMultimap.of();
        }
        ImmutableMultimap.Builder<net.minecraft.core.Holder<Attribute>, AttributeModifier> builder = ImmutableMultimap.builder();
        for (AttributeContainer container : attributes) {
            builder.put(container.attribute(), new AttributeModifier(id, container.value(), container.operation()));
        }
        return builder.build();
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
