package com.aetherspellbooks.entity;

import com.aetherspellbooks.spells.ThornSlashSpell;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Visual slash wave that hugs the caster during the active swing and then lingers briefly as it fades. */
public class ThornArc extends OwnedSpellEntity {
    public static final int DURATION = 8;
    private static final int FOLLOW_TICKS = 3;
    private static final EntityDataAccessor<Boolean> LEFT_HAND = SynchedEntityData.defineId(ThornArc.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(ThornArc.class, EntityDataSerializers.INT);

    public ThornArc(EntityType<? extends ThornArc> type, Level level) {
        super(type, level);
        setLifetime(DURATION);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LEFT_HAND, false);
        builder.define(OWNER_ID, -1);
    }

    @Override
    public void setOwner(@Nullable LivingEntity owner) {
        super.setOwner(owner);
        entityData.set(OWNER_ID, owner == null ? -1 : owner.getId());
    }

    public boolean isLeftHanded() {
        return entityData.get(LEFT_HAND);
    }

    public void setLeftHanded(boolean left) {
        entityData.set(LEFT_HAND, left);
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount <= FOLLOW_TICKS) {
            int ownerId = entityData.get(OWNER_ID);
            Entity anchor = ownerId >= 0 ? level().getEntity(ownerId) : getOwner();
            if (anchor != null && anchor.isAlive() && anchor.distanceToSqr(this) < 12.25) {
                setPos(anchor.getX(), anchor.getY() + anchor.getBbHeight() * 0.58, anchor.getZ());
            }
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(ThornSlashSpell.REACH + 0.8, 1.8, ThornSlashSpell.REACH + 0.8);
    }
}
