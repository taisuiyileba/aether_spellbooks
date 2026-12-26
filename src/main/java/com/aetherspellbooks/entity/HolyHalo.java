package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.util.ASFx;
import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A blazing golden discus of holy light that slices forward, eases into a brief radiant apex flare,
 * and accelerates back to its caster, piercing every foe once outbound and once returning.
 */
public class HolyHalo extends CombatProjectile implements NoKnockbackProjectile {
    public static final int RANGE = 18;
    public static final int TURN_TICKS = 5;
    public static final float REPEAT_RETURN_RATIO = 0.65f;
    private static final float LAUNCH_SPEED = 1.55f;
    private static final float APEX_SPEED = 0.38f;
    private static final double DECEL_DISTANCE = 4.5;
    private static final float RETURN_MIN_SPEED = 0.65f;
    private static final float RETURN_MAX_SPEED = 1.75f;
    private static final double TURN_CLEARANCE = 0.72;
    private static final int MAX_LIFETIME = 120;
    private static final int TRAIL_LIMIT = 10;

    private static final byte OUTBOUND = 0, TURNING = 1, RETURNING = 2;
    private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(HolyHalo.class, EntityDataSerializers.BYTE);

    private static final EntityDataAccessor<Integer> REFLECTOR = SynchedEntityData.defineId(HolyHalo.class, EntityDataSerializers.INT);

    private final Set<UUID> struck = new HashSet<>();
    private final Set<UUID> struckOutbound = new HashSet<>();
    private Vec3 outboundDir = Vec3.ZERO;
    private double outboundTravelled;
    private int turnTime;
    private int returnTicks;

    // Client-side animation & ribbon trail state
    public final Deque<Vec3> trailHistory = new ArrayDeque<>(TRAIL_LIMIT + 1);
    private Vec3 renderDir = new Vec3(0, 0, 1);
    private Vec3 renderDirO = new Vec3(0, 0, 1);
    private float spinAngle;
    private float spinAngleO;

