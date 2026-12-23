package de.officerooms.client;

import de.officerooms.megastructure.DeepEndEvents;
import net.minecraft.client.Minecraft;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * 0.51.0: the Poolrooms are bright. While the player stands in the Poolrooms biome, the light of the whole view is
 * lifted to a soft, sunny base level and the haze turns cream; it fades back over about two seconds when you leave
 * (the offices and the Deep End stay as dark as before).
 */
public final class PoolLight {

    /** 0 = normal office darkness, 1 = full Poolrooms light. */
    public static volatile float amount;
    /** 0.52.0: like {@link #amount} for the haze, but 0 in the zones without lamps. */
    public static volatile float haze;
    /** 0 = elsewhere, 1 = in the Deep End (darker, greener, closer haze). */
    public static volatile float deep;
    /** 0.54.0: 1 = in the grand hotel: lamps reach further and are yellower, places without lamps stay dark. */
    public static volatile float hotel;
    /** 0.57.0: 1 = in the hotel or the cinema: as bright as the offices, only a little warmer. */
    public static volatile float house;
    /** 0.56.0: 0 = lamp yellow (hotel, cinema), 1 = the cold tubes of the mall. */
    public static volatile float white;

    private PoolLight() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.RenderHandEvent e) -> {
            if (CameraScreen.active()) {                                      // 0.56.0: a camera has no hands
                e.setCanceled(true);
            }
        });
        MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, e -> {
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            boolean bright = mc.level != null && mc.player != null && mc.level.getBiome(mc.player.blockPosition()).is(DeepEndEvents.POOL_BIOME);
            boolean in = bright || mc.level != null && mc.player != null && mc.level.getBiome(mc.player.blockPosition()).is(DeepEndEvents.POOL_DARK_BIOME);
            haze += ((bright ? 1F : 0F) - haze) * 0.06F;
            if (Math.abs((bright ? 1F : 0F) - haze) < 0.002F) {
                haze = bright ? 1F : 0F;
            }
            float target = in ? 1F : 0F;
            amount += (target - amount) * 0.06F;
            if (Math.abs(target - amount) < 0.002F) {
                amount = target;
            }
            boolean g = mc.level != null && mc.player != null && mc.level.getBiome(mc.player.blockPosition()).is(DeepEndEvents.HOTEL_BIOME)
                    || mc.level != null && mc.player != null && mc.level.getBiome(mc.player.blockPosition()).is(DeepEndEvents.CINEMA_BIOME);
            boolean ml = mc.level != null && mc.player != null && mc.level.getBiome(mc.player.blockPosition()).is(DeepEndEvents.MALL_BIOME);
            house += ((g ? 1F : 0F) - house) * 0.06F;
            if (Math.abs((g ? 1F : 0F) - house) < 0.002F) {
                house = g ? 1F : 0F;
            }
            g |= ml;
            if (g) {
                white += ((ml ? 1F : 0F) - white) * 0.06F;
            }
            hotel += ((g ? 1F : 0F) - hotel) * 0.06F;
            if (Math.abs((g ? 1F : 0F) - hotel) < 0.002F) {
                hotel = g ? 1F : 0F;
            }
            boolean d = mc.level != null && mc.player != null && mc.level.getBiome(mc.player.blockPosition()).is(DeepEndEvents.BIOME);
            deep += ((d ? 1F : 0F) - deep) * 0.06F;
            if (Math.abs((d ? 1F : 0F) - deep) < 0.002F) {
                deep = d ? 1F : 0F;
            }
        });
    }
}
