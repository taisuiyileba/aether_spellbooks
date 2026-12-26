package com.aetherspellbooks.entity;

import com.aetherspellbooks.registry.ASBlocks;
import com.aetherspellbooks.registry.ASEntities;
import com.aetherspellbooks.registry.ASParticles;
import com.aetherspellbooks.registry.ASSpells;
import com.aetherspellbooks.util.ASFx;
import com.aetherteam.aether.block.AetherBlocks;
import com.aetherteam.aether.block.dungeon.ChestMimicBlock;
import com.aetherteam.aether.client.AetherSoundEvents;
import com.aetherteam.aether.entity.monster.dungeon.Mimic;
import com.aetherteam.aether.loot.AetherLoot;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Radiant Ambrosium orb fired by Ambrosium Lantern.
 * Places a floating light source on impact, emits a revelation pulse that exposes nearby hostiles,
 * chests and disguised Mimics, and purifies directly struck Chest Mimics into real Silver Dungeon chests.
 */
public class AmbrosiumLanternOrb extends CombatProjectile {
    public static final double MAX_RANGE = 24.0;
    private static final float SPEED = 1.35f;

    private int lanternDurationTicks = 2100;
    private int revealRadius = 10;
    private int glowTicks = 120;
    private double travelled;

    public AmbrosiumLanternOrb(EntityType<? extends AmbrosiumLanternOrb> type, Level level) {
        super(type, level);
    }

    public AmbrosiumLanternOrb(Level level, LivingEntity owner) {
        this(ASEntities.AMBROSIUM_LANTERN_ORB.get(), level);
        setOwner(owner);
    }

    public void configure(float mimicDamage, int lanternDurationTicks, int revealRadius, int glowTicks) {
        setDamage(mimicDamage);
        this.lanternDurationTicks = lanternDurationTicks;
        this.revealRadius = revealRadius;
        this.glowTicks = glowTicks;
    }

    @Override
    public float getSpeed() {
        return SPEED;
    }

    @Override
    public float getHitDetectionInflation() {
        return 0.35f;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        // Passes past regular mobs so players can light distant walls cleanly, while directly hitting Mimics.
        return target instanceof Mimic && super.canHitEntity(target);
    }

    @Override
    public void tick() {
        Vec3 before = position();
        super.tick();
        if (!level().isClientSide && !isRemoved()) {
            travelled += position().distanceTo(before);
            if (travelled >= MAX_RANGE) {
                ServerLevel server = (ServerLevel) level();
                BlockPos pos = blockPosition();
                placeLantern(server, pos);
                revelationPulse(server, position());
                discard();
            }
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (level().isClientSide || isRemoved()) return;
        ServerLevel server = (ServerLevel) level();
        BlockPos hitPos = hit.getBlockPos();
        BlockState state = server.getBlockState(hitPos);

        if (state.is(AetherBlocks.CHEST_MIMIC.get())) {
            purifyMimicBlock(server, hitPos, state);
            BlockPos lampPos = hitPos.relative(hit.getDirection());
            placeLantern(server, lampPos);
            revelationPulse(server, Vec3.atCenterOf(hitPos));
            discard();
            return;
        }

        BlockPos placePos = state.canBeReplaced() ? hitPos : hitPos.relative(hit.getDirection());
        placeLantern(server, placePos);
        revelationPulse(server, Vec3.atCenterOf(placePos));
        discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level().isClientSide || isRemoved()) return;
        if (hit.getEntity() instanceof Mimic mimic) {
            ServerLevel server = (ServerLevel) level();
            mimic.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0));
            mimic.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            mimic.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
            // Leave the Mimic alive for transmutation. Other mods may still amplify the hit.
            float nonlethal = Math.min(damage, mimic.getHealth() * 0.9f);
            boolean hitApplied = DamageSources.applyDamage(mimic, nonlethal,
                    ASSpells.AMBROSIUM_LANTERN.get().getDamageSource(this, getOwner()));

