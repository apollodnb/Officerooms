package de.officerooms.meg;

import de.officerooms.core.OfficeRoomsIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * 0.50.0: the M.E.G. base, the abandoned executive floor at the very top of the Office Rooms that M.E.G. turned into
 * a safe haven. It lives in its own small dimension (office_rooms:meg_base) behind the elevators: there is exactly one
 * per world, nothing can dig in from outside, and the panorama windows look out into a bright fog without a horizon.
 *
 * <p>Plan (x east, z south, floor surface y = 64, normal rooms 6 high, the lounge 12):
 * <pre>
 *  z 0-9    vestibule with the elevators, security arch, glass doors with card readers
 *  z 10-20  reception (desk, living wall with a water basin, waiting area)       | west: lounge (double height,
 *  z 22-36  kitchen | conference (vitrines, map wall, checklist) | rest wing      |  fireplace, dog, panorama)
 *           (sleep pods, library, spa) along a hallway
 *  z 38-40  corridor to the four corner offices
 *  z 42-52  four executive offices with windows into the fog
 * </pre>
 */
public final class MegBase {

    public static final ResourceKey<Level> LEVEL_KEY = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "meg_base"));

    public static final int Y = 64;                      // floor blocks; people walk on y = 65
    public static final int X1 = 71;
    public static final int Z1 = 53;
    public static final int TOP = 80;

    /** Where the elevator lets you out (facing the glass doors). */
    public static final double AX = 35.5;
    public static final double AY = Y + 1;
    public static final double AZ = 4.5;

    /** Interior boxes {x0, z0, x1, z1, height}. */
    public static final int[] VESTIBULE = {28, 2, 43, 8, 6};
    public static final int[] RECEPTION = {20, 10, 56, 20, 7};
    public static final int[] LOUNGE = {1, 10, 18, 36, 12};
    public static final int[] KITCHEN = {21, 22, 38, 36, 6};
    public static final int[] CONFERENCE = {40, 22, 55, 36, 6};
    public static final int[] HALLWAY = {58, 10, 59, 36, 6};
    public static final int[] PODS = {60, 10, 70, 20, 6};
    public static final int[] LIBRARY = {60, 22, 70, 28, 6};
    public static final int[] SPA = {60, 30, 70, 36, 6};
    public static final int[] CORRIDOR = {1, 38, 70, 40, 6};
    public static final int[][] OFFICES = {{1, 42, 16, 52, 6}, {18, 42, 34, 52, 6}, {37, 42, 53, 52, 6}, {55, 42, 70, 52, 6}};
    /** The door of each office: x of its left wing (the doors sit in the wall at z = 41). */
    public static final int[] OFFICE_DOOR_X = {8, 25, 44, 62};

    /** Rooms the quartermaster can be found in (never twice in a row in the same). */
    public static final int[][] TRADER_ROOMS = {LOUNGE, KITCHEN, CONFERENCE, LIBRARY, RECEPTION, PODS};
    public static final String[] TRADER_ROOM_NAMES = {"lounge", "kitchen", "conference room", "library", "reception", "sleeping area"};

    public static final BlockPos DOG_BED = new BlockPos(9, Y + 1, 12);

    private MegBase() {
    }

    public static boolean inside(int[] b, int x, int z) {
        return x >= b[0] && x <= b[2] && z >= b[1] && z <= b[3];
    }

    /** The whole floor including its shell. */
    public static boolean inBase(BlockPos p) {
        return p.getX() >= -2 && p.getX() <= X1 + 2 && p.getZ() >= -2 && p.getZ() <= Z1 + 2 && p.getY() >= Y - 3 && p.getY() <= TOP + 2;
    }

    /** Which office (0-3) contains this position (interior only), or -1. */
    public static int officeAt(BlockPos p) {
        if (p.getY() <= Y || p.getY() > Y + 6) {
            return -1;
        }
        for (int i = 0; i < 4; i++) {
            if (inside(OFFICES[i], p.getX(), p.getZ())) {
                return i;
            }
        }
        return -1;
    }
}
