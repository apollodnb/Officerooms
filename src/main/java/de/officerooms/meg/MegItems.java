package de.officerooms.meg;

import de.officerooms.item.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.50.0: the M.E.G. keycard, and what the coffee machine makes. */
public final class MegItems {

    private MegItems() {
    }

    public static void init() {
    }

    public static final DeferredHolder<Item, Item> KEYCARD = ModItems.ITEMS.register("meg_keycard", () -> new Card(new Item.Properties().stacksTo(1)
            .rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredHolder<Item, Item> ESPRESSO = ModItems.ITEMS.register("meg_espresso", () -> new Drink(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 300, 0), 1F)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 20 * 300, 0), 1F).build())));
    public static final DeferredHolder<Item, Item> SANDWICH = ModItems.ITEMS.register("meg_club_sandwich", () -> new Item(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.9F)
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 20 * 120, 1), 1F).build())));

    public static class Card extends Item {
        public Card(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, Item.TooltipContext level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.literal("M.E.G. clearance").withStyle(ChatFormatting.AQUA));
            tip.add(Component.literal("Hold it when you call an elevator: it goes to the top floor.").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("Opens the base's doors and claims one corner office.").withStyle(ChatFormatting.GRAY));
        }
    }

    public static class Drink extends Item {
        public Drink(Properties p) {
            super(p);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack s) {
            return UseAnim.DRINK;
        }
    }
}
