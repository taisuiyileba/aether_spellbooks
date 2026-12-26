package com.aetherspellbooks.item;

import com.aetherspellbooks.block.TemporaryClouds;
import com.aetherspellbooks.registry.ASBlocks;
import com.aetherspellbooks.registry.ASItems;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import io.redspace.ironsspellbooks.setup.Messages;
import io.redspace.ironsspellbooks.util.ItemPropertiesHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.Set;

/**
 * A winged Aercloud charm worn in the Aether miscellaneous slot or Curios charm slot.
 * Grants Max Mana and Cooldown Reduction, and automatically deploys an emergency aercloud updraft
 * when the wearer falls dangerously far (or drops toward the Aether void).
 */
public class AercloudCharmItem extends MultiSlotCurioItem {
    public static final float TRIGGER_FALL_DISTANCE = 6.0f;
    public static final double TRIGGER_FALL_SPEED = -0.55;
    public static final int BASE_MANA_COST = 16;
    public static final int SYNERGY_MANA_COST = 8;
    public static final int BASE_COOLDOWN_TICKS = 300;
    public static final int SYNERGY_COOLDOWN_TICKS = 200;
    public static final int SLOW_FALL_TICKS = 120;

    public AercloudCharmItem() {
        super(ItemPropertiesHelper.equipment(1).rarity(Rarity.RARE),
                Set.of("aether_accessory", "charm"),
                new AttributeContainer(AttributeRegistry.MAX_MANA, 25, Operation.ADDITION),
                new AttributeContainer(AttributeRegistry.COOLDOWN_REDUCTION, 0.05, Operation.MULTIPLY_BASE));
    }

    public static boolean isEquipped(Player player) {
        return CuriosApi.getCuriosInventory(player)
                .map(inventory -> inventory.findCurios(ASItems.AERCLOUD_CHARM.get()).stream()
                        .anyMatch(slot -> ((MultiSlotCurioItem) slot.stack().getItem()).supportsSlot(slot.slotContext().identifier())))
                .orElse(false);
    }

    public static boolean hasCloudSpellSynergy(Player player) {
        ItemStack book = Utils.getPlayerSpellbookStack(player);
        if (book == null || book.isEmpty() || !ISpellContainer.isSpellContainer(book)) {
            return false;
        }
        ISpellContainer container = ISpellContainer.get(book);
        for (var slot : container.getActiveSpells()) {
            var spell = slot.getSpell();
            if (spell == ASSpells.AERCLOUD_STEP.get() || spell == ASSpells.SKY_ANCHOR.get()) {
                return true;
            }
        }
        return false;
    }

    public static boolean tryRescue(Player player) {
        if (player.level().isClientSide || !player.isAlive() || player.isCreative() || player.isSpectator()
                || player.onGround() || player.isInWater() || player.isFallFlying() || player.getAbilities().flying) {
            return false;
        }
        if (!isEquipped(player)) {
            return false;
        }
        if (player.getCooldowns().isOnCooldown(ASItems.AERCLOUD_CHARM.get())) {
            return false;
        }
        boolean plunging = player.fallDistance >= TRIGGER_FALL_DISTANCE && player.getDeltaMovement().y < TRIGGER_FALL_SPEED;
        boolean nearVoid = player.getY() < player.level().getMinBuildHeight() + 8 && player.getDeltaMovement().y < -0.25;
        if (!plunging && !nearVoid) {
            return false;
        }

        boolean synergy = hasCloudSpellSynergy(player);
        int manaCost = synergy ? SYNERGY_MANA_COST : BASE_MANA_COST;
        MagicData magicData = MagicData.getPlayerMagicData(player);
        if (magicData.getMana() < manaCost) {
            return false;
        }

        magicData.setMana(magicData.getMana() - manaCost);
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            Messages.sendToPlayer(new SyncManaPacket(magicData), serverPlayer);
        }
        player.getCooldowns().addCooldown(ASItems.AERCLOUD_CHARM.get(), synergy ? SYNERGY_COOLDOWN_TICKS : BASE_COOLDOWN_TICKS);

        player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement();
        double liftY = nearVoid ? 1.15 : 0.65;
        player.setDeltaMovement(motion.x, liftY, motion.z);
        player.hurtMarked = true;
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL_TICKS, 0, false, false, true));

        if (player.level() instanceof ServerLevel server) {
            BlockPos center = BlockPos.containing(player.getX(), player.getY() - 1.0, player.getZ());
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    var block = (dx == 0 && dz == 0)
                            ? ASBlocks.TEMPORARY_BLUE_AERCLOUD.get()
                            : ASBlocks.TEMPORARY_COLD_AERCLOUD.get();
                    TemporaryClouds.place(server, center.offset(dx, 0, dz), block, 80);
                }
            }
            Vec3 feet = player.position();
            ASFx.blastwave(server, ASFx.CLOUD_WHITE, feet, 2.2f);
            ASFx.ring(server, ASParticles.CLOUD_PUFF.get(), feet, 0.7, 18, 0.22);
            ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), feet.add(0, 0.4, 0), 10, 0.5, 0.04);
            server.playSound(null, feet.x, feet.y, feet.z,
                    AetherSoundEvents.BLOCK_BLUE_AERCLOUD_BOUNCE.get(), SoundSource.PLAYERS, 0.95f, 1.15f);
        }
        return true;
    }
}
