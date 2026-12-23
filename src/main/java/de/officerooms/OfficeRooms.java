package de.officerooms;

import de.officerooms.command.OfficeRoomsCommands;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.dimension.OfficeRoomsDimension;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Einstiegspunkt des Mods Office Rooms.
 *
 * <p>Dimension, Dimensionstyp und Biom kommen aus den Datapack-Registries
 * ({@code data/office_rooms/...}). Seit 0.1.0 verweist die Dimension auf den eigenen
 * Chunk-Generator {@code office_rooms:office_rooms}, der die prozedurale Büroarchitektur erzeugt.
 * Diese Klasse verbindet nur die Module mit den Event-Bussen.</p>
 */
@Mod(OfficeRoomsIds.MOD_ID)
public final class OfficeRooms {

    public static final Logger LOGGER = LoggerFactory.getLogger(OfficeRoomsIds.MOD_NAME);

    public OfficeRooms() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Module registrieren: Chunk-Generator-Codec (Mod-Bus) und Befehle (Forge-Bus).
        OfficeRoomsDimension.register(modEventBus);
        OfficeRoomsCommands.register();
        de.officerooms.core.ModSounds.register(modEventBus);
        de.officerooms.block.ModBlocks.register(modEventBus);
        de.officerooms.item.UndersideItems.init();
        de.officerooms.outpost.OutpostBlocks.init();
        de.officerooms.level0.Level0Blocks.init();
        de.officerooms.megastructure.CinemaBlocks.init();
        de.officerooms.megastructure.MallBlocks.init();
        de.officerooms.megastructure.LightsOutBlocks.init();              // 0.45.0
        de.officerooms.megastructure.HomeBlocks.init();                   // 0.46.0
        de.officerooms.block.RoomKit.init();                              // 0.46.0
        de.officerooms.block.OfficeDetails.init();                        // 0.57.0
        de.officerooms.block.Atmos.init();                                // 0.47.0
        de.officerooms.block.Vertical.init();                             // 0.49.0
        de.officerooms.megastructure.DeepRegistry.init(modEventBus);      // 0.51.0
        de.officerooms.item.ArtifactRecipes.register(modEventBus);
        de.officerooms.megastructure.GrandBlocks.init();
        de.officerooms.megastructure.CinePalaceBlocks.init();
        de.officerooms.megastructure.GalleriaBlocks.init();                // 0.56.0                  // 0.54.0
        de.officerooms.city.CityBlocks.init();                            // 0.52.0
        de.officerooms.city.CityEvents.register();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            de.officerooms.city.CityClient.init(modEventBus);
        }
        de.officerooms.meg.MegBlocks.init();                              // 0.50.0
        de.officerooms.meg.MegItems.init();
        de.officerooms.meg.MegSounds.init();
        de.officerooms.meg.MegEntities.init(modEventBus);
        de.officerooms.meg.MegEvents.register();
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            de.officerooms.meg.MegClient.init(modEventBus);
        }
        de.officerooms.megastructure.LightsOutEvents.register();
        de.officerooms.block.OfficeFurniture.init();
        de.officerooms.worldgen.ContentVersion.register();
        de.officerooms.megastructure.PoolBlocks.init();
        de.officerooms.block.RoomDecorBlocks.init();
        de.officerooms.block.CuriosityBlocks.init();
        de.officerooms.sea.ShipBlocks.init();
        de.officerooms.item.ModItems.register(modEventBus);
        de.officerooms.research.ModMenus.register(modEventBus);
        de.officerooms.research.ResearchUpgrades.register();
        de.officerooms.hazard.HazardNet.register();
        de.officerooms.hazard.HazardEvents.register();
        de.officerooms.underside.UndersideEvents.register();
        de.officerooms.outpost.OutpostPlacer.register();
        de.officerooms.level0.Level0Events.register();
        de.officerooms.hazard.BlackoutEvents.register();
        de.officerooms.loot.ModLoot.register(modEventBus);
        de.officerooms.entity.ModEntities.register(modEventBus);
        de.officerooms.worldgen.shrine.ShrineStructures.register(modEventBus);
        de.officerooms.entity.NoiseSystem.register();
        de.officerooms.entity.MobSpawner.register();
        de.officerooms.entity.TickThrottle.register();
        de.officerooms.world.Atmosphere.register();
        de.officerooms.world.Elevators.register();
        de.officerooms.world.ElevatorRides.register();
        de.officerooms.world.NoPeace.register();
        de.officerooms.world.Liminal.register();                            // 0.49.0                            // 0.47.1
        de.officerooms.world.SlideTravel.register();
        de.officerooms.sea.SeaEvents.register();
        de.officerooms.world.OfficeSleep.register();
        de.officerooms.world.ToolEffects.register();
        de.officerooms.item.TotemOfMercyItem.register();
        de.officerooms.entity.ObserverDirector.register();
        de.officerooms.entity.DeathmothDirector.register();
        de.officerooms.quest.Milestones.register();
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON,
                de.officerooms.core.OfficeRoomsConfig.COMMON_SPEC);
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT,
                de.officerooms.core.OfficeRoomsConfig.CLIENT_SPEC);
        de.officerooms.worldgen.FurnishingTicker.register();
        de.officerooms.block.PortalIgnition.register();

        modEventBus.addListener(this::onCommonSetup);
        // 0.6.2: neue Spawn-Balance einmalig in bestehende Config-Dateien übernehmen
        modEventBus.addListener((net.minecraftforge.fml.event.config.ModConfigEvent.Loading e) -> {
            if (e.getConfig().getSpec() == de.officerooms.core.OfficeRoomsConfig.COMMON_SPEC) {
                de.officerooms.core.OfficeRoomsConfig.applyBalance();
                de.officerooms.core.OfficeRoomsConfig.applyCurio();
            }
        });

        LOGGER.info("{} {} is loading.", OfficeRoomsIds.MOD_NAME, OfficeRoomsIds.version());
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Office-Rooms-Dimension: {} (Dimensionstyp {}, Bauhoehe Y {} bis {}).",
                OfficeRoomsDimension.DIMENSION_ID,
                OfficeRoomsDimension.DIMENSION_TYPE_ID,
                OfficeRoomsDimension.MIN_Y,
                OfficeRoomsDimension.MAX_BUILD_Y);
        // OfficeCraft-Formcaches einmalig auf dem Haupt-Thread füllen (Thread-Sicherheitsfehler im Mod umgehen)
        event.enqueueWork(de.officerooms.compat.OfficeCraftCompat::warmUpCaches);
        event.enqueueWork(de.officerooms.item.MultidimensionalTier::register);
        de.officerooms.quest.QuestInstaller.install();   // 0.40.0: before any server loads its quest book
    }
}
