package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.client.AetherSoundEvents;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A spectral Slider monolith enveloping the caster during Slider Charge.
 * Drives a heavy horizontal bull-rush, reduces incoming damage, sweeps enemies along the path,
 * and unleashes a seismic shockwave upon colliding with a solid wall.
 * Tagged in {@code aether:slider_damaging_projectiles} so ramming the Slider damages it cleanly.
 */
public class SliderChargeShell extends Projectile {
    public static final int STAGGER_TICKS = 30;
    public static final float WALL_SLAM_RATIO = 0.75f;
    public static final float STRUCK_WALL_SLAM_RATIO = 0.35f;

    private static final EntityDataAccessor<Integer> CASTER_ID = SynchedEntityData.defineId(SliderChargeShell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SHELL_SCALE = SynchedEntityData.defineId(SliderChargeShell.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CHARGE_YAW = SynchedEntityData.defineId(SliderChargeShell.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(SliderChargeShell.class, EntityDataSerializers.INT);

    private static final Map<UUID, SliderChargeShell> ACTIVE = new ConcurrentHashMap<>();

    @Nullable
    private LivingEntity caster;
    private Vec3 direction = new Vec3(0, 0, 1);
    private float damage;
    private float halfWidth = 1.0f;
    private float slamRadius = 3.0f;
    private float damageReduction = 0.4f;
    private double speedPerTick = 0.85;
    private final Set<UUID> struck = new HashSet<>();

    public SliderChargeShell(EntityType<? extends SliderChargeShell> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public SliderChargeShell(Level level, LivingEntity caster, Vec3 direction, int durationTicks, float scale) {
        this(ASEntities.SLIDER_CHARGE_SHELL.get(), level);
        this.caster = caster;
        setOwner(caster);
        this.direction = direction.lengthSqr() > 1.0e-6 ? direction.normalize() : new Vec3(0, 0, 1);
        float yaw = (float) Math.toDegrees(Math.atan2(-this.direction.x, this.direction.z));
        setPos(caster.getX(), caster.getY(), caster.getZ());
        setYRot(yaw);
        this.yRotO = yaw;
        entityData.set(CASTER_ID, caster.getId());
        entityData.set(SHELL_SCALE, scale);
        entityData.set(CHARGE_YAW, yaw);
        entityData.set(DURATION, durationTicks);
    }

    public void configure(float damage, float halfWidth, float slamRadius, float damageReduction, double distance) {
        this.damage = damage;
        this.halfWidth = halfWidth;
        this.slamRadius = slamRadius;
        this.damageReduction = damageReduction;
        int dur = Math.max(1, getDuration());
        this.speedPerTick = distance / dur;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CASTER_ID, -1);
        builder.define(SHELL_SCALE, 1.0f);
        builder.define(CHARGE_YAW, 0f);
        builder.define(DURATION, 12);
    }

    public int getCasterId() {
        return entityData.get(CASTER_ID);
    }

    public float getShellScale() {
        return entityData.get(SHELL_SCALE);
    }

    public float getChargeYaw() {
        return entityData.get(CHARGE_YAW);
    }

    public int getDuration() {
        return entityData.get(DURATION);
    }

    @Nullable
    public LivingEntity resolveCaster() {
        if (caster != null) return caster;
        int id = getCasterId();
        return id >= 0 && level().getEntity(id) instanceof LivingEntity living ? living : null;
    }

    public static float getDamageReduction(LivingEntity entity) {
        SliderChargeShell active = ACTIVE.get(entity.getUUID());
        return active != null && !active.isRemoved() ? active.damageReduction : 0f;
    }

    public static boolean isCharging(LivingEntity entity) {
        SliderChargeShell active = ACTIVE.get(entity.getUUID());
        return active != null && !active.isRemoved();
    }

    public static void clearActive() {
        ACTIVE.clear();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide && caster != null) {
            SliderChargeShell old = ACTIVE.put(caster.getUUID(), this);
            if (old != null && old != this && !old.isRemoved()) {
                old.discard();
            }
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && caster != null) {
            ACTIVE.remove(caster.getUUID(), this);
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            LivingEntity owner = resolveCaster();
            if (owner != null) {
                setPos(owner.getX(), owner.getY(), owner.getZ());
                if (tickCount % 2 == 0) {
                    Vec3 trail = owner.position().add(0, owner.getBbHeight() * 0.4, 0).subtract(direction.scale(0.6));
                    level().addParticle(ASParticles.GRAVITY_MOTE.get(),
                            trail.x + (random.nextDouble() - 0.5) * 0.9,
                            trail.y + (random.nextDouble() - 0.5) * 0.8,
                            trail.z + (random.nextDouble() - 0.5) * 0.9,
                            0, 0.03, 0);
                }
            }
            return;
        }

        ServerLevel server = (ServerLevel) level();
        if (caster == null || !caster.isAlive() || caster.level() != server) {
            discard();
            return;
        }
        // Sneaking lets the caster brake safely before a floating island ledge.
        if (tickCount > 1 && caster.isShiftKeyDown()) {
            caster.setDeltaMovement(caster.getDeltaMovement().scale(0.25));
            caster.hurtMarked = true;
            caster.resetFallDistance();
            discard();
            return;
        }

        Vec3 prevPos = caster.position();
        double vertical = Math.max(-0.08, Math.min(0.08, caster.getDeltaMovement().y * 0.4));
        Vec3 step = direction.scale(speedPerTick);

        // Check solid wall ahead at torso height so we detonate cleanly instead of scraping indefinitely.
        Vec3 chest = prevPos.add(0, Math.min(1.0, caster.getBbHeight() * 0.55), 0);
        Vec3 probeEnd = chest.add(direction.scale(Math.max(0.95, halfWidth * 0.65) + speedPerTick));
        var clip = server.clip(new ClipContext(chest, probeEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        boolean hitWall = clip.getType() == HitResult.Type.BLOCK;

        if (!hitWall) {
            if (caster instanceof FakePlayer) {
                Vec3 next = prevPos.add(step);
                caster.moveTo(next.x, next.y, next.z, caster.getYRot(), caster.getXRot());
            } else {
                caster.setDeltaMovement(step.x, vertical, step.z);
                caster.hurtMarked = true;
            }
        } else {
            Vec3 stop = clip.getLocation().subtract(direction.scale(0.75));
            if (caster instanceof FakePlayer) {
                caster.moveTo(stop.x, prevPos.y, stop.z, caster.getYRot(), caster.getXRot());
            } else {
                caster.setDeltaMovement(0, 0.06, 0);
                caster.hurtMarked = true;
            }
        }

        caster.resetFallDistance();
        setPos(caster.getX(), caster.getY(), caster.getZ());

        // Sweep enemies across the step corridor.
        Vec3 currPos = caster.position();
        AABB sweep = new AABB(prevPos, currPos).inflate(halfWidth, 0.6, halfWidth).expandTowards(0, caster.getBbHeight() + 0.5, 0);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, sweep, t -> canHit(caster, t))) {
            if (struck.add(target.getUUID())) {
                strikeTarget(server, target, damage, 0.95);
            }
        }

        if (tickCount % 3 == 0) {
            Vec3 dust = currPos.add(0, 0.3, 0);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, StonebreakerShard.holystone()),
                    dust.x, dust.y, dust.z, 5, 0.45, 0.25, 0.45, 0.08);
        }

        if (hitWall) {
            wallSlam(server, clip.getLocation());
            discard();
            return;
        }

        if (tickCount >= getDuration()) {
            caster.setDeltaMovement(caster.getDeltaMovement().multiply(0.35, 1.0, 0.35));
            caster.hurtMarked = true;
            caster.resetFallDistance();
            ASFx.ring(server, ASParticles.GRAVITY_MOTE.get(), currPos.add(0, 0.4, 0), halfWidth * 0.7, 14, 0.14);
            discard();
        }
    }

