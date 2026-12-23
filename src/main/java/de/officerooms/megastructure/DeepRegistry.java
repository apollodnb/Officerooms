package de.officerooms.megastructure;

import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.entity.Faceling;
import de.officerooms.entity.ModEntities;
import de.officerooms.item.ModItems;
import de.officerooms.item.RebreatherItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.51.0: the Facelings, the Rebreather and the Faceling spawn egg. */
public final class DeepRegistry {

    public static final DeferredHolder<EntityType<?>, EntityType<Faceling>> FACELING = ModEntities.ENTITIES.register("faceling",
            () -> EntityType.Builder.of(Faceling::new, MobCategory.CREATURE).sized(0.6F, 1.9F).clientTrackingRange(10)
                    .build(OfficeRoomsIds.MOD_ID + ":faceling"));
    public static final DeferredHolder<Item, Item> FACELING_EGG = ModItems.ITEMS.register("faceling_spawn_egg",
            () -> new DeferredSpawnEggItem(FACELING, 0xD8CFC4, 0x3E4A48, new Item.Properties()));
    public static final DeferredHolder<Item, Item> REBREATHER = ModItems.ITEMS.register("rebreather",
            () -> new RebreatherItem(new Item.Properties().rarity(Rarity.RARE)));

    private DeepRegistry() {
    }

    public static void init(IEventBus modBus) {
        DeepBlocks.init();
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(FACELING.get(), Faceling.createAttributes().build()));
        DeepEndEvents.register();
        MannequinEvents.register();                                           // 0.56.0
    }
}
