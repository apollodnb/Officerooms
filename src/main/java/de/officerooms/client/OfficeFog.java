package de.officerooms.client;

import de.officerooms.dimension.OfficeRoomsDimension;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * 0.49.0: a light haze in the Office Rooms: long halls and atria fade into a dim, dusty grey in the distance. It only
 * moves where the fog starts (no extra rendering). Hazard zones and the sea keep their own fog.
 */
public final class OfficeFog {

    private OfficeFog() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, OfficeFog::onFog);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW, OfficeFog::onColor);
    }

    private static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == OfficeRoomsDimension.LEVEL_KEY;
    }

    private static void onFog(ViewportEvent.RenderFog e) {
        if (e.isCanceled() || !here()) {
            return;
        }
        float far = e.getFarPlaneDistance();
        float a = PoolLight.haze;                                    // 0.51.0: the Poolrooms: a clear, bright view
        float d = PoolLight.deep;                                      // 0.51.0: the Deep End: murk close by
        float near = 0.3F + 0.45F * a - 0.25F * d;
        e.setNearPlaneDistance(far * near);
        e.setFarPlaneDistance(far * (0.97F - 0.45F * d));
        e.setCanceled(true);
    }

    private static void onColor(ViewportEvent.ComputeFogColor e) {
        if (!here() || HazardClientFx.cameraInside(Minecraft.getInstance())) {
            return;
        }
        float dim = de.officerooms.hazard.BlackoutState.dim;
        float a = PoolLight.haze;
        float d = PoolLight.deep;
        float r = 0.20F + (0.86F - 0.20F) * a + (0.04F - 0.20F) * d;
        float g = 0.19F + (0.85F - 0.19F) * a + (0.08F - 0.19F) * d;
        float b = 0.16F + (0.76F - 0.16F) * a + (0.07F - 0.16F) * d;
        float h = PoolLight.hotel;                                      // 0.54.0: brown dusk at the end of the corridors
        float wh = PoolLight.white;
        r += (0.085F - 0.015F * wh - r) * h;
        g += (0.058F + 0.016F * wh - g) * h;
        b += (0.034F + 0.044F * wh - b) * h;
        e.setRed(r * dim);
        e.setGreen(g * dim);
        e.setBlue(b * dim);
    }
}
