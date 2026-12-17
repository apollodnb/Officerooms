package de.officerooms.entity;

import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;
import java.util.UUID;

/**
 * 0.45.0: The Skinstealer. From afar it looks like another player: a default skin, a name above its head, it waves and
 * walks over. When someone comes close (or hits it) it tears the skin open and steps out: a tall, eyeless, grey thing with
 * a split jaw, long claws and scraps of the stolen skin still hanging off it. Very high damage, dies as easily as a Hound.
 *
 * <p>States (synced): {@link #DISGUISED} → {@link #TRANSFORM} ({@link #TRANSFORM_TICKS} ticks, frozen) → {@link #REVEALED}.
 * A revealed Skinstealer that has lost its prey for 40 s puts a skin back on.</p>
 */
public class Skinstealer extends Monster implements software.bernie.geckolib.animatable.GeoEntity {

    public static final int DISGUISED = 0;
    public static final int TRANSFORM = 1;
    public static final int REVEALED = 2;
    public static final int TRANSFORM_TICKS = 30;
    /** Tick of the transformation at which the renderer switches from the stolen skin to the creature. */
    public static final int SHED_TICK = 18;

    /** Invented player names, shown above the head while disguised. */
    public static final String[] NAMES = {
            "Kevin_2009", "xXShadowXx", "lukas_mc", "Mia_Builds", "Tobi_HD", "DerBauer", "nightcrawler77", "Jonas_ttv",
            "sophieee", "Pixel_Paul", "Max2011", "Lea_Gaming", "FinnTheMiner", "ItzJustJake", "craftyclara", "Ben_Official",
            "Emma_xo", "redstone_rick", "Noah1234", "OfficeWorker", "Steve", "lostplayer", "helpme", "Liam_YT",
            "dark_matter_", "Hannah_owo", "Felix_PvP", "minermike", "Jana_lol", "Elias_x", "notabot", "Luca_2012",
            "theo_builds", "Nele_", "kai_the_great", "anna.sky", "bruh_moment", "Timo_09", "pepe_lol", "Marie"};

    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(Skinstealer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TICKS = SynchedEntityData.defineId(Skinstealer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_NAME = SynchedEntityData.defineId(Skinstealer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WAVE = SynchedEntityData.defineId(Skinstealer.class, EntityDataSerializers.INT);
    private static final UUID SPEED_ID = UUID.fromString("5f0c1d2e-7a41-4c35-9a0e-0ff1ce000045");

    private static final EntityDimensions DISGUISE_SIZE = EntityDimensions.scalable(0.6F, 1.8F);
    private static final EntityDimensions CREATURE_SIZE = EntityDimensions.scalable(0.7F, 2.4F);

    private final software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache geoCache =
            software.bernie.geckolib.util.GeckoLibUtil.createInstanceCache(this);

    private int lostTicks;
    private int nextWave = 40;

    public Skinstealer(EntityType<? extends Skinstealer> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    public void registerControllers(software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar controllers) {
        GeoAnims.register(this, controllers, 0.03, "reveal", "attack");
    }

    @Override
    public software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_STATE, DISGUISED);
        entityData.define(DATA_TICKS, 0);
        entityData.define(DATA_NAME, 0);
        entityData.define(DATA_WAVE, 0);
    }

    public int state() {
        return entityData.get(DATA_STATE);
    }

    public boolean disguised() {
        return state() == DISGUISED;
    }

    public boolean revealed() {
        return state() == REVEALED;
    }

    /** Ticks since the transformation began (only meaningful in {@link #TRANSFORM}). */
    public int transformTicks() {
        return entityData.get(DATA_TICKS);
    }

    /** Remaining ticks of the current wave (0 = not waving). */
    public int waveTicks() {
        return entityData.get(DATA_WAVE);
    }

    public String fakeName() {
        int i = entityData.get(DATA_NAME);
        return NAMES[Math.floorMod(i, NAMES.length)];
    }

    @Override
    public Component getName() {
        if (state() != REVEALED && !hasCustomName()) {
            return Component.literal(fakeName());
        }
        return super.getName();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return state() == REVEALED ? CREATURE_SIZE : DISGUISE_SIZE;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return size.height * 0.9F;
    }

    void applyConfig() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(OfficeRoomsConfig.HOUND_HEALTH.get());       // "dies as easily as a Hound"
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(OfficeRoomsConfig.SKINSTEALER_DAMAGE.get());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        applyConfig();
        setHealth(getMaxHealth());
        entityData.set(DATA_NAME, random.nextInt(NAMES.length));
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SkinState", state() == TRANSFORM ? REVEALED : state());
        tag.putInt("SkinName", entityData.get(DATA_NAME));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        applyConfig();
        entityData.set(DATA_STATE, tag.getInt("SkinState"));
        entityData.set(DATA_NAME, tag.getInt("SkinName"));
        updateSpeed();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new FrozenGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.45, true) {
            @Override
            public boolean canUse() {
                return revealed() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return revealed() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(4, new ApproachGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    private void updateSpeed() {
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(SPEED_ID);
        if (state() == REVEALED) {
            speed.addTransientModifier(new AttributeModifier(SPEED_ID, "skinstealer hunt", 0.5, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static boolean prey(Player p) {
        return p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    /** Starts the transformation (server). */
    public void shed(LivingEntity cause) {
        if (state() != DISGUISED) {
            return;
        }
        entityData.set(DATA_STATE, TRANSFORM);
        entityData.set(DATA_TICKS, 0);
        entityData.set(DATA_WAVE, 0);
        getNavigation().stop();
        if (cause != null) {
            setTarget(cause);
        }
        playSound(ModSounds.SKINSTEALER_REVEAL.get(), 2.0F, 1.0F);
    }

    private void putSkinOn() {
        entityData.set(DATA_STATE, DISGUISED);
        entityData.set(DATA_NAME, random.nextInt(NAMES.length));
        setTarget(null);
        setAggressive(false);
        updateSpeed();
        lostTicks = 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (revealed() && isAggressive()) {
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () ->
                        de.officerooms.client.MobLoops.hunting(this, ModSounds.SKINSTEALER_HUNT_LOOP.get(), s -> s.revealed() && s.isAggressive()));
            }
            return;
        }
        int st = state();
        if (st == DISGUISED) {
            if (waveTicks() > 0) {
                entityData.set(DATA_WAVE, waveTicks() - 1);
            }
            Player near = level().getNearestPlayer(this, OfficeRoomsConfig.SKINSTEALER_REVEAL_DISTANCE.get());
            if (near != null && prey(near) && hasLineOfSight(near)) {
                shed(near);
            }
        } else if (st == TRANSFORM) {
            int t = transformTicks() + 1;
            entityData.set(DATA_TICKS, t);
            getNavigation().stop();
            if (getTarget() != null) {
                getLookControl().setLookAt(getTarget(), 30.0F, 30.0F);
            }
            if (level() instanceof ServerLevel sl) {
                if (t % 2 == 0) {
                    sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, t < SHED_TICK ? Blocks.PINK_TERRACOTTA.defaultBlockState()
                                    : Blocks.NETHER_WART_BLOCK.defaultBlockState()),
                            getX(), getY() + 1.2, getZ(), 6, 0.3, 0.5, 0.3, 0.1);
                }
                if (t == SHED_TICK) {
                    sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY() + 1.4, getZ(), 12, 0.4, 0.6, 0.4, 0.2);
                    playSound(ModSounds.FLAYED_TEAR.get(), 2.0F, 0.8F);
                }
            }
            if (t == SHED_TICK) {
                triggerAnim("move", "reveal");                         // still frozen; the renderer already shows the creature
            }
            if (t >= TRANSFORM_TICKS) {
                entityData.set(DATA_STATE, REVEALED);
                updateSpeed();
                if (getTarget() == null) {
                    Player p = level().getNearestPlayer(this, 24);
                    if (p != null && prey(p)) {
                        setTarget(p);
                    }
                }
            }
        } else {
            LivingEntity t = getTarget();
            if (t == null || !t.isAlive() || t instanceof Player p && !prey(p)) {
                setTarget(null);
                Player p = level().getNearestPlayer(this, 20);
                if (p != null && prey(p) && hasLineOfSight(p)) {
                    setTarget(p);
                    lostTicks = 0;
                } else if (++lostTicks > 800) {
                    putSkinOn();
                }
            } else {
                lostTicks = 0;
            }
        }
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (state() == DISGUISED && target != null) {
            return;                                                    // it never attacks while it wears a skin
        }
        super.setTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !level().isClientSide && state() == DISGUISED && isAlive()) {
            shed(source.getEntity() instanceof LivingEntity le ? le : null);
        }
        return r;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!revealed()) {
            return false;
        }
        triggerAnim("move", "attack");
        playSound(ModSounds.FLAYED_TEAR.get(), 1.0F, 1.2F + random.nextFloat() * 0.2F);
        return super.doHurtTarget(target);
    }

    @Override
    public boolean isAggressive() {
        return revealed() && super.isAggressive();
    }

    /** Stands still while the skin comes off. */
    private final class FrozenGoal extends Goal {
        FrozenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return state() == TRANSFORM;
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }

    /**
     * Disguised: walks towards the nearest player it can see, like someone who wants to say hello. Every now and then it
     * stops, faces the player and waves.
     */
    private final class ApproachGoal extends Goal {
        private Player prey;
        private int repath;

        ApproachGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private Player find() {
            Player p = level().getNearestPlayer(Skinstealer.this, 48);
            return p != null && prey(p) && hasLineOfSight(p) ? p : null;
        }

        @Override
        public boolean canUse() {
            if (state() != DISGUISED) {
                return false;
            }
            prey = find();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return state() == DISGUISED && prey != null && prey(prey) && distanceToSqr(prey) < 56 * 56;
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(prey, 20.0F, 20.0F);
            double d = Math.sqrt(distanceToSqr(prey));
            if (waveTicks() > 0) {
                getNavigation().stop();
                return;
            }
            if (--nextWave <= 0 && d > 9 && d < 30 && hasLineOfSight(prey)) {
                entityData.set(DATA_WAVE, 50);
                nextWave = 160 + random.nextInt(160);
                getNavigation().stop();
                return;
            }
            if (--repath <= 0) {
                repath = 10;
                getNavigation().moveTo(prey, 0.75);
            }
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return revealed() ? ModSounds.SKINSTEALER_AMBIENT.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return state() == DISGUISED ? SoundEvents.PLAYER_HURT : ModSounds.SKINSTEALER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.SKINSTEALER_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (state() == DISGUISED) {
            super.playStepSound(pos, state);
        } else {
            playSound(ModSounds.GAUNT_STEP.get(), 0.35F, 0.7F);
        }
    }

    @Override
    public boolean removeWhenFarAway(double distSq) {
        return true;
    }
}
