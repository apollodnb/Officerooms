package de.officerooms.city;

import com.mojang.blaze3d.vertex.PoseStack;
import de.officerooms.core.OfficeRoomsIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;

/** 0.52.0, client only: the white sky of Level 11. The haze has its colour, so far towers dissolve into it. */
public final class CityClient {

    static final Vec3 SKY = new Vec3(0.83, 0.85, 0.85);

    private CityClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(CityClient::onEffects);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, CityClient::onFog);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, CityClient::onColor);
    }

    private static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == CityEvents.LEVEL_KEY;
    }

    private static void onEffects(RegisterDimensionSpecialEffectsEvent e) {
        e.register(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "level_11"), new Effects());
    }

    private static void onFog(ViewportEvent.RenderFog e) {
        if (!here() || e.getType() != net.minecraft.world.level.material.FogType.NONE) {
            return;
        }
        float far = Math.min(e.getFarPlaneDistance(), 260F);
        e.setNearPlaneDistance(far * 0.12F);
        e.setFarPlaneDistance(far * 0.98F);
        e.setCanceled(true);
    }

    private static void onColor(ViewportEvent.ComputeFogColor e) {
        if (here() && e.getCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE) {
            e.setRed((float) SKY.x);
            e.setGreen((float) SKY.y);
            e.setBlue((float) SKY.z);
        }
    }

    static final class Effects extends DimensionSpecialEffects {
        Effects() {
            super(Float.NaN, true, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 c, float brightness) {
            return SKY;
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public boolean renderClouds(ClientLevel l, int ticks, float pt, PoseStack ps, double x, double y, double z, org.joml.Matrix4f m, org.joml.Matrix4f proj) {
            return true;
        }

        @Override
        public boolean renderSky(ClientLevel l, int ticks, float pt, org.joml.Matrix4f m, net.minecraft.client.Camera c, org.joml.Matrix4f proj, boolean foggy, Runnable setupFog) {
            return true;
        }
    }
}
