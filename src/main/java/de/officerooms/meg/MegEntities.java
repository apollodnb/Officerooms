package de.officerooms.meg;

import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.entity.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;

/** 0.50.0: the two residents of the M.E.G. base. */
public final class MegEntities {

    public static final RegistryObject<EntityType<MegDog>> DOG = ModEntities.ENTITIES.register("meg_dog",
            () -> EntityType.Builder.of(MegDog::new, MobCategory.CREATURE).sized(0.6F, 0.8F).clientTrackingRange(10)
                    .build(OfficeRoomsIds.MOD_ID + ":meg_dog"));
    public static final RegistryObject<EntityType<MegQuartermaster>> QUARTERMASTER = ModEntities.ENTITIES.register("meg_quartermaster",
            () -> EntityType.Builder.of(MegQuartermaster::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10)
                    .build(OfficeRoomsIds.MOD_ID + ":meg_quartermaster"));

    private MegEntities() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(MegEntities::onAttributes);
    }

    private static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(DOG.get(), MegDog.createAttributes().build());
        e.put(QUARTERMASTER.get(), MegQuartermaster.createAttributes().build());
    }
}
