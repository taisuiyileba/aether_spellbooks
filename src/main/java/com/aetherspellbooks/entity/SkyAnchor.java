package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.util.ASFx;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A luminous Gravitite beacon placed by Sky Anchor.
 * Recasting Sky Anchor teleports the caster back here, clearing fall velocity and granting brief Slow Falling.
 */
public class SkyAnchor extends Entity {
    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(SkyAnchor.class, EntityDataSerializers.INT);
    private static final Map<UUID, SkyAnchor> BY_OWNER = new ConcurrentHashMap<>();

    @Nullable
    private UUID ownerId;
    private float maxRange = 64f;

    public SkyAnchor(EntityType<? extends SkyAnchor> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public SkyAnchor(Level level, LivingEntity owner, int lifetimeTicks, float maxRange) {
        this(ASEntities.SKY_ANCHOR.get(), level);
        this.ownerId = owner.getUUID();
        this.maxRange = maxRange;
        setPos(owner.getX(), owner.getY(), owner.getZ());
        setYRot(owner.getYRot());
        entityData.set(LIFETIME, lifetimeTicks);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LIFETIME, 400);
    }

    public int getLifetime() {
        return entityData.get(LIFETIME);
    }

    public float getMaxRange() {
        return maxRange;
    }

    @Nullable
    public static SkyAnchor findFor(LivingEntity owner) {
        SkyAnchor anchor = BY_OWNER.get(owner.getUUID());
        return anchor != null && !anchor.isRemoved() ? anchor : null;
    }

    public static void clearAll() {
        BY_OWNER.clear();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide && ownerId != null) {
            SkyAnchor previous = BY_OWNER.put(ownerId, this);
            if (previous != null && previous != this && !previous.isRemoved()) {
                previous.discard();
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && ownerId != null) {
            BY_OWNER.remove(ownerId, this);
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 3 == 0) {
                double a = random.nextDouble() * Math.PI * 2;
                double r = 0.25 + random.nextDouble() * 0.55;
                level().addParticle(ASParticles.GRAVITY_MOTE.get(),
                        getX() + Math.cos(a) * r, getY() + 0.15, getZ() + Math.sin(a) * r,
                        0, 0.06, 0);
            }
            if (tickCount % 7 == 0) {
                level().addParticle(ASParticles.SKY_SPARKLE.get(),
                        getX() + (random.nextDouble() - 0.5) * 0.6,
                        getY() + 0.8 + random.nextDouble() * 0.7,
                        getZ() + (random.nextDouble() - 0.5) * 0.6,
                        0, 0.02, 0);
            }
            return;
        }

        if (tickCount >= getLifetime()) {
            ASFx.burst(level(), ASParticles.GRAVITY_MOTE.get(), position().add(0, 0.8, 0), 12, 0.4, 0.06);
            discard();
        }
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
        return super.getBoundingBoxForCulling().inflate(1.8, 3.0, 1.8);
    }
}
