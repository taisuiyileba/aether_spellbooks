package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A curved curtain of compressed Aether wind that reflects hostile projectiles (Zephyr snowballs,
 * Cockatrice needles, arrows, fireballs, magic bolts) back at their shooters, boosts allied shots
 * fired through it, and pushes back encroaching melee enemies up to a finite interception budget.
 */
public class GaleBarrier extends Entity {
    private static final double REFLECT_BOOST = 1.35;
    private static final double MIN_REFLECT_SPEED = 0.95;
    private static final double MAX_REFLECT_SPEED = 2.4;
    private static final double ALLY_BOOST = 1.25;
    private static final int PUSH_COOLDOWN_TICKS = 16;
    private static final double PUSH_STRENGTH = 0.55;

    private static final EntityDataAccessor<Float> WALL_WIDTH = SynchedEntityData.defineId(GaleBarrier.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WALL_HEIGHT = SynchedEntityData.defineId(GaleBarrier.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> WALL_YAW = SynchedEntityData.defineId(GaleBarrier.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIFETIME = SynchedEntityData.defineId(GaleBarrier.class, EntityDataSerializers.INT);

    private static final Map<UUID, GaleBarrier> ACTIVE = new ConcurrentHashMap<>();

    @Nullable
    private LivingEntity owner;
    private Vec3 normal = new Vec3(0, 0, 1);
    private Vec3 right = new Vec3(1, 0, 0);
    private int remainingCharges = 7;
    private final Map<UUID, Integer> handledProjectiles = new HashMap<>();
    private final Map<UUID, Integer> pushedMobs = new HashMap<>();

    public GaleBarrier(EntityType<? extends GaleBarrier> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public GaleBarrier(Level level, LivingEntity owner, Vec3 center, Vec3 forward, float width, float height, int lifetimeTicks, int maxCharges) {
        this(ASEntities.GALE_BARRIER.get(), level);
        this.owner = owner;
        this.remainingCharges = Math.max(1, maxCharges);
        Vec3 flat = new Vec3(forward.x, 0, forward.z);
        this.normal = flat.lengthSqr() > 1.0e-6 ? flat.normalize() : new Vec3(0, 0, 1);
        this.right = new Vec3(-this.normal.z, 0, this.normal.x);
        float yaw = (float) Math.toDegrees(Math.atan2(-this.normal.x, this.normal.z));
        setPos(center.x, center.y, center.z);
        setYRot(yaw);
        this.yRotO = yaw;
        entityData.set(WALL_WIDTH, width);
        entityData.set(WALL_HEIGHT, height);
        entityData.set(WALL_YAW, yaw);
        entityData.set(LIFETIME, lifetimeTicks);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(WALL_WIDTH, 4.0f);
        entityData.define(WALL_HEIGHT, 3.0f);
        entityData.define(WALL_YAW, 0f);
        entityData.define(LIFETIME, 120);
    }

    public float getWallWidth() {
        return entityData.get(WALL_WIDTH);
    }

    public float getWallHeight() {
        return entityData.get(WALL_HEIGHT);
    }

    public float getWallYaw() {
        return entityData.get(WALL_YAW);
    }

    public int getLifetime() {
        return entityData.get(LIFETIME);
    }

    @Nullable
    public LivingEntity getOwner() {
        return owner;
    }

    public int getRemainingCharges() {
        return remainingCharges;
    }

    public static void clearActive() {
        ACTIVE.clear();
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide && owner != null) {
            GaleBarrier previous = ACTIVE.put(owner.getUUID(), this);
            if (previous != null && previous != this && !previous.isRemoved()) {
                previous.discard();
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && owner != null) {
            ACTIVE.remove(owner.getUUID(), this);
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 2 == 0) {
                float rad = getWallYaw() * Mth.DEG_TO_RAD;
                Vec3 n = new Vec3(-Mth.sin(rad), 0, Mth.cos(rad));
                Vec3 r = new Vec3(-n.z, 0, n.x);
                double u = (random.nextDouble() - 0.5) * getWallWidth();
                double h = random.nextDouble() * getWallHeight();
                double curve = -0.35 * (2.0 * u / Math.max(1.0, getWallWidth())) * (2.0 * u / Math.max(1.0, getWallWidth()));
                Vec3 p = position().add(r.scale(u)).add(n.scale(curve)).add(0, h, 0);
                level().addParticle(ASParticles.CLOUD_PUFF.get(), p.x, p.y, p.z, r.x * 0.04, 0.02, r.z * 0.04);
            }
            return;
        }

        if (tickCount >= getLifetime()) {
            ASFx.burst(level(), ASParticles.CLOUD_PUFF.get(), position().add(0, getWallHeight() * 0.5, 0), 14, getWallWidth() * 0.25, 0.04);
            discard();
            return;
        }

        ServerLevel server = (ServerLevel) level();
        float halfW = getWallWidth() * 0.5f;
        float height = getWallHeight();
        AABB broad = new AABB(getX() - halfW - 1.5, getY() - 0.5, getZ() - halfW - 1.5,
                getX() + halfW + 1.5, getY() + height + 0.8, getZ() + halfW + 1.5);

        for (Projectile proj : server.getEntitiesOfClass(Projectile.class, broad, p -> p.isAlive() && !p.isRemoved() && !(p instanceof SliderChargeShell))) {
            if (proj instanceof AbstractArrow arrow && arrow.onGround()) continue;
            if (handledProjectiles.getOrDefault(proj.getUUID(), -100) > tickCount - 8) continue;
            Vec3 vel = proj.getDeltaMovement();
            if (vel.lengthSqr() < 1.0e-5) continue;

            if (!intersectsWall(proj.position(), proj.position().add(vel), halfW + 0.4f, height + 0.4f)) {
                continue;
            }

            Entity shooter = proj.getOwner();
            boolean friendly = owner != null && (shooter == owner || (shooter != null && DamageSources.isFriendlyFireBetween(owner, shooter)));
            if (friendly) {
                handledProjectiles.put(proj.getUUID(), tickCount + 40);
                double boosted = Math.max(vel.length(), Math.min(MAX_REFLECT_SPEED, vel.length() * ALLY_BOOST));
                proj.setDeltaMovement(vel.normalize().scale(boosted));
                proj.hasImpulse = true;
                ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), proj.position(), 5, 0.15, 0.06);
                server.playSound(null, proj.getX(), proj.getY(), proj.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.45f, 1.7f);
            } else {
                reflectProjectile(server, proj, shooter, vel);
                if (consumeCharge(server)) {
                    return;
                }
            }
        }

        for (LivingEntity mob : server.getEntitiesOfClass(LivingEntity.class, broad, m -> m.isAlive() && !m.isSpectator()
                && m != owner && (owner == null || !DamageSources.isFriendlyFireBetween(owner, m)))) {
            if (pushedMobs.getOrDefault(mob.getUUID(), -100) > tickCount - PUSH_COOLDOWN_TICKS) continue;
            Vec3 center = mob.getBoundingBox().getCenter();
            if (intersectsWall(center, center, halfW + 0.35f, height + 0.25f)) {
                pushedMobs.put(mob.getUUID(), tickCount);
                double side = center.subtract(position()).dot(normal) >= 0 ? 1.0 : -1.0;
                Vec3 push = normal.scale(side * PUSH_STRENGTH);
                mob.setDeltaMovement(mob.getDeltaMovement().add(push.x, 0.16, push.z));
                mob.hurtMarked = true;
                ASFx.burst(server, ASParticles.CLOUD_PUFF.get(), center, 6, 0.25, 0.06);
                server.playSound(null, center.x, center.y, center.z, AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get(), SoundSource.PLAYERS, 0.45f, 1.45f);
                if (consumeCharge(server)) {
                    return;
                }
            }
        }
    }

    private boolean consumeCharge(ServerLevel server) {
        if (--remainingCharges <= 0) {
            Vec3 mid = position().add(0, getWallHeight() * 0.5, 0);
            ASFx.burst(server, ASParticles.CLOUD_PUFF.get(), mid, 18, getWallWidth() * 0.28, 0.06);
            server.playSound(null, mid.x, mid.y, mid.z, AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get(), SoundSource.PLAYERS, 0.65f, 0.85f);
            discard();
            return true;
        }
        return false;
    }

    private void reflectProjectile(ServerLevel server, Projectile proj, @Nullable Entity shooter, Vec3 vel) {
        handledProjectiles.put(proj.getUUID(), tickCount);
        Vec3 reflectDir;
        if (shooter != null && shooter.isAlive() && shooter.level() == server && shooter != owner) {
            Vec3 toShooter = shooter.getBoundingBox().getCenter().subtract(proj.position());
            reflectDir = toShooter.lengthSqr() > 1.0e-4 ? toShooter.normalize() : mirror(vel);
        } else {
            reflectDir = mirror(vel);
        }

        double speed = Mth.clamp(vel.length() * REFLECT_BOOST, MIN_REFLECT_SPEED, MAX_REFLECT_SPEED);
        Vec3 newVel = reflectDir.scale(speed);
        proj.setDeltaMovement(newVel);
        proj.hasImpulse = true;
        // On 1.20.1, Fireball/ZephyrSnowball add xPower/yPower/zPower each tick; flip them along reflectDir.
        if (proj instanceof AbstractHurtingProjectile hurting) {
            double power = Math.max(0.1, Math.sqrt(hurting.xPower * hurting.xPower + hurting.yPower * hurting.yPower + hurting.zPower * hurting.zPower));
            hurting.xPower = reflectDir.x * power;
            hurting.yPower = reflectDir.y * power;
            hurting.zPower = reflectDir.z * power;
        }
        if (owner != null) {
            proj.setOwner(owner);
            if (proj instanceof HolyHalo halo) {
                halo.redirect(owner, reflectDir);
            }
        }
        if (proj instanceof AbstractMagicProjectile magic) {
            magic.stopEntityHoming();
        }
        float newYaw = (float) (Mth.atan2(newVel.x, newVel.z) * Mth.RAD_TO_DEG);
        float newPitch = (float) (Mth.atan2(newVel.y, newVel.horizontalDistance()) * Mth.RAD_TO_DEG);
        proj.setYRot(newYaw);
        proj.setXRot(newPitch);
        proj.yRotO = newYaw;
        proj.xRotO = newPitch;
        proj.setPos(proj.position().add(reflectDir.scale(0.35)));

        Vec3 pos = proj.position();
        ASFx.blastwave(server, ASFx.CLOUD_WHITE, pos, 1.25f);
        ASFx.ring(server, ASParticles.CLOUD_PUFF.get(), pos, 0.35, 10, 0.16);
        ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), pos, 8, 0.2, 0.08);
        server.playSound(null, pos.x, pos.y, pos.z, AetherSoundEvents.ENTITY_ZEPHYR_SHOOT.get(), SoundSource.PLAYERS, 0.85f, 1.35f);
        server.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.65f);
    }

    private Vec3 mirror(Vec3 vel) {
        double dot = vel.dot(normal);
        Vec3 mirrored = vel.subtract(normal.scale(2.0 * dot));
        return mirrored.lengthSqr() > 1.0e-5 ? mirrored.normalize() : normal;
    }

    private boolean intersectsWall(Vec3 start, Vec3 end, float halfW, float height) {
        Vec3 relStart = start.subtract(position());
        Vec3 relEnd = end.subtract(position());
        double z0 = relStart.dot(normal);
        double z1 = relEnd.dot(normal);

        double t;
        if (Math.abs(z0) <= 0.65) {
            t = 0.0;
        } else if (Math.abs(z1) <= 0.65) {
            t = 1.0;
        } else if ((z0 > 0 && z1 < 0) || (z0 < 0 && z1 > 0)) {
            t = z0 / (z0 - z1);
        } else {
            return false;
        }

        Vec3 hit = relStart.lerp(relEnd, t);
        double localX = hit.dot(right);
        double localY = hit.y;
        return Math.abs(localX) <= halfW && localY >= -0.35 && localY <= height;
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
        float w = Math.max(2.0f, getWallWidth());
        float h = Math.max(2.0f, getWallHeight());
        return new AABB(getX() - w, getY() - 0.5, getZ() - w, getX() + w, getY() + h + 0.5, getZ() + w);
    }
}
