package de.officerooms.room;

import de.officerooms.core.Hashing;

/**
 * 0.46.0: department zones (content version 5). Whole areas of the office share one carpet colour: the zone of a room
 * comes from the centre of its floor plan on a grid of 9 units (36 blocks), three storeys deep, so neighbouring rooms
 * and their corridors mostly agree and the colour changes at room borders, never in the middle of a room.
 */
public final class Zones {

    private Zones() {
    }

    /** Colour weights: grey, blue, green, burgundy, teal, beige. */
    private static final int[] WEIGHTS = {34, 18, 14, 12, 12, 10};

    /** Carpet colour (0 grey … 5 beige) of the room at walk level {@code y}, or 0. */
    public static int colour(OfficePlanner p, int x, int y, int z) {
        Room r = roomAt(p, x, y, z);
        return r == null ? 0 : colourOf(p, x, z, r);
    }

    /** 0.47.0: the room whose grid cell contains (x, y, z), or null. */
    public static Room roomAt(OfficePlanner p, int x, int y, int z) {
        int s = p.storeyOf(y);
        int rx = p.regionOf(x);
        int rz = p.regionOf(z);
        RegionLayout l = p.layout(rx, rz);
        if (s < 0 || s >= l.storeys) {
            return null;
        }
        int ux = Math.floorMod(x, p.regionBlocks) / p.unit;
        int uz = Math.floorMod(z, p.regionBlocks) / p.unit;
        if (ux >= l.ru || uz >= l.ru) {
            return null;
        }
        return l.room(s, ux, uz);
    }

    /** 0.47.0: zone colour of room {@code r} of the region that contains (x, z). */
    public static int colourOf(OfficePlanner p, int x, int z, Room r) {
        int rx = p.regionOf(x);
        int rz = p.regionOf(z);
        RegionLayout l = p.layout(rx, rz);
        int[] b = l.bounds(r, r.bottom);
        long cx = (long) rx * l.ru + (b[0] + b[2]) / 2;
        long cz = (long) rz * l.ru + (b[1] + b[3]) / 2;
        double u = Hashing.unit(Hashing.hash(p.seed, Math.floorDiv(cx, 9), Math.floorDiv(cz, 9), 0x2046, Math.floorDiv(r.bottom, 3)));
        int total = 0;
        for (int w : WEIGHTS) {
            total += w;
        }
        int k = (int) (u * total);
        for (int i = 0; i < WEIGHTS.length; i++) {
            k -= WEIGHTS[i];
            if (k < 0) {
                return i;
            }
        }
        return 0;
    }
}
