package de.officerooms.client;

import de.officerooms.megastructure.GalleriaBlocks;
import de.officerooms.megastructure.GrandMall;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;

/**
 * 0.56.0: the pictures of the mall's cameras. The view of the player moves to the camera while the screen is open; whatever
 * walks past there is really there. A blow wakes him up.
 */
public class CameraScreen extends Screen {

    private static int last;
    private final BlockPos console;
    private final Random rnd = new Random();
    private int cam = last;
    private int ticks;
    private int noise = 12;
    private boolean signal;
    private Entity eye;
    private final boolean hidden = Minecraft.getInstance().options.hideGui;

    public CameraScreen(BlockPos console) {
        super(Component.literal("Security cameras"));
        this.console = console;
    }

    public static void open(BlockPos console) {
        Minecraft.getInstance().setScreen(new CameraScreen(console));
    }

    /** Whether somebody is looking through a camera right now (the hand is hidden meanwhile). */
    public static boolean active() {
        return Minecraft.getInstance().screen instanceof CameraScreen;
    }

    @Override
    protected void init() {
        Minecraft.getInstance().options.hideGui = true;                        // no crosshair, no hearts
        show(cam);
    }

    private void show(int k) {
        cam = Math.floorMod(k, GrandMall.CAMERAS.length);
        last = cam;
        noise = 9;
        Minecraft mc = Minecraft.getInstance();
        int[] c = GrandMall.CAMERAS[cam];
        BlockPos at = console.offset(c[0] - GrandMall.CONSOLE[0], c[1] - GrandMall.CONSOLE[1], c[2] - GrandMall.CONSOLE[2]);
        signal = mc.level != null && mc.level.isLoaded(at) && mc.level.getBlockState(at).is(GalleriaBlocks.CAMERA.get());
        if (!signal) {
            back();
            return;
        }
        if (eye == null) {
            eye = EntityType.MARKER.create(mc.level);
        }
        if (eye != null) {
            eye.moveTo(at.getX() + 0.5, at.getY() + 0.2, at.getZ() + 0.5, c[3], c[4]);
            eye.yRotO = c[3];
            eye.xRotO = c[4];
            mc.setCameraEntity(eye);
        }
    }

    private void back() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.getCameraEntity() != mc.player) {
            mc.setCameraEntity(mc.player);
        }
    }

    @Override
    public void removed() {
        Minecraft.getInstance().options.hideGui = hidden;
        back();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        ticks++;
        if (noise > 0) {
            noise--;
        } else if (rnd.nextInt(160) == 0) {
            noise = 2 + rnd.nextInt(3);
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.hurtTime > 0 || !mc.player.isAlive() || mc.player.distanceToSqr(console.getX() + 0.5, console.getY() + 0.5, console.getZ() + 0.5) > 49) {
            onClose();
            return;
        }
        if (eye != null && signal) {                                          // the camera pans slowly
            int[] c = GrandMall.CAMERAS[cam];
            eye.yRotO = eye.getYRot();
            eye.setYRot(c[3] + (float) Math.sin(ticks / 50.0) * 14F);
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_A || key == GLFW.GLFW_KEY_LEFT) {
            show(cam - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_D || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_SPACE) {
            show(cam + 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_E) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        show(button == 1 ? cam - 1 : cam + 1);
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (!signal) {
            g.fill(0, 0, width, height, 0xFF0A0E0C);
        }
        g.fill(0, 0, width, height, 0x281A5A3A);                              // green tube
        for (int y = 0; y < height; y += 3) {
            g.fill(0, y, width, y + 1, 0x38000000);
        }
        int bar = (int) ((ticks + pt) * 1.7F) % (height + 60) - 30;
        g.fill(0, bar, width, bar + 14, 0x14FFFFFF);
        int n = !signal ? 260 : noise > 0 ? 190 : 6;
        for (int k = 0; k < n; k++) {
            int x = rnd.nextInt(Math.max(1, width)), y = rnd.nextInt(Math.max(1, height)), w = 2 + rnd.nextInt(noise > 0 || !signal ? 60 : 12);
            int v = 90 + rnd.nextInt(150);
            g.fill(x, y, x + w, y + 1 + rnd.nextInt(2), (noise > 0 || !signal ? 0x90 : 0x40) << 24 | v << 16 | v << 8 | v);
        }
        for (int k = 0; k < 14; k++) {                                        // dark corners
            g.fill(0, k * 2, width, k * 2 + 2, (14 - k) * 9 << 24);
            g.fill(0, height - k * 2 - 2, width, height - k * 2, (14 - k) * 9 << 24);
        }
        g.drawString(font, "CAM 0" + (cam + 1) + "  " + GrandMall.CAMERA_NAMES[cam], 14, 12, 0xD8F0DC);
        if (ticks / 10 % 2 == 0) {
            g.fill(width - 44, 13, width - 38, 19, 0xFFE03028);
        }
        g.drawString(font, "REC", width - 34, 12, 0xD8F0DC);
        g.drawString(font, "03:14:07", width - 58, height - 20, 0xD8F0DC);      // the clock of the recorder stopped, too
        g.drawString(font, "A / D  next camera    ESC  leave", 14, height - 20, 0x9AB8A0);
        if (!signal) {
            g.drawCenteredString(font, "NO SIGNAL", width / 2, height / 2 - 4, 0xE8E8E8);
        }
    }
}