            Vec3 center = mimic.getBoundingBox().getCenter();
            if (hitApplied && mimic.isAlive() && mimic.getHealth() <= mimic.getMaxHealth() * 0.40f) {
                purifyMimicEntity(server, mimic);
            } else {
                ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), center, 14, 0.35, 0.08);
                server.playSound(null, center.x, center.y, center.z, AetherSoundEvents.ITEM_AMBROSIUM_SHARD.get(), SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            revelationPulse(server, center);
            discard();
        }
    }

    private void placeLantern(ServerLevel server, BlockPos pos) {
        BlockState existing = server.getBlockState(pos);
        if (!existing.isAir() && !existing.is(ASBlocks.AMBROSIUM_LANTERN.get()) && !existing.canBeReplaced()) {
            return;
        }
        Block lantern = ASBlocks.AMBROSIUM_LANTERN.get();
        server.setBlock(pos, lantern.defaultBlockState(), Block.UPDATE_ALL);
        // Scheduled ticks are deduplicated by position and block, even after replacement.
        var ticks = server.getBlockTicks();
        if (ticks.hasScheduledTick(pos, lantern) || ticks.willTickThisTick(pos, lantern)) {
            ticks.clearArea(BoundingBox.fromCorners(pos, pos));
        }
        server.scheduleTick(pos, lantern, lanternDurationTicks);
        Vec3 c = Vec3.atCenterOf(pos);
        ASFx.burst(server, ASParticles.SKY_SPARKLE.get(), c, 12, 0.25, 0.05);
        server.playSound(null, c.x, c.y, c.z, AetherSoundEvents.ITEM_AMBROSIUM_SHARD.get(), SoundSource.PLAYERS, 0.85f, 1.35f);
    }

    private void purifyMimicBlock(ServerLevel server, BlockPos pos, BlockState mimicState) {
        Direction facing = mimicState.hasProperty(ChestMimicBlock.FACING) ? mimicState.getValue(ChestMimicBlock.FACING) : Direction.NORTH;
        boolean waterlogged = mimicState.hasProperty(ChestMimicBlock.WATERLOGGED) && mimicState.getValue(ChestMimicBlock.WATERLOGGED);
        BlockState chestState = Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, facing)
                .setValue(ChestBlock.WATERLOGGED, waterlogged);
        server.setBlock(pos, chestState, Block.UPDATE_ALL);
        if (server.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(AetherLoot.SILVER_DUNGEON, server.random.nextLong());
        }
        Vec3 c = Vec3.atCenterOf(pos);
        ASFx.blastwave(server, ASFx.VALKYRIE_GOLD, c, 2.2f);
        ASFx.ring(server, ASParticles.SKY_SPARKLE.get(), c.add(0, 0.4, 0), 0.7, 16, 0.14);
        server.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.3f);
        server.playSound(null, c.x, c.y, c.z, AetherSoundEvents.BLOCK_CHEST_MIMIC_OPEN.get(), SoundSource.PLAYERS, 0.6f, 1.5f);
    }

    private void purifyMimicEntity(ServerLevel server, Mimic mimic) {
        BlockPos pos = mimic.blockPosition();
        Direction facing = getOwner() != null ? getOwner().getDirection().getOpposite() : Direction.NORTH;
        Vec3 c = mimic.getBoundingBox().getCenter();
        // Discard without triggering Mimic's standard death drops to avoid doubling loot.
        mimic.discard();

        BlockState existing = server.getBlockState(pos);
        if (existing.isAir() || existing.canBeReplaced()) {
            server.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), Block.UPDATE_ALL);
            if (server.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                chest.setLootTable(AetherLoot.SILVER_DUNGEON, server.random.nextLong());
            }
        } else {
            var table = server.getServer().reloadableRegistries().getLootTable(AetherLoot.SILVER_DUNGEON);
            var params = new LootParams.Builder(server)
                    .withParameter(LootContextParams.ORIGIN, c)
                    .create(LootContextParamSets.CHEST);
            for (var stack : table.getRandomItems(params)) {
                Block.popResource(server, pos, stack);
            }
        }
        ASFx.blastwave(server, ASFx.VALKYRIE_GOLD, c, 2.4f);
        ASFx.ring(server, ASParticles.SKY_SPARKLE.get(), c, 0.8, 18, 0.16);
        server.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.25f);
        server.playSound(null, c.x, c.y, c.z, AetherSoundEvents.ENTITY_MIMIC_DEATH.get(), SoundSource.PLAYERS, 0.65f, 1.4f);
    }

    private void revelationPulse(ServerLevel server, Vec3 origin) {
        int r = Math.min(16, Math.max(4, revealRadius));
        AABB box = new AABB(origin, origin).inflate(r);
        Entity owner = getOwner();
        for (LivingEntity mob : server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != owner && (e instanceof Enemy || e instanceof Mimic)
                        && (owner == null || !DamageSources.isFriendlyFireBetween(owner, e)))) {
            if (mob.position().distanceToSqr(origin) <= r * r) {
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, glowTicks, 0));
            }
        }

        BlockPos center = BlockPos.containing(origin);
        boolean foundMimicBlock = false;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int yRange = Math.min(8, r);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -yRange; dy <= yRange; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    BlockState state = server.getBlockState(cursor);
                    if (state.is(AetherBlocks.CHEST_MIMIC.get())) {
                        foundMimicBlock = true;
                        server.sendParticles(ParticleTypes.FLAME, cursor.getX() + 0.5, cursor.getY() + 1.15, cursor.getZ() + 0.5,
                                8, 0.25, 0.25, 0.25, 0.03);
                        server.sendParticles(ParticleTypes.CRIT, cursor.getX() + 0.5, cursor.getY() + 1.15, cursor.getZ() + 0.5,
                                6, 0.3, 0.2, 0.3, 0.05);
                    } else if (isTreasureContainer(state)) {
                        server.sendParticles(ASParticles.SKY_SPARKLE.get(), cursor.getX() + 0.5, cursor.getY() + 1.25, cursor.getZ() + 0.5,
                                6, 0.2, 0.4, 0.2, 0.02);
                    }
                }
            }
        }
        ASFx.blastwave(server, ASFx.VALKYRIE_GOLD, origin, Math.min(6.0f, r * 0.45f));
        if (foundMimicBlock) {
            server.playSound(null, origin.x, origin.y, origin.z, AetherSoundEvents.BLOCK_CHEST_MIMIC_OPEN.get(), SoundSource.PLAYERS, 0.65f, 1.35f);
        }
    }

    private static boolean isTreasureContainer(BlockState state) {
        return state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)
                || state.is(AetherBlocks.TREASURE_CHEST.get())
                || state.is(ASBlocks.CARVED_VAULT.get())
                || state.is(ASBlocks.ANGELIC_VAULT.get())
                || state.is(ASBlocks.HELLFIRE_VAULT.get());
    }

    @Override
    public void trailParticles() {
        level().addParticle(ASParticles.SKY_SPARKLE.get(), getX(), getY() + 0.12, getZ(), 0, 0.01, 0);
        if (tickCount % 2 == 0) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY() + 0.12, getZ(), 0, 0, 0);
        }
    }

    @Override
    public void impactParticles(double x, double y, double z) {
        ASFx.burst(level(), ASParticles.SKY_SPARKLE.get(), new Vec3(x, y, z), 10, 0.25, 0.05);
    }

    @Override
    public Optional<Holder<SoundEvent>> getImpactSound() {
        return Optional.of(SoundEvents.AMETHYST_BLOCK_CHIME)
                .map(s -> net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(s));
    }
}