    private void strikeTarget(ServerLevel server, LivingEntity target, float amount, double kb) {
        if (DamageSources.applyDamage(target, amount, ASSpells.SLIDER_CHARGE.get().getDamageSource(this, caster))) {
            target.knockback(kb, -direction.x, -direction.z);
            target.setDeltaMovement(target.getDeltaMovement().add(0, 0.25, 0));
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER_TICKS, 0));
            Vec3 c = target.getBoundingBox().getCenter();
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, StonebreakerShard.holystone()),
                    c.x, c.y, c.z, 10, 0.25, 0.25, 0.25, 0.12);
            ASFx.burst(server, ASParticles.GRAVITY_MOTE.get(), c, 8, 0.3, 0.08);
            server.playSound(null, c.x, c.y, c.z, AetherSoundEvents.ENTITY_SLIDER_COLLIDE.get(), SoundSource.PLAYERS, 0.65f, 1.25f);
        }
    }

    private void wallSlam(ServerLevel server, Vec3 impact) {
        AABB area = new AABB(impact, impact).inflate(slamRadius, 2.2, slamRadius);
        for (LivingEntity target : server.getEntitiesOfClass(LivingEntity.class, area, t -> canHit(caster, t)
                && t.position().distanceToSqr(impact) <= slamRadius * slamRadius + 1.5)) {
            boolean alreadyStruck = struck.contains(target.getUUID());
            float slamDamage = damage * (alreadyStruck ? STRUCK_WALL_SLAM_RATIO : WALL_SLAM_RATIO);
            var source = ASSpells.SLIDER_CHARGE.get().getDamageSource(this, caster);
            int prevInvuln = target.invulnerableTime;
            if (alreadyStruck) {
                source = source.setIFrames(0);
                target.invulnerableTime = 0;
            }
            if (DamageSources.applyDamage(target, slamDamage, source)) {
                Vec3 away = target.position().subtract(impact).multiply(1, 0, 1);
                away = away.lengthSqr() < 1.0e-4 ? direction : away.normalize();
                target.setDeltaMovement(target.getDeltaMovement().add(away.scale(0.65)).add(0, 0.42, 0));
                target.hurtMarked = true;
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER_TICKS, 1));
            } else if (alreadyStruck) {
                target.invulnerableTime = prevInvuln;
            }
        }
        ASFx.blastwave(server, ASFx.FROST_CYAN, impact, slamRadius);
        ASFx.blastwave(server, ASFx.GRAVITITE_PINK, impact, slamRadius * 0.65f);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, StonebreakerShard.holystone()),
                impact.x, impact.y, impact.z, 26, 0.6, 0.6, 0.6, 0.18);
        ASFx.ring(server, ASParticles.GRAVITY_MOTE.get(), impact, 0.6, 20, 0.28);
        ASFx.shake(server, impact, 12, 8);
        server.playSound(null, impact.x, impact.y, impact.z, AetherSoundEvents.ENTITY_SLIDER_COLLIDE.get(), SoundSource.PLAYERS, 1.15f, 0.9f);
    }

    private static boolean canHit(LivingEntity caster, LivingEntity target) {
        return target != caster && target.isAlive() && !target.isSpectator()
                && !DamageSources.isFriendlyFireBetween(caster, target);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        float s = Math.max(1.0f, getShellScale());
        return super.getBoundingBoxForCulling().inflate(1.8 * s, 2.2 * s, 1.8 * s);
    }
}
