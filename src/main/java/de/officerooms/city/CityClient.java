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
        modBus.addListener(CityClient::onRenderers);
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

    private static void onRenderers(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(CityEvents.CAR_ENTITY.get(), CarRenderer::new);
        e.registerBlockEntityRenderer(CityBlocks.BILLBOARD_ENTITY.get(), ctx -> new BillboardRenderer());
    }

    private static void draw(net.minecraft.world.level.block.state.BlockState s, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buf, int light) {
        var d = Minecraft.getInstance().getBlockRenderer();
        d.getModelRenderer().renderModel(ps.last(), buf.getBuffer(net.minecraft.client.renderer.Sheets.cutoutBlockSheet()), s, d.getBlockModel(s), 1F, 1F, 1F, light,
                net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
    }

    /** Two baked block models end to end; the front looks north in the model. */
    static final class CarRenderer extends net.minecraft.client.renderer.entity.EntityRenderer<CityCar> {
        CarRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
            super(ctx);
            shadowRadius = 0F;
        }

        @Override
        public void render(CityCar c, float yaw, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buf, int light) {
            ps.pushPose();
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180F - c.getYRot()));
            var s = CityBlocks.CAR_MODEL.get().defaultBlockState().setValue(CityBlocks.CarModel.PAINT, c.paint());
            ps.translate(-0.5, 0, -1.2);
            draw(s, ps, buf, light);
            ps.translate(0, 0, 1.4);
            draw(s.setValue(CityBlocks.CarModel.REAR, true), ps, buf, light);
            ps.popPose();
            super.render(c, yaw, pt, ps, buf, light);
        }

        @Override
        public ResourceLocation getTextureLocation(CityCar c) {
            return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;
        }
    }

    /** Only drawn while in view: whenever it was out of view for some seconds, it shows something else afterwards. */
    static final class BillboardRenderer implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<CityBlocks.BillboardEntity> {
        @Override
        public void render(CityBlocks.BillboardEntity be, float pt, PoseStack ps, net.minecraft.client.renderer.MultiBufferSource buf, int light, int overlay) {
            long now = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
            if (be.ad < 0 || now - be.seen > 60) {
                int n = CityBlocks.Billboard.ADS;
                be.ad = be.ad < 0 ? Math.floorMod(be.getBlockPos().hashCode() * 31 + (int) (now / 200), n) : (be.ad + 1 + (int) (Math.random() * (n - 1))) % n;
            }
            be.seen = now;
            var s = be.getBlockState().setValue(CityBlocks.Billboard.AD, be.ad);
            ps.pushPose();
            ps.translate(0.5, 0, 0.5);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-s.getValue(de.officerooms.block.DecorBlock.FACING).toYRot() + 180F));
            ps.translate(-0.5, 0, -0.5);
            // the model file is not turned by the block state here, so the state for north is used
            s = s.setValue(de.officerooms.block.DecorBlock.FACING, net.minecraft.core.Direction.NORTH);
            ps.translate(1.25, 0, 0);
            draw(s, ps, buf, 0xF000F0);
            ps.translate(-2.5, 0, 0);
            draw(s.setValue(CityBlocks.Billboard.RIGHT, true), ps, buf, 0xF000F0);
            ps.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen(CityBlocks.BillboardEntity be) {
            return false;
        }

        @Override
        public net.minecraft.world.phys.AABB getRenderBoundingBox(CityBlocks.BillboardEntity be) {
            return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(2.5);
        }

        @Override
        public int getViewDistance() {
            return 160;
        }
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
            float k = 0.03F + 0.97F * (float) net.minecraft.util.Mth.clamp((e.getCamera().getPosition().y - (CityPlan.G - 9)) / 6.0, 0, 1);   // subway: black
            e.setRed((float) SKY.x * k);
            e.setGreen((float) SKY.y * k);
            e.setBlue((float) SKY.z * k);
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
