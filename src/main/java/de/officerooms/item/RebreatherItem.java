package de.officerooms.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * 0.51.0: the Rebreather, rare loot of the Deep End. Held in either hand under water it lets you breathe; every second
 * of use wears it a little (about five minutes in all). Repairable on an anvil with an iron ingot.
 */
public class RebreatherItem extends Item {

    public RebreatherItem(Properties p) {
        super(p.durability(300));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
        if (level.isClientSide || !(e instanceof Player p) || p.tickCount % 20 != 0) {
            return;
        }
        if ((p.getMainHandItem() != stack && p.getOffhandItem() != stack) || !p.isEyeInFluid(FluidTags.WATER)) {
            return;
        }
        p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, false, false, true));
        if (!p.getAbilities().instabuild) {
            stack.hurtAndBreak(1, p, p.getMainHandItem() == stack ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack s, ItemStack repair) {
        return repair.is(net.minecraft.world.item.Items.IRON_INGOT);
    }

    @Override
    public void appendHoverText(ItemStack s, Item.TooltipContext l, List<Component> tip, TooltipFlag f) {
        tip.add(Component.literal("Hold it in either hand to breathe under water.").withStyle(ChatFormatting.GRAY));
        tip.add(Component.literal("Somebody brought it down here on purpose.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
