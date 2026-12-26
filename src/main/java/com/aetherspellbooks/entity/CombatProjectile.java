package com.aetherspellbooks.entity;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.AbstractMagicProjectile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Shared straight-line collision rules. Iron's handles block clipping, impact events and shields. */
abstract class CombatProjectile extends AbstractMagicProjectile {
    protected CombatProjectile(EntityType<? extends CombatProjectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public void handleHitDetection() {
        // Resolve shields, allegiances and impacts on the server only.
        if (!level().isClientSide) super.handleHitDetection();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !DamageSources.isFriendlyFireBetween(getOwner(), target);
    }

    @Override
    protected List<HitResult> raycastForEntitiesAlongPath(Vec3 end, Vec3 start) {
        // AABB.clip only detects entry. At point-blank range or on reversal the sweep can START inside a foe.
        float radius = getHitDetectionInflation();
        List<HitResult> hits = new ArrayList<>();
        for (Entity target : level().getEntities(this, new AABB(start, end).inflate(radius), this::canHitEntity)) {
            HitResult hit = target instanceof LivingEntity && target.getBoundingBox().inflate(radius).contains(start)
                    ? new EntityHitResult(target, start)
                    : Utils.checkEntityIntersecting(target, start, end, radius);
            if (hit instanceof EntityHitResult && level().clip(new ClipContext(hit.getLocation(), target.getBoundingBox().getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                hits.add(hit);
            }
        }
        hits.sort(Comparator.comparingDouble(hit -> start.distanceToSqr(hit.getLocation())));
        return hits;
    }

    @Override
    protected void onHit(HitResult hit) {
        // A wall can be reported in the same tick as a nearer, fatal entity impact.
        if (!isRemoved()) super.onHit(hit);
    }
}
