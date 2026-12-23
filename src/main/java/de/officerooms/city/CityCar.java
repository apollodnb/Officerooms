package de.officerooms.city;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 0.53.0: an empty car. It only ever moves while nobody is looking at it. */
public final class CityCar extends Entity {

    private static final EntityDataAccessor<Integer> PAINT = SynchedEntityData.defineId(CityCar.class, EntityDataSerializers.INT);
    /** Half length and half width. */
    private static final double HL = 2.2, HW = 0.95;
    private boolean parked;
    private int unseen;
    private int go;

    public CityCar(EntityType<? extends CityCar> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    void place(double x, double y, double z, float yaw, int paint, boolean parked) {
        moveTo(x, y, z, yaw, 0F);
        entityData.set(PAINT, paint);
        this.parked = parked;
        this.go = 40 + random.nextInt(200);
        setBoundingBox(makeBoundingBox());
    }

    public int paint() {
        return entityData.get(PAINT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(PAINT, 0);
    }

    @Override
    protected AABB makeBoundingBox() {
        boolean alongX = Math.abs(getYRot() % 180F) > 45F;
        double hx = alongX ? HL : HW;
        double hz = alongX ? HW : HL;
        return new AABB(getX() - hx, getY(), getZ() - hz, getX() + hx, getY() + 1.35, getZ() + hz);
    }

    /** Whether any player could see it right now. */
    boolean observed() {
        Vec3 mid = new Vec3(getX(), getY() + 1.1, getZ());
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) > 110 * 110) {
                continue;
            }
            Vec3 to = mid.subtract(p.getEyePosition());
            if (to.lengthSqr() < 9 || to.normalize().dot(p.getViewVector(1F)) > 0.35
                    && level().clip(new ClipContext(p.getEyePosition(), mid, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (tickCount % 40 == 0 && level().getNearestPlayer(this, 150) == null) {
            discard();
            return;
        }
        if (observed()) {
            if (unseen > 30 && go > 0 && !parked) {
                go = 60 + random.nextInt(160);
            }
            unseen = 0;
            return;
        }
        unseen++;
        if (parked) {
            if (unseen == 200 && random.nextInt(3) == 0) {
                setYRot(getYRot() + 180F);                                     // it was the other way round before. Was it?
            }
            return;
        }
        if (unseen < 25) {
            return;
        }
        if (go <= 0) {
            if (random.nextInt(120) == 0) {
                go = 40 + random.nextInt(200);
            }
            return;
        }
        go--;
        Vec3 dir = Vec3.directionFromRotation(0F, getYRot());
        AABB ahead = getBoundingBox().expandTowards(dir.scale(5)).inflate(0.1);
        if (!level().getEntities(this, ahead, e -> e instanceof CityCar || e instanceof net.minecraft.world.entity.LivingEntity && !e.isSpectator()).isEmpty()
                || !level().getBlockState(BlockPos.containing(getX() + dir.x * 4, getY(), getZ() + dir.z * 4)).isAir()
                || level().getBlockState(BlockPos.containing(getX() + dir.x * 4, getY() - 1, getZ() + dir.z * 4)).isAir()) {
            return;
        }
        setPos(getX() + dir.x * 0.35, getY(), getZ() + dir.z * 0.35);
        if (go % 25 == 0) {
            level().playSound(null, blockPosition(), CityEvents.CAR.get(), SoundSource.NEUTRAL, 0.7F, 0.9F + random.nextFloat() * 0.2F);
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
    }
}
