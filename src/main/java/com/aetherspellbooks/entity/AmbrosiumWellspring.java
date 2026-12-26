package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import com.aetherteam.aether.effect.AetherEffects;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A golden Ambrosium sanctuary circle that bursts on cast to cleanse Inebriation and all harmful effects,
 * then periodically removes lingering ailments, grants Aether's Remedy immunity, heals allies, and restores modest hunger.
 */
public class AmbrosiumWellspring extends Entity {
    public static final int PULSE_INTERVAL = 20;
    public static final int HUNGER_PULSE_STRIDE = 3;

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(AmbrosiumWellspring.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(AmbrosiumWellspring.class, EntityDataSerializers.INT);

    @Nullable
    private LivingEntity owner;
    private float healPerPulse = 1.5f;
    private int remedyTicks = 160;

    public AmbrosiumWellspring(EntityType<? extends AmbrosiumWellspring> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public AmbrosiumWellspring(Level level, LivingEntity owner, float radius, int lifetimeTicks, float healPerPulse, int remedyTicks) {
        this(ASEntities.AMBROSIUM_WELLSPRING.get(), level);
        this.owner = owner;
        this.healPerPulse = healPerPulse;
        this.remedyTicks = remedyTicks;
        setPos(owner.getX(), owner.getY(), owner.getZ());
        entityData.set(RADIUS, radius);
        entityData.set(LIFETIME, lifetimeTicks);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RADIUS, 3.5f);
        builder.define(LIFETIME, 150);
    }

    public float getRadius() {
        return entityData.get(RADIUS);
    }

    public int getLifetime() {
        return entityData.get(LIFETIME);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 2 == 0) {
                float r = getRadius();
                double angle = random.nextDouble() * Math.PI * 2;
                double dist = Math.sqrt(random.nextDouble()) * r;
                level().addParticle(ASParticles.SKY_SPARKLE.get(),
                        getX() + Math.cos(angle) * dist,
                        getY() + 0.15 + random.nextDouble() * 0.4,
                        getZ() + Math.sin(angle) * dist,
                        0, 0.05, 0);
            }
            return;
        }

        if (tickCount == 1 || (tickCount - 1) % PULSE_INTERVAL == 0) {
            pulse((ServerLevel) level());
        }

        if (tickCount >= getLifetime()) {
            ASFx.ring(level(), ASParticles.SKY_SPARKLE.get(), position().add(0, 0.2, 0), getRadius() * 0.85, 18, 0.08);
            discard();
        }
    }

    private void pulse(ServerLevel server) {
        int pulseIndex = (tickCount - 1) / PULSE_INTERVAL;
        boolean initial = pulseIndex == 0;
        boolean feed = pulseIndex % HUNGER_PULSE_STRIDE == 0;
        float r = getRadius();
        double rSqr = r * r;
        AABB box = new AABB(getX() - r, getY() - 1.5, getZ() - r, getX() + r, getY() + 3.0, getZ() + r);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, box, this::isBeneficiary)) {
            double dx = target.getX() - getX();
            double dz = target.getZ() - getZ();
            if (dx * dx + dz * dz > rSqr) continue;

            int cleansed = cleanseHarmful(target, initial);
            if (target.isOnFire()) {
                target.clearFire();
                cleansed++;
            }
            target.addEffect(new MobEffectInstance(AetherEffects.REMEDY, remedyTicks, 0, false, false, true));

            float heal = healPerPulse + (cleansed > 0 ? 1.0f : 0f);
            if (target.getHealth() < target.getMaxHealth()) {
                target.heal(heal);
            }
            if (feed && target instanceof Player player && player.getFoodData().needsFood()) {
                player.getFoodData().eat(1, 0.4f);
            }
            ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), target.position().add(0, 0.9, 0), cleansed > 0 ? 10 : 4, 0.35, 0.04);
        }
        ASFx.ring(server, ASParticles.SKY_SPARKLE.get(), position().add(0, 0.15, 0), r * 0.9, 16, 0.06);
        if (initial) {
            ASFx.blastwave(server, ASFx.VALKYRIE_GOLD, position(), r);
            server.playSound(null, getX(), getY(), getZ(), AetherSoundEvents.ITEM_AMBROSIUM_SHARD.get(), SoundSource.PLAYERS, 0.95f, 1.15f);
        }
    }

    private boolean isBeneficiary(LivingEntity target) {
        if (!target.isAlive() || target.isSpectator()) return false;
        if (owner == null) return target instanceof Player;
        return target == owner || DamageSources.isFriendlyFireBetween(owner, target);
    }

    private static int cleanseHarmful(LivingEntity target, boolean cleanseAll) {
        List<MobEffectInstance> toRemove = new ArrayList<>();
        boolean pickedOther = false;
        for (MobEffectInstance effect : target.getActiveEffects()) {
            if (effect.is(AetherEffects.INEBRIATION)) {
                toRemove.add(effect);
            } else if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                if (cleanseAll || !pickedOther) {
                    toRemove.add(effect);
                    pickedOther = true;
                }
            }
        }
        int removed = 0;
        for (MobEffectInstance effect : toRemove) {
            if (target.removeEffect(effect.getEffect())) {
                removed++;
            }
        }
        return removed;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        float r = Math.max(2.0f, getRadius());
        return new AABB(getX() - r, getY() - 0.5, getZ() - r, getX() + r, getY() + 2.0, getZ() + r);
    }
}