    public HolyHalo(EntityType<? extends HolyHalo> type, Level level) {
        super(type, level);
        setInfinitePiercing();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, OUTBOUND);
        builder.define(REFLECTOR, -1);
    }

    // Reflection starts a new flight, but keeps the original lifetime limit.
    void redirect(LivingEntity reflector, Vec3 direction) {
        outboundDir = direction.normalize();
        outboundTravelled = 0;
        returnTicks = turnTime = 0;
        struck.clear();
        struckOutbound.clear();
        entityData.set(PHASE, OUTBOUND);
        entityData.set(REFLECTOR, reflector.getId());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (level().isClientSide && REFLECTOR.equals(key)) {
            Entity reflector = level().getEntity(entityData.get(REFLECTOR));
            if (reflector != null) setOwner(reflector);
            returnTicks = turnTime = 0;
        }
    }

    public boolean isTurning() {
        return entityData.get(PHASE) == TURNING;
    }

    public boolean isReturning() {
        return entityData.get(PHASE) == RETURNING;
    }

    public float turnProgress(float partial) {
        if (isReturning()) return 1f;
        return isTurning() ? Mth.clamp((turnTime + partial) / (float) TURN_TICKS, 0f, 1f) : 0f;
    }

    public Vec3 getRenderDirection(float partial) {
        Vec3 lerped = renderDirO.lerp(renderDir, partial);
        return lerped.lengthSqr() > 1.0e-6 ? lerped.normalize() : renderDir;
    }

    public float getSpinAngle(float partial) {
        return Mth.lerp(partial, spinAngleO, spinAngle);
    }

    @Override
    public float getSpeed() {
        return LAUNCH_SPEED;
    }

    @Override
    public float getHitDetectionInflation() {
        return 0.55f;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Keep the glowing light ribbon visible even when the disc has moved past the frustum edge.
        return super.getBoundingBoxForCulling().inflate(4.5);
    }

    @Override
    public void shoot(Vec3 direction) {
        outboundDir = direction.lengthSqr() > 1.0e-6 ? direction.normalize() : new Vec3(0, 0, 1);
        super.shoot(outboundDir);
    }

    @Override
    public void tick() {
        if (isTurning()) {
            turnTime++;
        } else if (isReturning()) {
            returnTicks++;
        }

        if (!level().isClientSide) {
            if (!(getOwner() instanceof LivingEntity caster) || !caster.isAlive() || caster.level() != level() || tickCount >= MAX_LIFETIME) {
                discard();
                return;
            }
            if (entityData.get(PHASE) == OUTBOUND) {
                if (outboundDir.lengthSqr() < 1.0e-6) {
                    Vec3 v = getDeltaMovement();
                    outboundDir = v.lengthSqr() > 1.0e-6 ? v.normalize() : caster.getLookAngle();
                }
                double remaining = RANGE - outboundTravelled;
                if (remaining <= 1.0e-4) {
                    turnAt(position());
                } else {
                    float targetSpeed = remaining < DECEL_DISTANCE
                            ? Mth.lerp((float) (remaining / DECEL_DISTANCE), APEX_SPEED, LAUNCH_SPEED)
                            : LAUNCH_SPEED;
                    double step = Math.min(remaining, targetSpeed);
                    setDeltaMovement(outboundDir.scale(step));
                    hasImpulse = true;
                }
            } else if (isTurning() && turnTime >= TURN_TICKS) {
                struck.clear();
                returnTicks = 0;
                entityData.set(PHASE, RETURNING);
                playSound(SoundRegistry.GUIDING_BOLT_CAST.get(), 0.75f, 1.55f);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, 1.8f);
            }
            if (isReturning()) {
                Vec3 aimTarget = caster.getEyePosition().add(0, -0.25, 0);
                Vec3 home = aimTarget.subtract(position());
                double dist = home.length();
                if (dist < 0.65) {
                    ASFx.burst(level(), ASParticles.SKY_SPARKLE.get(), caster.getBoundingBox().getCenter(), 7, 0.22, 0.04);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.45f, 1.95f);
                    discard();
                    return;
                }
                float speed = Mth.lerp(Mth.clamp(returnTicks / 5f, 0f, 1f), RETURN_MIN_SPEED, RETURN_MAX_SPEED);
                setDeltaMovement(home.scale(Math.min(1.0, speed / dist)));
                hasImpulse = true;
            }
        } else {
            updateClientVisuals();
        }

        Vec3 before = position();
        super.tick();

        if (!level().isClientSide && !isRemoved() && entityData.get(PHASE) == OUTBOUND) {
            outboundTravelled += position().distanceTo(before);
            if (outboundTravelled >= RANGE - 1.0e-3) {
                turnAt(position());
            }
        }
    }

    private void updateClientVisuals() {
        renderDirO = renderDir;
        spinAngleO = spinAngle;

        // Mirror return steering smoothly on the client so strafing never causes visual stutter.
        if (isReturning() && getOwner() instanceof LivingEntity caster && caster.isAlive()) {
            Vec3 home = caster.getEyePosition().add(0, -0.25, 0).subtract(position());
            double dist = home.length();
            if (dist > 1.0e-4) {
                float speed = Mth.lerp(Mth.clamp(returnTicks / 5f, 0f, 1f), RETURN_MIN_SPEED, RETURN_MAX_SPEED);
                setDeltaMovement(home.scale(Math.min(1.0, speed / dist)));
            }
        } else if (isTurning()) {
            setDeltaMovement(Vec3.ZERO);
        }

        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() > 1.0e-4) {
            Vec3 desired = motion.normalize();
            // Snap across 180-degree return reversals so lerp never pitches through vertical.
            if (tickCount <= 1 || renderDir.dot(desired) < 0.25) {
                renderDir = desired;
                renderDirO = desired;
            } else {
                renderDir = renderDir.lerp(desired, 0.45).normalize();
            }
        }
        float spinRate = isTurning() ? 76f : isReturning() ? -62f : 50f;
        spinAngle += spinRate;

        if (trailHistory.isEmpty() || trailHistory.peekLast().distanceToSqr(position()) > 0.01) {
            trailHistory.addLast(position());
            while (trailHistory.size() > TRAIL_LIMIT) {
                trailHistory.removeFirst();
            }
        }
    }

    private void turnAt(Vec3 point) {
        setPos(point);
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
        turnTime = 0;
        entityData.set(PHASE, TURNING);
        ASFx.blastwave(level(), ASFx.VALKYRIE_GOLD, point.add(0, -0.15, 0), 1.35f);
        ASFx.ring(level(), ASParticles.SKY_SPARKLE.get(), point, 0.35, 12, 0.14);
        ASFx.burst(level(), ParticleTypes.END_ROD, point, 8, 0.18, 0.10);
        playSound(SoundRegistry.GUIDING_BOLT_IMPACT.get(), 0.65f, 1.55f);
    }

    @Override
    public void handleHitDetection() {
        // A stationary turning ring is harmless.
        if (!isTurning()) super.handleHitDetection();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !struck.contains(target.getUUID());
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!isTurning()) super.onHit(hit);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        Entity owner = getOwner();
        if (isReturning() || owner == null) {
            discard();
        } else {
            // Keep the turning disc cleanly on the near side of the wall. Never push it past the caster.
            Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
            double available = owner.getEyePosition().subtract(hit.getLocation()).dot(normal);
            turnAt(hit.getLocation().add(normal.scale(Math.min(TURN_CLEARANCE, Math.max(0.05, available)))));
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!isRemoved() && !isTurning() && hit.getEntity() instanceof LivingEntity victim && struck.add(victim.getUUID())) {
            boolean repeatReturn = isReturning() && struckOutbound.contains(victim.getUUID());
            if (!isReturning()) {
                struckOutbound.add(victim.getUUID());
            }
            float hitDamage = repeatReturn ? damage * REPEAT_RETURN_RATIO : damage;
            if (DamageSources.applyDamage(victim, hitDamage, ASSpells.HOLY_HALO.get().getDamageSource(this, getOwner()))) {
                Vec3 hitPos = hit.getLocation();
                ASFx.burst(level(), ASParticles.SKY_SPARKLE.get(), hitPos, 8, 0.18, 0.08);
                ASFx.burst(level(), ParticleTypes.END_ROD, hitPos, 5, 0.14, 0.10);
            }
        }
    }

    @Override
    public void trailParticles() {
        if (tickCount < 2 || (isReturning() && getOwner() != null && distanceToSqr(getOwner().getEyePosition()) < 2.25)) return;
        Vec3 forward = renderDir;
        Vec3 up = Math.abs(forward.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(up).normalize();
        Vec3 discUp = right.cross(forward).normalize();
        double a = spinAngle * Mth.DEG_TO_RAD;
        double r = isTurning() ? 0.62 : 0.50;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 rim = right.scale(Math.cos(a) * r * side).add(forward.scale(Math.sin(a) * r * side))
                    .add(discUp.scale(0.05 * side));
            level().addParticle(ASParticles.SKY_SPARKLE.get(), getX() + rim.x, getY() + rim.y, getZ() + rim.z, 0, 0.006, 0);
        }
        if (isReturning() || tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    @Override
    public void impactParticles(double x, double y, double z) {
        Vec3 pos = new Vec3(x, y, z);
        ASFx.burst(level(), ASParticles.SKY_SPARKLE.get(), pos, 10, 0.22, 0.07);
        ASFx.burst(level(), ParticleTypes.END_ROD, pos, 6, 0.15, 0.10);
    }

    @Override
    public Optional<Holder<SoundEvent>> getImpactSound() {
        return Optional.of(SoundRegistry.GUIDING_BOLT_IMPACT);
    }
}
