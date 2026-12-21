package de.officerooms.meg;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.officerooms.client.GeoMobRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;

/** 0.50.0, client only: the bright fog outside the base's windows, the residents' renderers and the vitrine replicas. */
public final class MegClient {

    private MegClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(MegClient::onRenderers);
        modBus.addListener(MegClient::onEffects);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, MegClient::onFog);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, MegClient::onColor);
    }

    private static boolean here() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level != null && mc.level.dimension() == MegBase.LEVEL_KEY;
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(MegEntities.DOG.get(), ctx -> new GeoMobRenderer<>(ctx, "meg_dog", 0.4F, 1.0F, false, false));
        e.registerEntityRenderer(MegEntities.QUARTERMASTER.get(), ctx -> new GeoMobRenderer<>(ctx, "meg_quartermaster", 0.5F, 1.0F, false, false));
        e.registerBlockEntityRenderer(MegBlocks.VITRINE_BE.get(), VitrineRenderer::new);
    }

    private static void onEffects(RegisterDimensionSpecialEffectsEvent e) {
        e.register(new ResourceLocation("office_rooms", "meg_base"), new Effects());
    }

    private static void onFog(ViewportEvent.RenderFog e) {
        if (!here()) {
            return;
        }
        e.setNearPlaneDistance(40F);
        e.setFarPlaneDistance(140F);
        e.setCanceled(true);
    }

    private static void onColor(ViewportEvent.ComputeFogColor e) {
        if (here()) {
            e.setRed(0.86F);
            e.setGreen(0.88F);
            e.setBlue(0.90F);
        }
    }

    /** No sky, no clouds: just a bright, even fog. */
    static final class Effects extends DimensionSpecialEffects {
        Effects() {
            super(Float.NaN, false, SkyType.NONE, false, false);
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 c, float brightness) {
            return new Vec3(0.86, 0.88, 0.90);
        }

        @Override
        public boolean isFoggyAt(int x, int z) {
            return false;
        }

        @Override
        public boolean renderClouds(ClientLevel l, int ticks, float pt, PoseStack ps, double x, double y, double z, org.joml.Matrix4f m) {
            return true;
        }

        @Override
        public boolean renderSky(ClientLevel l, int ticks, float pt, PoseStack ps, net.minecraft.client.Camera c, org.joml.Matrix4f m,
                                 boolean foggy, Runnable setupFog) {
            return true;
        }
    }

    /** A slowly turning replica of the artifact above the plinth. */
    static final class VitrineRenderer implements BlockEntityRenderer<MegBlocks.VitrineEntity> {
        private final net.minecraft.client.renderer.entity.ItemRenderer items;

        VitrineRenderer(BlockEntityRendererProvider.Context ctx) {
            this.items = ctx.getItemRenderer();
        }

        @Override
        public void render(MegBlocks.VitrineEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
            if (!be.getBlockState().getValue(MegBlocks.FILLED) || be.getLevel() == null) {
                return;
            }
            Item it = ForgeRegistries.ITEMS.getValue(new ResourceLocation("office_rooms", MegEvents.VITRINES[be.getBlockState().getValue(MegBlocks.IDX)]));
            if (it == null) {
                return;
            }
            float t = (be.getLevel().getGameTime() + pt) * 2F;
            ps.pushPose();
            ps.translate(0.5, 0.78 + Math.sin(t / 25F) * 0.03, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(t % 360));
            ps.scale(0.55F, 0.55F, 0.55F);
            items.renderStatic(new ItemStack(it), ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, ps, buf, be.getLevel(), 0);
            ps.popPose();
        }
    }
}
