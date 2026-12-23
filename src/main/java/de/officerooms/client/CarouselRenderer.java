package de.officerooms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import de.officerooms.megastructure.GalleriaBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;

/** 0.56.0: twelve horses in two rings. They turn while nobody is near the carousel and slow down when somebody comes. */
public class CarouselRenderer implements BlockEntityRenderer<GalleriaBlocks.CarouselEntity> {

    private static final double NEAR = 11;

    @Override
    public void render(GalleriaBlocks.CarouselEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (be.getLevel() == null) {
            return;
        }
        long now = System.nanoTime();
        float dt = be.last == 0 ? 0F : Math.min(0.2F, (now - be.last) / 1e9F);
        be.last = now;
        var pos = be.getBlockPos();
        boolean near = mc.player != null && mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < NEAR * NEAR;
        float want = near ? 0F : 0.34F;
        if (!mc.isPaused()) {
            be.speed += (want - be.speed) * Math.min(1F, dt * (near ? 0.9F : 0.4F));
            be.angle += be.speed * dt;
        }
        int lit = LevelRenderer.getLightColor(be.getLevel(), pos.offset(3, 2, 3));
        for (int k = 0; k < 12; k++) {
            boolean outer = k % 2 == 0;
            float a = be.angle + k * (float) Math.PI / 6F;
            double r = outer ? 5.3 : 3.2;
            double y = -0.45 + 0.32 * Math.sin(be.angle * 5 + k * 1.9);
            ps.pushPose();
            ps.translate(0.5 + Math.cos(a) * r, y, 0.5 + Math.sin(a) * r);
            ps.mulPose(Axis.YP.rotation(-a + (float) Math.PI));               // nose in the direction of travel
            ps.scale(1.55F, 1.55F, 1.55F);
            ps.translate(-0.5, 0, -0.5);
            BlockState s = GalleriaBlocks.HORSE.get().defaultBlockState().setValue(GalleriaBlocks.Horse.COLOR, k % 4);
            var d = mc.getBlockRenderer();
            d.getModelRenderer().renderModel(ps.last(), buf.getBuffer(Sheets.cutoutBlockSheet()), s, d.getBlockModel(s), 1F, 1F, 1F, lit, OverlayTexture.NO_OVERLAY);
            ps.popPose();
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(GalleriaBlocks.CarouselEntity be) {
        return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(8, 9, 8);
    }

    @Override
    public boolean shouldRenderOffScreen(GalleriaBlocks.CarouselEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 120;
    }
}
