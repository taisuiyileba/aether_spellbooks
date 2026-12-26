package com.aetherspellbooks.spells;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/** One aimed shot. A mob's body can still be turning when its spell goal releases the shot. */
abstract class SingleProjectileSpell extends AetherSpell {
    private final DefaultConfig config;
    private final Supplier<SoundEvent> sound;
    private final Function<Level, AbstractMagicProjectile> factory;

    protected SingleProjectileSpell(String id, DefaultConfig config, Supplier<SoundEvent> sound, Function<Level, AbstractMagicProjectile> factory) {
        super(id);
        this.config = config;
        this.sound = sound;
        this.factory = factory;
        castTime = 0;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(sound.get());
    }

    protected float damage(int spellLevel, LivingEntity caster) {
        return getSpellPower(spellLevel, caster);
    }

    protected MutableComponent damageInfo(int spellLevel, LivingEntity caster) {
        return Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(damage(spellLevel, caster), 1));
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magicData) {
        if (level instanceof ServerLevel server) {
            // Start inside the caster so the first sweep also checks a wall directly in front of their face.
            Vec3 from = caster.getEyePosition().add(0, -Math.min(0.18, caster.getEyeHeight() * 0.15), 0);
            Vec3 aim = caster.getLookAngle();
            if (caster instanceof Mob mob) {
                LivingEntity target = mob.getTarget();
                if (target != null && target.isAlive() && target.level() == level) {
                    Vec3 offset = target.getBoundingBox().getCenter().subtract(from);
                    if (offset.lengthSqr() > 1.0e-6) aim = offset.normalize();
                }
            }
            AbstractMagicProjectile shot = factory.apply(server);
            shot.setOwner(caster);
            shot.setPos(from);
            shot.setDamage(damage(spellLevel, caster));
            shot.shoot(aim);
            server.addFreshEntity(shot);
        }
        super.onCast(level, spellLevel, caster, source, magicData);
    }
}
