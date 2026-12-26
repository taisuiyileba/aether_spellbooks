package com.aetherspellbooks.spells;

import com.aetherspellbooks.entity.ThornArc;
import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.util.ASFx;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

/**
 * Nature counterpart to Flaming Strike: an uninterruptible wide sweeping lash of razor thorns
 * that scales with held weapon damage and inflicts a brief, virulent Poison II.
 */
public class ThornSlashSpell extends AetherSpell {
    public static final float REACH = 3.6f;
    public static final int HALF_ANGLE = 75;
    public static final int POISON_TICKS = 60;
    private static final double MIN_DOT = Math.cos(Math.toRadians(HALF_ANGLE));
    private static final DustColorTransitionOptions VENOM = new DustColorTransitionOptions(
            new Vector3f(0.84f, 1.0f, 0.42f), new Vector3f(0.14f, 0.56f, 0.34f), 0.85f);
    private static final DustColorTransitionOptions TOXIC_SPORE = new DustColorTransitionOptions(
            new Vector3f(0.42f, 0.96f, 0.26f), new Vector3f(0.12f, 0.36f, 0.22f), 0.65f);

    private final DefaultConfig config = new DefaultConfig()
            .setMinRarity(SpellRarity.UNCOMMON).setSchoolResource(SchoolRegistry.NATURE_RESOURCE)
            .setMaxLevel(5).setCooldownSeconds(10).build();

    public ThornSlashSpell() {
        super("thorn_slash");
        baseManaCost = 28;
        manaCostPerLevel = 7;
        baseSpellPower = 5;
        spellPowerPerLevel = 2;
        castTime = 10;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public boolean canBeInterrupted(Player player) {
        return false;
    }

    @Override
    public int getEffectiveCastTime(int spellLevel, @Nullable LivingEntity entity) {
        return getCastTime(spellLevel);
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.ONE_HANDED_HORIZONTAL_SWING_ANIMATION;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return AnimationHolder.pass();
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundRegistry.FLAMING_STRIKE_UPSWING.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundRegistry.FLAMING_STRIKE_SWING.get());
    }

