package de.officerooms.item;

import de.officerooms.core.OfficeRoomsIds;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 1.21.1: armour materials are registry entries. Multidimensional (about 20 % above netherite) and the hazard headgear. */
public final class ModArmorMaterials {

    private ModArmorMaterials() {
    }

    public static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, OfficeRoomsIds.MOD_ID);

    private static EnumMap<ArmorItem.Type, Integer> defense(int helmet, int chest, int legs, int boots) {
        EnumMap<ArmorItem.Type, Integer> m = new EnumMap<>(ArmorItem.Type.class);
        m.put(ArmorItem.Type.HELMET, helmet);
        m.put(ArmorItem.Type.CHESTPLATE, chest);
        m.put(ArmorItem.Type.LEGGINGS, legs);
        m.put(ArmorItem.Type.BOOTS, boots);
        m.put(ArmorItem.Type.BODY, chest);
        return m;
    }

    public static final Holder<ArmorMaterial> MULTIDIMENSIONAL = MATERIALS.register("multidimensional", () -> new ArmorMaterial(defense(4, 9, 7, 4), 18,
            SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(ModItems.GLITCHED_INGOT.get()),
            List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "multidimensional"))), 3.6F, 0.12F));

    static Holder<ArmorMaterial> headgear(String name) {
        return MATERIALS.register(name, () -> new ArmorMaterial(defense(1, 1, 1, 1), 8, SoundEvents.ARMOR_EQUIP_LEATHER, () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, name))), 0F, 0F));
    }

    public static final Holder<ArmorMaterial> GAS_MASK = headgear("gas_mask");
    public static final Holder<ArmorMaterial> NIGHT_VISION_GOGGLES = headgear("night_vision_goggles");
    public static final Holder<ArmorMaterial> HAZARD_VISOR = headgear("hazard_visor");

    public static void register(IEventBus bus) {
        MATERIALS.register(bus);
    }
}
