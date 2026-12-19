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
        e.setNearPlaneDistance(far * 0.3F);
        e.setFarPlaneDistance(far * 0.97F);
        e.setCanceled(true);
    }

    private static void onColor(ViewportEvent.ComputeFogColor e) {
        if (!here() || HazardClientFx.cameraInside(Minecraft.getInstance())) {
            return;
        }
        float dim = de.officerooms.hazard.BlackoutState.dim;
        e.setRed(0.20F * dim);
        e.setGreen(0.19F * dim);
        e.setBlue(0.16F * dim);
    }
}
