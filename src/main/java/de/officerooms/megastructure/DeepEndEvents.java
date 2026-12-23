package de.officerooms.megastructure;

import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.item.HazardHeadgear;
import de.officerooms.quest.Milestones;
import de.officerooms.room.OfficePlanner;
import de.officerooms.core.ModSounds;
import de.officerooms.worldgen.OfficeChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 0.51.0: what the Deep End does to you. After two minutes the stale air starts to poison you lightly (a gas mask with
 * a filter keeps it out). Climbing out by the spiral staircase counts as a way out (quest). Also holds the biome
 * that tints its water and its sounds.
 */
public final class DeepEndEvents {

    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "deep_end"));
    /** 0.51.0: the Poolrooms get their own biome too: turquoise water, and the client lifts the light there. */
    public static final ResourceKey<Biome> POOL_BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "poolrooms"));
    /** Looked up when the server starts (generation threads read them). */
    public static volatile Holder<Biome> biome;
    public static volatile Holder<Biome> poolBiome;
    /** 0.52.0: the zones of the Poolrooms without lamps (dark sea, enfilade, the corner of the well): no cream haze. */
    public static final ResourceKey<Biome> POOL_DARK_BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "poolrooms_dark"));
    public static volatile Holder<Biome> poolDarkBiome;
    /** 0.54.0: the grand hotel: warm, weak light. */
    public static final ResourceKey<Biome> HOTEL_BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "grand_hotel"));
    public static volatile Holder<Biome> hotelBiome;
    /** 0.55.0: the picture palace, with the same kind of light. */
    public static final ResourceKey<Biome> CINEMA_BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "grand_cinema"));
    public static volatile Holder<Biome> cinemaBiome;
    /** 0.56.0: the mall: the same curve, but whiter. */
    public static final ResourceKey<Biome> MALL_BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "dead_mall"));
    public static volatile Holder<Biome> mallBiome;

    public static final DeferredHolder<SoundEvent, SoundEvent> FACELING = reg("deep.faceling");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = reg("deep.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRIP = reg("deep.drip");

    private static final String KEY = "office_rooms_deep";
    private static final int STALE = 120;                                     // seconds until the air gets to you

    private DeepEndEvents() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return ModSounds.SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, name)));
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> {
            var reg = e.getServer().registryAccess().registryOrThrow(Registries.BIOME);
            biome = reg.getHolder(BIOME).orElse(null);
            poolBiome = reg.getHolder(POOL_BIOME).orElse(null);
            poolDarkBiome = reg.getHolder(POOL_DARK_BIOME).orElse(null);
            hotelBiome = reg.getHolder(HOTEL_BIOME).orElse(null);
            cinemaBiome = reg.getHolder(CINEMA_BIOME).orElse(null);
            mallBiome = reg.getHolder(MALL_BIOME).orElse(null);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> {
            biome = null;
            poolBiome = null;
            poolDarkBiome = null;
            hotelBiome = null;
            cinemaBiome = null;
            mallBiome = null;
        });
        NeoForge.EVENT_BUS.addListener(DeepEndEvents::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.level().getGameTime() % 20 != 3
                || p.level().dimension() != OfficeRoomsDimension.LEVEL_KEY || p.isSpectator()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        if (!(level.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen)) {
            return;
        }
        OfficePlanner pl = gen.sampler(level.getChunkSource().randomState(), level).planner();
        CompoundTag data = p.getPersistentData();
        DeepEnd.Site s = pl.pools.deepAt(p.getBlockX(), p.getBlockY(), p.getBlockZ());
        if (s == null) {
            if (data.getInt(KEY) > 0) {
                // just came up: by the spiral staircase into the drained pool?
                Poolrooms.Site ps = pl.pools.site(pl.regionOf(p.getBlockX()), pl.regionOf(p.getBlockZ()));
                if (ps != null && ps.deep != null && ps.inBand(p.getBlockY())) {
                    int lx = p.getBlockX() - ps.rx * pl.regionBlocks;
                    int lz = p.getBlockZ() - ps.rz * pl.regionBlocks;
                    if (Math.abs(lx - ps.exitX) <= 3 && Math.abs(lz - ps.exitZ) <= 3) {
                        Milestones.grant(p, "deep_end_exit");
                    }
                }
                data.putInt(KEY, 0);
            }
            return;
        }
        int t = data.getInt(KEY) + 1;
        data.putInt(KEY, t);
        if (t == STALE) {
            p.displayClientMessage(Component.literal("The air down here is stale. Your throat starts to burn.").withStyle(ChatFormatting.DARK_GREEN), true);
        }
        if (t >= STALE && t % 4 == 0) {
            ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
            if (head.getItem() instanceof HazardHeadgear h && h.gasMask && HazardHeadgear.filter(head) > 0) {
                HazardHeadgear.useFilter(head);
            } else if (!p.isCreative()) {
                p.addEffect(new MobEffectInstance(MobEffects.POISON, 90, 0, false, true, true));
            }
        }
    }
}
