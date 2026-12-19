package de.officerooms.client;

import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

/**
 * 0.49.0: a quiet hum that belongs to the kind of place you are in: fans in server rooms, the pump of the Poolrooms,
 * machines in the industrial halls, air handling in the hotel. Plain offices keep the lamp hum. The area is checked
 * once every 1.5 s from a few blocks around the player; the loop fades in and out, and stops when the power is out.
 */
final class RoomHum {

    private static Loop current;
    private static int next;

    private RoomHum() {
    }

    static void tick(Minecraft mc, boolean audible) {
        if (--next > 0) {
            return;
        }
        next = 30;
        SoundEvent want = audible ? area(mc) : null;
        if (current != null && (current.isStopped() || current.sound != want)) {
            current.fadeOut = true;
            if (current.isStopped()) {
                current = null;
            }
        }
        if (want != null && (current == null || current.fadeOut)) {
            current = new Loop(want);
            mc.getSoundManager().play(current);
        }
    }

    static void stop() {
        if (current != null) {
            current.fadeOut = true;
            current = null;
        }
    }

    private static SoundEvent area(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            return null;
        }
        if (AmbientSounds.poolroomsNearby(mc, p)) {
            return ModSounds.HUM_POOL.get();
        }
        BlockPos base = p.blockPosition();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int ind = 0;
        int srv = 0;
        int hotel = 0;
        for (int dx = -6; dx <= 6; dx += 3) {
            for (int dz = -6; dz <= 6; dz += 3) {
                for (int dy = 0; dy <= 2; dy++) {
                    Block b = mc.level.getBlockState(m.set(base.getX() + dx, base.getY() + dy, base.getZ() + dz)).getBlock();
                    if (b == de.officerooms.block.ModBlocks.INDUSTRIAL_WALL.get() || b == de.officerooms.block.ModBlocks.GRATE.get()
                            || b == de.officerooms.block.ModBlocks.GENERATOR_CASING.get() || b == de.officerooms.block.ModBlocks.PIPE.get()
                            || b == de.officerooms.megastructure.LightsOutBlocks.MACHINE.get()) {
                        ind++;
                    } else if (b == de.officerooms.block.ModBlocks.SERVER_RACK.get() || b == de.officerooms.block.RoomKit.SERVER_RACK_TOP.get()
                            || b == de.officerooms.block.RoomKit.COOLING_UNIT.get()) {
                        srv++;
                    } else if (b == de.officerooms.block.ModBlocks.HOTEL_WALLPAPER.get() || b == de.officerooms.block.ModBlocks.HOTEL_CARPET.get()) {
                        hotel++;
                    }
                }
            }
        }
        if (ind >= 3) {
            return ModSounds.HUM_MACHINE.get();
        }
        if (srv >= 2) {
            return ModSounds.HUM_SERVER.get();
        }
        if (hotel >= 4) {
            return ModSounds.HUM_HOTEL.get();
        }
        return null;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        final SoundEvent sound;
        boolean fadeOut;
        private float level;

        Loop(SoundEvent s) {
            super(s, SoundSource.AMBIENT, RandomSource.create());
            this.sound = s;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.volume = 0.001F;
        }

        @Override
        public void tick() {
            float dim = Math.max(0F, (de.officerooms.hazard.BlackoutState.dim - 0.1F) / 0.9F);
            float target = fadeOut ? 0F : (float) (OfficeRoomsConfig.HUM_VOLUME.get() * 0.9) * dim;
            level += (target - level) * 0.04F;
            if (fadeOut && level < 0.003F) {
                stop();
                return;
            }
            volume = Math.max(0.001F, level);
        }
    }
}
