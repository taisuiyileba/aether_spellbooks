package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.spells.ThornShardSpell;
import com.aetherspellbooks.util.ASFx;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Optional;

/** The registered entity type identifies the bolt on both sides, including when a client joins mid-flight. */
public class AetherBolt extends CombatProjectile {
    private static final DustColorTransitionOptions LEAF = new DustColorTransitionOptions(
            new Vector3f(0.84f, 1.0f, 0.42f), new Vector3f(0.16f, 0.52f, 0.34f), 0.58f);
    private static final DustColorTransitionOptions BLOOD = new DustColorTransitionOptions(
            new Vector3f(1.0f, 0.16f, 0.30f), new Vector3f(0.42f, 0.03f, 0.16f), 0.68f);

    public AetherBolt(EntityType<? extends AetherBolt> type, Level level) {
        super(type, level);
    }

    public boolean isThorn() {
        return getType() == ASEntities.THORN_SHARD.get();
    }

    @Override
    public float getSpeed() {
        return isThorn() ? 1.85f : 1.55f;
    }

    @Override
    public void tick() {
        if (tickCount >= 32 || (!level().isClientSide && getOwner() == null)) {
            discard();
            return;
        }
        super.tick();
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (isRemoved() || level().isClientSide) return;
        var spell = isThorn() ? ASSpells.THORN_SHARD.get() : ASSpells.CRIMSON_BOLT.get();
        if (hit.getEntity() instanceof LivingEntity victim && getOwner() instanceof LivingEntity owner) {
            boolean damaged = DamageSources.applyDamage(victim, damage, spell.getDamageSource(this, owner));
            if (damaged) {
                if (isThorn()) {
                    victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ThornShardSpell.SLOW_TICKS, 0), owner);
                } else {
                    ASFx.burst(level(), ParticleHelper.SIPHON, hit.getLocation(), 5, 0.18, 0.05);
                }
            }
        }
        discard();
    }

    @Override
    public void trailParticles() {
        if (tickCount <= 1) return;
        Vec3 v = getDeltaMovement();
        if (v.lengthSqr() < 1.0e-5) return;
        Vec3 forward = v.normalize();
        Vec3 upRef = Math.abs(forward.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = forward.cross(upRef).normalize();
        Vec3 up = right.cross(forward).normalize();
        boolean thorn = isThorn();
        for (int i = 0; i < 3; i++) {
            Vec3 p = position().add(v.scale(i * 0.33));
            double a = (tickCount + i * 0.33) * (thorn ? 2.4 : -2.8);
            Vec3 spiral = right.scale(0.055 * Math.cos(a)).add(up.scale(0.055 * Math.sin(a)));
            level().addParticle(thorn ? LEAF : BLOOD, p.x + spiral.x, p.y + spiral.y, p.z + spiral.z,
                    0, thorn ? 0.004 : -0.008, 0);
        }
        if (!thorn && tickCount % 2 == 0) {
            level().addParticle(ParticleHelper.BLOOD, getX(), getY(), getZ(), 0, -0.02, 0);
        }
    }

    @Override
    public void impactParticles(double x, double y, double z) {
        Vec3 pos = new Vec3(x, y, z);
        if (isThorn()) {
            ASFx.burst(level(), LEAF, pos, 10, 0.15, 0.05);
            ASFx.burst(level(), ParticleTypes.CRIT, pos, 4, 0.12, 0.08);
        } else {
            ASFx.burst(level(), BLOOD, pos, 10, 0.16, 0.05);
            ASFx.burst(level(), ParticleHelper.BLOOD, pos, 6, 0.14, 0.08);
        }
    }

    @Override
    public Optional<Holder<SoundEvent>> getImpactSound() {
        return Optional.of(isThorn() ? Holder.direct(SoundEvents.SWEET_BERRY_BUSH_BREAK) : SoundRegistry.BLOOD_NEEDLE_IMPACT);
    }
}
