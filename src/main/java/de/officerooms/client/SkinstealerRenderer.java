package de.officerooms.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.officerooms.entity.Skinstealer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 0.45.0: the Skinstealer. Disguised it is drawn with the vanilla player model and one of the default skins (picked by its
 * UUID, so it keeps the same one), with a name tag like a player. While the skin comes off the player model twitches and
 * flickers into the creature, which is a GeckoLib model ({@code skinstealer}).
 */
public class SkinstealerRenderer extends EntityRenderer<Skinstealer> {

    private final Disguise wide;
    private final Disguise slim;
    private final GeoMobRenderer<Skinstealer> creature;

    public SkinstealerRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        wide = new Disguise(ctx, false);
        slim = new Disguise(ctx, true);
        creature = new GeoMobRenderer<>(ctx, "skinstealer", 0.6F, 1.0F, false, false);
        shadowRadius = 0.5F;
    }

    private static boolean slim(Skinstealer e) {
        return DefaultPlayerSkin.get(e.getUUID()).model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
    }

    /** Whether this frame shows the creature (after the shed tick, plus a few flickers just before it). */
    private static boolean showCreature(Skinstealer e, float partialTick) {
        if (e.state() == Skinstealer.REVEALED) {
            return true;
        }
        if (e.state() != Skinstealer.TRANSFORM) {
            return false;
        }
        int t = e.transformTicks();
        if (t >= Skinstealer.SHED_TICK) {
            return true;
        }
        return t >= Skinstealer.SHED_TICK - 6 && ((int) ((e.tickCount + partialTick) * 2.3F)) % 3 == 0;
    }

    @Override
    public void render(Skinstealer e, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (showCreature(e, partialTick)) {
            creature.render(e, yaw, partialTick, pose, buffers, light);
            return;
        }
        pose.pushPose();
        if (e.state() == Skinstealer.TRANSFORM) {
            float t = e.transformTicks() + partialTick;
            float k = t / Skinstealer.SHED_TICK;
            float a = e.tickCount * 1.7F;
            pose.translate(Mth.sin(a * 3.1F) * 0.05F * k, 0, Mth.cos(a * 2.3F) * 0.05F * k);
            pose.scale(1.0F - 0.06F * k, 1.0F + 0.18F * k, 1.0F - 0.06F * k);        // something inside stretches it
        }
        (slim(e) ? slim : wide).render(e, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(Skinstealer e) {
        return DefaultPlayerSkin.get(e.getUUID()).texture();
    }

    /** The stolen look: the vanilla player model with a default skin. */
    static final class Disguise extends LivingEntityRenderer<Skinstealer, PlayerModel<Skinstealer>> {

        Disguise(EntityRendererProvider.Context ctx, boolean slim) {
            super(ctx, new WavingModel(ctx.bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Skinstealer e) {
            return DefaultPlayerSkin.get(e.getUUID()).texture();
        }

        @Override
        protected boolean shouldShowName(Skinstealer e) {
            return e.disguised() && super.shouldShowName(e);
        }

        @Override
        protected void scale(Skinstealer e, PoseStack pose, float partialTick) {
            pose.scale(0.9375F, 0.9375F, 0.9375F);                       // same as the player renderer
        }
    }

    /** Player model that can wave (right arm up, swinging) and twitch while the skin tears. */
    static final class WavingModel extends PlayerModel<Skinstealer> {

        WavingModel(net.minecraft.client.model.geom.ModelPart root, boolean slim) {
            super(root, slim);
        }

        @Override
        public void setupAnim(Skinstealer e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(e, limbSwing, limbAmount, age, headYaw, headPitch);
            if (e.waveTicks() > 0) {
                rightArm.xRot = -2.75F;
                rightArm.yRot = 0.0F;
                rightArm.zRot = -0.15F + Mth.sin(age * 0.55F) * 0.45F;
            }
            if (e.state() == Skinstealer.TRANSFORM) {
                float k = Math.min(1.0F, (e.transformTicks() + (age - (int) age)) / Skinstealer.SHED_TICK);
                int step = (int) (age * 1.5F);
                float r1 = ((step * 7919) % 200 - 100) / 100.0F;
                float r2 = ((step * 104729) % 200 - 100) / 100.0F;
                head.xRot = -0.6F * k + r1 * 0.9F * k;
                head.zRot = r2 * 1.1F * k;
                head.yRot += r1 * 0.6F * k;
                body.zRot = r2 * 0.12F * k;
                rightArm.xRot = -0.3F + r1 * 1.4F * k;
                rightArm.zRot = 0.4F * k + r2 * 0.5F * k;
                leftArm.xRot = -0.3F - r2 * 1.4F * k;
                leftArm.zRot = -0.4F * k + r1 * 0.5F * k;
                leftLeg.xRot = 0;
                rightLeg.xRot = 0;
            }
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }
    }
}