    private float damage(int spellLevel, LivingEntity caster) {
        float weapon = caster != null && caster.getAttribute(Attributes.ATTACK_DAMAGE) != null ? Utils.getWeaponDamage(caster) : 0;
        return getSpellPower(spellLevel, caster) + weapon;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(damage(spellLevel, caster), 1)),
                Component.translatable("ui.aether_spellbooks.sweep", REACH, HALF_ANGLE * 2),
                Component.translatable("ui.aether_spellbooks.poison_duration", Utils.timeFromTicks(POISON_TICKS, 1)));
    }

    @Override
    public void onServerCastTick(Level level, int spellLevel, LivingEntity caster, @Nullable MagicData magicData) {
        if (level instanceof ServerLevel server && magicData != null) {
            int remaining = magicData.getCastDurationRemaining();
            if (remaining % 3 == 1 && remaining > 0) {
                float yaw = caster instanceof Mob ? caster.getYHeadRot() : caster.getYRot();
                Vec3 forwardFlat = Vec3.directionFromRotation(0, yaw);
                Vec3 right = new Vec3(-forwardFlat.z, 0, forwardFlat.x);
                boolean offhand = SpellSelectionManager.OFFHAND.equals(magicData.getCastingEquipmentSlot());
                boolean leftHanded = (caster.getMainArm() == HumanoidArm.LEFT) != offhand;
                // Right-handed wind-up draws back to the caster's left; left-handed mirrors to the right.
                double windupSide = leftHanded ? 1.0 : -1.0;
                float progress = Mth.clamp(1f - remaining / (float) Math.max(1, getEffectiveCastTime(spellLevel, caster)), 0f, 1f);
                Vec3 gather = caster.position()
                        .add(0, caster.getBbHeight() * (0.58 + 0.14 * progress), 0)
                        .add(forwardFlat.scale(0.55 + 0.25 * progress))
                        .add(right.scale(windupSide * (0.68 + 0.18 * progress)));
                server.sendParticles(VENOM, gather.x, gather.y, gather.z, 2, 0.16, 0.14, 0.16, 0.02);
                server.sendParticles(TOXIC_SPORE, gather.x, gather.y, gather.z, 2, 0.22, 0.16, 0.22, 0.02);
            }
        }
        super.onServerCastTick(level, spellLevel, caster, magicData);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magicData) {
        if (level instanceof ServerLevel server) {
            Vec3 center = caster.position().add(0, caster.getBbHeight() * 0.58, 0);
            float yaw = caster instanceof Mob ? caster.getYHeadRot() : caster.getYRot();
            float pitch = Mth.clamp(caster.getXRot(), -55f, 55f);
            Vec3 forward3d = Vec3.directionFromRotation(pitch, yaw);
            Vec3 forwardFlat = Vec3.directionFromRotation(0, yaw);
            Vec3 right = new Vec3(-forwardFlat.z, 0, forwardFlat.x);
            Vec3 left = right.scale(-1.0);
            Vec3 slashUp = right.cross(forward3d).normalize();
            boolean offhand = SpellSelectionManager.OFFHAND.equals(magicData.getCastingEquipmentSlot());
            boolean leftHanded = (caster.getMainArm() == HumanoidArm.LEFT) != offhand;
            int sweepSign = leftHanded ? 1 : -1;
            float power = damage(spellLevel, caster);
            int hits = 0;

            AABB area = new AABB(center, center).inflate(REACH + 1.0, REACH * 0.75 + 1.3, REACH + 1.0);
            for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, area)) {
                if (victim == caster || !victim.isAlive() || victim.isSpectator() || !victim.isPickable()
                        || victim.isAlliedTo(caster) || caster.isAlliedTo(victim) || DamageSources.isFriendlyFireBetween(caster, victim)) {
                    continue;
                }
                Vec3 target = victim.getBoundingBox().getCenter();
                Vec3 rel = target.subtract(center);
                double planeOffset = Math.abs(rel.dot(slashUp));
                if (planeOffset > 1.45 + victim.getBbHeight() * 0.5) {
                    continue;
                }
                Vec3 inPlane = rel.subtract(slashUp.scale(rel.dot(slashUp)));
                double dist = inPlane.length();
                double maxReach = REACH + victim.getBbWidth() * 0.5;
                if (dist > maxReach) {
                    continue;
                }
                boolean pointBlankFront = dist < 0.72 && forward3d.dot(inPlane) >= -0.15 * dist;
                if (!pointBlankFront && dist > 1.0e-4 && forward3d.dot(inPlane) < MIN_DOT * dist) {
                    continue;
                }
                if (server.clip(new ClipContext(center, target, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, caster)).getType() != HitResult.Type.MISS) {
                    continue;
                }
                if (DamageSources.applyDamage(victim, power, getDamageSource(caster))) {
                    hits++;
                    victim.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 1), caster);
                    Vec3 sweepDir = right.scale(-sweepSign);
                    if (dist > 1.0e-4) {
                        Vec3 outward = inPlane.scale(1.0 / dist);
                        Vec3 push = outward.scale(0.82).add(sweepDir.scale(0.18)).normalize();
                        victim.knockback(0.40, -push.x, -push.z);
                    }
                    ASFx.burst(server, VENOM, target, 10, 0.26, 0.05);
                    ASFx.burst(server, TOXIC_SPORE, target, 8, 0.24, 0.06);
                    ASFx.burst(server, ParticleTypes.CRIT, target, 4, 0.20, 0.12);
                    // Directional venomous impact sparks sheared along the swing trajectory.
                    for (int k = 0; k < 3; k++) {
                        Vec3 v = sweepDir.scale(0.24 + k * 0.05).add(forward3d.scale(0.14)).add(0, 0.05 * (k - 1), 0);
                        server.sendParticles(ParticleTypes.ENCHANTED_HIT, target.x, target.y, target.z, 0, v.x, v.y, v.z, 0.85);
                    }
                }
            }

            // Scatter directional venom dust and crisp emerald sparks along the canted sweeping crescent.
            float cantSin = Mth.sin(11f * Mth.DEG_TO_RAD);
            Vec3 surgeOrigin = center.add(forward3d.scale(0.26));
            for (int i = 0; i <= 10; i++) {
                float t = i / 10.0f;
                float a = sweepSign * (2f * t - 1f) * HALF_ANGLE * Mth.DEG_TO_RAD;
                float cosA = Mth.cos(a);
                float sinA = Mth.sin(a);
                Vec3 radial = forward3d.scale(cosA).add(left.scale(sinA));
                Vec3 tangent = forward3d.scale(-sinA).add(left.scale(cosA)).scale(sweepSign);
                double cantY = -cantSin * sweepSign * sinA;
                Vec3 p = surgeOrigin.add(radial.scale(REACH * 0.92)).add(slashUp.scale(cantY * REACH * 0.92));
                server.sendParticles(VENOM, p.x, p.y, p.z, 2, 0.12, 0.08, 0.12, 0.03);
                if (i % 2 == 0) {
                    server.sendParticles(TOXIC_SPORE, p.x, p.y, p.z, 2, 0.14, 0.08, 0.14, 0.02);
                    Vec3 flick = tangent.scale(0.20).add(radial.scale(0.14));
                    server.sendParticles(ParticleTypes.ENCHANTED_HIT, p.x, p.y, p.z, 0, flick.x, flick.y, flick.z, 0.75);
                }
            }
            server.playSound(null, center.x, center.y, center.z, SoundEvents.SWEET_BERRY_BUSH_BREAK, SoundSource.PLAYERS, 0.85f, 0.92f);
            if (hits > 0) {
                server.playSound(null, center.x, center.y, center.z, SoundEvents.THORNS_HIT, SoundSource.PLAYERS, 0.75f, 1.15f);
            }
            ASFx.shake(server, center, hits > 0 ? 7 : 5, hits > 0 ? 5 : 3);

            ThornArc arc = new ThornArc(ASEntities.THORN_ARC.get(), server);
            arc.setOwner(caster);
            arc.setPos(center);
            arc.setYRot(yaw);
            arc.setXRot(pitch);
            arc.setLeftHanded(leftHanded);
            server.addFreshEntity(arc);
        }
        super.onCast(level, spellLevel, caster, source, magicData);
    }
}
