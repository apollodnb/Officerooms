package de.officerooms.core;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** 1.21.1: the mod's own item data lives in the custom_data component (was the item NBT tag in 1.20.1). */
public final class StackData {

    private StackData() {
    }

    /** A copy of the stack's data (empty if none). */
    public static CompoundTag get(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    public static boolean has(ItemStack s) {
        return s.has(DataComponents.CUSTOM_DATA);
    }

    public static void edit(ItemStack s, Consumer<CompoundTag> f) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, f);
    }
}
