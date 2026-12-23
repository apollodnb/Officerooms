package de.officerooms.entity;

import de.officerooms.quest.Milestones;
import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 0.51.0: Facelings (the Deep End). People with empty faces. They drift about at random, wade along the ledges and
 * swim the dark pools; now and then one falls in behind you for a while and keeps its distance. They never attack.
 */
public class Faceling extends PathfinderMob implements GeoEntity {

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Faceling(EntityType<? extends Faceling> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 20.0).add(Attributes.ATTACK_DAMAGE, 3.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CityMobGoal());                        // 0.52.0: only in Level 11
        goalSelector.addGoal(2, new TrailGoal());
        goalSelector.addGoal(4, new SidewalkGoal());
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.7, 60));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 14F, 0.6F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return de.officerooms.megastructure.DeepEndEvents.FACELING.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return d > 72 * 72;
    }

    /** Sometimes follows a player for 6-12 seconds at a distance of three to five blocks, then loses interest. */
    final class TrailGoal extends Goal {
        private Player target;
        private int ticks;
        private int cooldown = 200;

        TrailGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (getRandom().nextInt(80) != 0) {
                return false;
            }
            target = level().getNearestPlayer(Faceling.this, 12);
            return target != null && !target.isSpectator() && !target.isCreative();
        }

        @Override
        public void start() {
            ticks = 120 + getRandom().nextInt(120);
            if (target instanceof ServerPlayer sp) {
                Milestones.grant(sp, "faceling_followed");
            }
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && target != null && target.isAlive() && distanceToSqr(target) < 24 * 24;
        }

        @Override
        public void tick() {
            ticks--;
            getLookControl().setLookAt(target, 30F, 30F);
            if (distanceToSqr(target) > 16) {
                if (ticks % 10 == 0) {
                    getNavigation().moveTo(target, 0.85);
                }
            } else {
                getNavigation().stop();
            }
        }

        @Override
        public void stop() {
            target = null;
            cooldown = 600 + getRandom().nextInt(900);
            getNavigation().stop();
        }
    }

    /** 0.52.0, Level 11 only: a passer-by with somewhere to be: walks from one spot of the sidewalk to another. */
    final class SidewalkGoal extends Goal {
        SidewalkGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getRandom().nextInt(20) == 0 && de.officerooms.city.CityEvents.calm(level(), blockPosition());
        }

        @Override
        public void start() {
            for (int t = 0; t < 20; t++) {
                boolean alongX = getRandom().nextBoolean();
                int d = (8 + getRandom().nextInt(16)) * (getRandom().nextBoolean() ? 1 : -1);
                int x = getBlockX() + (alongX ? d : getRandom().nextInt(5) - 2);
                int z = getBlockZ() + (alongX ? getRandom().nextInt(5) - 2 : d);
                if (de.officerooms.city.CityPlan.sidewalk(x, z)) {
                    getNavigation().moveTo(x + 0.5, getY(), z + 0.5, 0.95);
                    return;
                }
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && de.officerooms.city.CityEvents.calm(level(), blockPosition());
        }
    }

    /** 0.52.0, Level 11 only: once the 11 Effect is broken they stop, stare, and then all come at you. */
    final class CityMobGoal extends Goal {
        private Player target;
        private int stare;
        private int hit;

        CityMobGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!de.officerooms.city.CityEvents.broken(level(), blockPosition())) {
                return false;
            }
            target = level().getNearestPlayer(getX(), getY(), getZ(), 48, e -> e instanceof Player p && !p.isCreative() && !p.isSpectator() && p.isAlive());
            return target != null;
        }

        @Override
        public void start() {
            stare = 50 + getRandom().nextInt(30);
            getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && !target.isCreative() && distanceToSqr(target) < 64 * 64
                    && de.officerooms.city.CityEvents.broken(level(), blockPosition());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(target, 60F, 60F);
            if (stare > 0) {
                stare--;
                return;
            }
            if (tickCount % 8 == 0) {
                getNavigation().moveTo(target, 1.35);
            }
            if (hit > 0) {
                hit--;
            } else if (distanceToSqr(target) < 3.2) {
                hit = 25;
                swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                doHurtTarget(target);
            }
        }

        @Override
        public void stop() {
            target = null;
            getNavigation().stop();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "move", 5, s -> {
            if (isInWater() && s.isMoving()) {
                return s.setAndContinue(SWIM);
            }
            return s.setAndContinue(s.isMoving() ? WALK : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
