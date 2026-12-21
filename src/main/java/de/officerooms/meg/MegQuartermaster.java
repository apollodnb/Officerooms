package de.officerooms.meg;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 0.50.0: the M.E.G. quartermaster. Moves to another room of the base every day and trades supplies, gear and a few
 * rare things for Old Coins. Cannot be hurt.
 */
public class MegQuartermaster extends AbstractVillager implements GeoEntity {

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation OFFER = RawAnimation.begin().thenLoop("offer");

    /** {item, count, coins, uses}. */
    private static final Object[][] STOCK = {
            {"almond_water", 3, 2, 16}, {"bandage", 4, 2, 16}, {"glowstick", 6, 1, 16}, {"portable_battery", 2, 2, 12},
            {"gas_filter", 2, 3, 8}, {"emergency_flare", 3, 3, 8}, {"meg_club_sandwich", 2, 2, 12},
            {"industrial_flashlight", 1, 8, 3}, {"gas_mask", 1, 10, 2}, {"night_vision_goggles", 1, 14, 2}, {"wayfinder", 1, 12, 2},
            {"chalk", 8, 1, 8}, {"level_1_access_card", 1, 6, 3}, {"level_2_access_card", 1, 14, 2}, {"level_3_access_card", 1, 28, 1},
            {"temporal_watch", 1, 32, 1}, {"anomaly_detector", 1, 20, 1}};

    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> OFFERING =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MegQuartermaster.class, net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OFFERING, false);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (entityData.get(OFFERING) != isTrading()) {
            entityData.set(OFFERING, isTrading());
        }
    }

    public MegQuartermaster(EntityType<? extends MegQuartermaster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    private static Item item(String id) {
        Item i = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("office_rooms", id));
        return i == null ? Items.AIR : i;
    }

    @Override
    protected void updateTrades() {
        MerchantOffers o = getOffers();
        Item coin = item("office_coin");
        for (Object[] s : STOCK) {
            Item it = item((String) s[0]);
            if (it == Items.AIR) {
                continue;
            }
            int coins = (Integer) s[2];
            net.minecraft.world.item.trading.ItemCost cost = new net.minecraft.world.item.trading.ItemCost(coin, Math.min(64, coins));
            java.util.Optional<net.minecraft.world.item.trading.ItemCost> extra = coins > 64
                    ? java.util.Optional.of(new net.minecraft.world.item.trading.ItemCost(coin, coins - 64)) : java.util.Optional.empty();
            o.add(new MerchantOffer(cost, extra, new ItemStack(it, (Integer) s[1]), (Integer) s[3], 0, 0F));
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide) {
            if (getOffers().isEmpty()) {
                return InteractionResult.CONSUME;
            }
            setTradingPlayer(player);
            openTradingScreen(player, Component.literal("M.E.G. Quartermaster"), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean ok) {
        return ok ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.UI_STONECUTTER_TAKE_RESULT;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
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
    public boolean isPushable() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new AnimationController<>(this, "move", 5, s -> {
            if (entityData.get(OFFERING)) {
                return s.setAndContinue(OFFER);
            }
            return s.setAndContinue(s.isMoving() ? WALK : IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
