package de.officerooms.meg;

import de.officerooms.quest.Milestones;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 0.50.0: the base's dog. Nobody knows whose it was. It sleeps in its bed by the fireplace; pet it and it wakes up,
 * trots after you for half a minute, then goes back to bed. It cannot be hurt and never leaves the base.
 */
public class MegDog extends PathfinderMob implements GeoEntity {

    private static final EntityDataAccessor<Boolean> SLEEPING = SynchedEntityData.defineId(MegDog.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SLEEP = RawAnimation.begin().thenLoop("sleep");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID friend;
    private int followTicks;

    public MegDog(EntityType<? extends MegDog> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SLEEPING, true);
    }

    public boolean sleeping() {
        return entityData.get(SLEEPING);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6F) {
            @Override
            public boolean canUse() {
                return !sleeping() && super.canUse();
            }
        });
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel l = (ServerLevel) level();
        boolean wasAsleep = sleeping();
        entityData.set(SLEEPING, false);
        friend = player.getUUID();
        followTicks = 600;
        l.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(), 3, 0.3, 0.2, 0.3, 0);
        playSound(wasAsleep ? SoundEvents.WOLF_WHINE : SoundEvents.WOLF_PANT, 0.8F, 1.1F + random.nextFloat() * 0.1F);
        if (player instanceof ServerPlayer sp) {
            Milestones.grant(sp, "meg_dog");
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (sleeping()) {
            navigation.stop();
            return;
        }
        Player f = friend == null ? null : level().getPlayerByUUID(friend);
        if (followTicks > 0 && f != null && f.level() == level() && distanceToSqr(f) < 24 * 24) {
            followTicks--;
            if (tickCount % 10 == 0) {
                if (distanceToSqr(f) > 9) {
                    navigation.moveTo(f, 1.1);
                } else {
                    navigation.stop();
                }
            }
            return;
        }
        followTicks = 0;
        double bx = MegBase.DOG_BED.getX() + 0.5;
        double bz = MegBase.DOG_BED.getZ() + 0.5;
        if (distanceToSqr(bx, MegBase.DOG_BED.getY(), bz) < 1.2) {
            navigation.stop();
            moveTo(bx, MegBase.DOG_BED.getY() + 0.15, bz, 180F, 0F);
            setYHeadRot(180F);
            entityData.set(SLEEPING, true);
        } else if (tickCount % 20 == 0) {
            if (!navigation.moveTo(bx, MegBase.DOG_BED.getY(), bz, 1.0) && distanceToSqr(bx, MegBase.DOG_BED.getY(), bz) > 400) {
                moveTo(bx, MegBase.DOG_BED.getY() + 0.15, bz, 180F, 0F);   // got stuck somewhere: back to bed
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return sleeping() ? null : SoundEvents.WOLF_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return !sleeping();
    }

    @Override
    public boolean canChangeDimensions(Level from, Level to) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag t) {
        super.addAdditionalSaveData(t);
        t.putBoolean("Asleep", sleeping());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag t) {
        super.readAdditionalSaveData(t);
        entityData.set(SLEEPING, !t.contains("Asleep") || t.getBoolean("Asleep"));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "move", 5, s -> {
            if (sleeping()) {
                return s.setAndContinue(SLEEP);
            }
            return s.setAndContinue(s.isMoving() ? WALK : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
