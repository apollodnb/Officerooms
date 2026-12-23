package de.officerooms.megastructure;

import de.officerooms.core.Hashing;
import de.officerooms.room.OfficePlanner;
import de.officerooms.room.PlanCache;
import de.officerooms.room.Room;
import java.util.Optional;

/**
 * The Neighbourhood (0.8.0): a megastructure as rare as the Poolrooms. One region (160 × 160 blocks)
 * replaces {@link #STOREYS} storeys with a huge, completely unlit hall. Inside stand 20 identical
 * suburban houses on identical lots along empty streets, inspired by the identical row houses of the
 * Backrooms community.
 *
 * <p>Every third house (index % 3 == 2) holds a persistent creature (Smiler, Headless Warden, Hound
 * or even a Colony), every other house holds a loot chest ({@code chests/neighbourhood_house}). A few
 * creatures roam the streets ({@code MobSpawner}).</p>
 *
 * <p>Heights relative to {@code yBase} = the wool floor layer of storey s0: 0 hall floor, 1 walk
 * level (= walk level of storey s0, so office doors line up), 23 ceiling (= slab of storey s0 + 4).
 * The office wall lines lx = 0 / lz = 0 stay office; a 2 block thick ring wall runs inside, opened
 * only where an office door of storey s0 meets it.</p>
 *
 * <p>Pure Java: the layout depends only on seed and region and is evaluated per column.</p>
 */
public final class Neighbourhood {

    /** 0.36.0: new worlds: 6 storeys high with two-storey houses, parks and street lamps; old worlds keep 4. */
    public static final int STOREYS = 6;
    public static final int LEGACY_STOREYS = 4;
    public static final int H = STOREYS * 6;
    static final int W = 160;

    // Lots: 5 columns × 4 rows
    public static final int COLS = 5;
    public static final int ROWS = 4;
    static final int LOT_X0 = 5;
    static final int LOT_W = 30;
    static final int LOT_Z0 = 8;
    static final int LOT_D = 36;
    // House inside the lot
    static final int HX0 = 8;
    static final int HZ0 = 12;
    static final int HW = 13;
    static final int HD = 11;
    /** House-local spot of the chest (against the back wall, next to the shelf). */
    public static final int CHEST_HX = 4;
    public static final int CHEST_HZ = HD - 2;
    /** House-local spot where the resident creature waits. */
    public static final int MOB_HX = 6;
    public static final int MOB_HZ = 4;

    public enum Part {
        AIR, OFFICE, HALL_WALL, CEILING, STREET, LINE, SIDEWALK, LAWN, PATH, FENCE,
        H_FLOOR, H_WALL, H_CORNER, H_ATTIC, GLASS, ROOF, ROOF_S, ROOF_N, CHIMNEY, DOOR_LO, DOOR_HI,
        SHELF, SOFA, TABLE_LEG, TABLE_TOP, TV, TV_STAND, CARPET, BED, LAMP,
        // 0.36.0
        BOARD, LANTERN, STAIR_E, RAIL, POST, STREET_LAMP, STREET_LAMP_LIT, MAILBOX, SAND, CHAIN, SEAT, TRUNK, LEAVES,
        DOOR_OPEN_LO, DOOR_OPEN_HI, WARDROBE,
        // 0.46.0: natural Neighbourhood
        DIRT, COARSE_DIRT, MOSSY_PATH, PORCH, DOORMAT, GRASS_TUFT, FERN, FLOWER_Y, FLOWER_R, FLOWER_B, FLOWER_W, FLOWER_A, HEDGE,
        BIRCH_LOG, BIRCH_LEAVES, SPRUCE_LOG, SPRUCE_LEAVES, WATER, LILY, SIDING_BLUE, SIDING_SAGE, SIDING_BEIGE, WINDOW_BOARDED, RUG,
        SOFA_0, SOFA_1, SOFA_2, ARMCHAIR_N, COFFEE_TABLE, TV_CABINET_W, CRT_TV_W, BOOKCASE_LO, BOOKCASE_HI, FRIDGE_LO, FRIDGE_HI,
        COUNTER_E, STOVE_E, SINK_E, WALL_CABINET_E, DINING_TABLE, CHAIR_E, CHAIR_W, CHAIR_N, FLOOR_LAMP_LO, FLOOR_LAMP_HI, FLOOR_LAMP_ON,
        PENDANT, BED_HEAD, BED_FOOT, NIGHTSTAND, WARDROBE_LO_E, WARDROBE_HI_E, WARDROBE_LO_W, WARDROBE_HI_W, DESK_S, TUB_0, TUB_1,
        TOILET_W, PICTURE_S0, PICTURE_S1, PICTURE_N2, PICTURE_N3, MAILBOX_POST, MAILBOX_BOX, PORCH_LAMP, PORCH_LAMP_ON, LAMP_POLE,
        LAMP_HEAD, LAMP_HEAD_ON, BENCH_0, BENCH_1, PLANT,
        // 0.52.0: the road to Level 11
        CITY_GATE, ASPHALT, SIGN_EAST, SIGN_SOUTH, SIGN_NORTH
    }

    public enum Resident {
        SMILER, HEADLESS_WARDEN, HOUND, COLONY
    }

    public static final class Site {
        public final int rx;
        public final int rz;
        public final int s0;
        public final int yBase;
        final long seed;
        public final boolean modern;
        /** 0.46.0: natural terrain, paths and home furniture (content version 5). */
        public final boolean natural;
        public final int storeys;
        public final int h;
        /** 0.52.0 (content version 10): arrow signs lead along the third path to a gap in the east wall: Level 11. */
        public boolean city;

        Site(int rx, int rz, int s0, int yBase, long seed, boolean modern, boolean natural) {
            this.seed = seed;
            this.modern = modern;
            this.natural = modern && natural;
            this.storeys = modern ? STOREYS : LEGACY_STOREYS;
            this.h = storeys * 6;
            this.rx = rx;
            this.rz = rz;
            this.s0 = s0;
            this.yBase = yBase;
        }

        public boolean inBand(int y) {
            return y >= yBase && y < yBase + h;
        }

        /** Ring column and its side (0 west, 1 north, 2 east, 3 south), otherwise -1. */
        public int ringSide(int lx, int lz) {
            if (lx == 0 || lz == 0) {
                return -1;
            }
            if (lx <= 2) {
                return 0;
            }
            if (lz <= 2) {
                return 1;
            }
            if (lx >= W - 2) {
                return 2;
            }
            if (lz >= W - 2) {
                return 3;
            }
            return -1;
        }

        public Part part(int lx, int off, int lz, boolean doorOpen) {
            if (lx == 0 || lz == 0) {
                return Part.OFFICE;
            }
            if (off >= h - 1) {
                return Part.CEILING;
            }
            if (city && lx >= W - 2 && Math.abs(lz - cityZ(W - 2)) <= 2) {
                return lx == W - 2 && off >= 1 && off <= 4 ? Part.CITY_GATE : off == 0 ? Part.ASPHALT : Part.HALL_WALL;
            }
            if (ringSide(lx, lz) >= 0) {
                return off >= 1 && off <= 3 && doorOpen ? Part.AIR : Part.HALL_WALL;
            }
            if (natural) {
                return naturalPart(lx, off, lz);
            }
            int c = Math.floorDiv(lx - LOT_X0, LOT_W);
            int r = Math.floorDiv(lz - LOT_Z0, LOT_D);
            if (c < 0 || c >= COLS || r < 0 || r >= ROWS) {
                return off == 0 ? Part.STREET : Part.AIR;
            }
            int ax = lx - LOT_X0 - c * LOT_W;
            int az = lz - LOT_Z0 - r * LOT_D;
            return modern ? modernLot(r * COLS + c, ax, off, az) : lot(ax, off, az);
        }

        /** 0.36.1: is the column part of a playground lot? */
        public boolean inPark(int lx, int lz) {
            int c = Math.floorDiv(lx - LOT_X0, LOT_W);
            int r = Math.floorDiv(lz - LOT_Z0, LOT_D);
            return c >= 0 && c < COLS && r >= 0 && r < ROWS && park(r * COLS + c);
        }

        /** 0.36.1: the post under a mailbox (not a street lamp or swing post). */
        public boolean mailboxPost(int lx, int off, int lz) {
            int c = Math.floorDiv(lx - LOT_X0, LOT_W);
            int r = Math.floorDiv(lz - LOT_Z0, LOT_D);
            return off == 1 && lx - LOT_X0 - c * LOT_W == HX0 + 8 && lz - LOT_Z0 - r * LOT_D == HZ0 - 3;
        }

        double hh(int salt, int house) {
            return Hashing.unit(Hashing.hash(seed, rx, rz, 0x9140 + salt, house));
        }

        /** 0.36.0: some of the houses with a resident are an empty playground instead (the resident waits there). */
        public boolean park(int house) {
            return modern && house != 0 && hasResident(house) && hh(0, house) < 0.4;
        }

        /** 0.36.0: lots in new worlds: two-storey houses with small differences, parks, street lamps, mailboxes. */
        Part modernLot(int house, int ax, int off, int az) {
            if (az == 7 && ax == 2) {                                       // street lamp
                if (off >= 1 && off <= 4) {
                    return Part.POST;
                }
                if (off == 5) {
                    return hh(1, house) < 0.2 ? Part.STREET_LAMP_LIT : Part.STREET_LAMP;
                }
            }
            if (park(house)) {
                return parkLot(ax, off, az);
            }
            if (ax == HX0 + 8 && az == HZ0 - 3 && (off == 1 || off == 2)) {
                return off == 1 ? Part.POST : Part.MAILBOX;
            }
            int hx = ax - HX0;
            int hz = az - HZ0;
            if (hx >= -1 && hx <= HW && hz >= 0 && hz < HD) {
                Part p = house2(house, hx, off, hz);
                if (p != null) {
                    return p;
                }
            }
            Part p = lot(ax, Math.min(off, 1), az);
            return off > 1 && p != Part.AIR ? Part.AIR : p;
        }


        // --- 0.46.0: the natural Neighbourhood ------------------------------------------------------------------------

        private double corner(int gx, int gz) {
            return Hashing.unit(Hashing.hash(seed, rx * 7919L + rz, 0x9460, gx, gz));
        }

        /** Smooth value noise 0..1 on a 7-block grid. */
        double noise(int lx, int lz) {
            int gx = Math.floorDiv(lx, 7);
            int gz = Math.floorDiv(lz, 7);
            double fx = (lx - gx * 7) / 7.0;
            double fz = (lz - gz * 7) / 7.0;
            fx = fx * fx * (3 - 2 * fx);
            fz = fz * fz * (3 - 2 * fz);
            double a = corner(gx, gz) + (corner(gx + 1, gz) - corner(gx, gz)) * fx;
            double b = corner(gx, gz + 1) + (corner(gx + 1, gz + 1) - corner(gx, gz + 1)) * fx;
            return a + (b - a) * fz;
        }

        private double cell(int lx, int lz, int salt) {
            return Hashing.unit(Hashing.hash(seed, rx * 31L + rz, 0x9470 + salt, lx, lz));
        }

        /** Distance (in z) to the winding main path of the nearest row, and that path's row. */
        int pathDist(int lx, int lz) {
            int best = 99;
            for (int r = 0; r <= ROWS; r++) {
                int zc = LOT_Z0 + r * LOT_D + 3 + (int) Math.round(1.4 * Math.sin(lx * 0.11 + r * 1.9 + (seed & 7)));
                best = Math.min(best, Math.abs(lz - zc));
            }
            return best;
        }

        /** The garden path from the main path to a house door (lot-local), or false. */
        boolean housePath(int house, int ax, int az) {
            if (park(house)) {
                return false;
            }
            if (az >= 4 && az <= 8) {
                return ax == HX0 + 6;
            }
            return (az == 9 || az == 10) && Math.abs(ax - (HX0 + 6)) <= 1;
        }

        /** Terrain height above the hall floor: 0 near houses, paths, parks and the walls; gentle hills elsewhere. */
        int terrain(int lx, int lz) {
            if (lx < 7 || lz < 7 || lx > W - 8 || lz > W - 8 || pathDist(lx, lz) <= 3) {
                return 0;
            }
            int c = Math.floorDiv(lx - LOT_X0, LOT_W);
            int r = Math.floorDiv(lz - LOT_Z0, LOT_D);
            if (c >= 0 && c < COLS && r >= 0 && r < ROWS) {
                int ax = lx - LOT_X0 - c * LOT_W;
                int az = lz - LOT_Z0 - r * LOT_D;
                if (park(r * COLS + c) || az < 25 || ax <= 1) {
                    return 0;
                }
            }
            double v = noise(lx, lz);
            return v > 0.74 ? 2 : v > 0.5 ? 1 : 0;
        }

        /** Tree of a lot: {ax, az, trunk height, kind 0 oak / 1 birch / 2 spruce}, or null. */
        int[] tree(int house, int k) {
            if (park(house)) {
                return null;
            }
            double u = hh(20 + k, house);
            if (k == 2) {
                return u < 0.5 ? new int[]{25, 10, 4 + (int) (hh(23, house) * 2), (int) (hh(24, house) * 2)} : null;
            }
            int ax = (k == 0 ? 4 : 17) + (int) (u * 8);
            int az = 27 + (int) (hh(25 + k, house) * 5);
            return new int[]{ax, az, 4 + (int) (hh(27 + k, house) * 3), (int) (hh(29 + k, house) * 3)};
        }

        /** Leaves/log of a tree at lot-local (ax, off, az), or null. */
        Part treeAt(int house, int ax, int off, int az, int lotX, int lotZ) {
            for (int k = 0; k < 3; k++) {
                int[] t = tree(house, k);
                if (t == null) {
                    continue;
                }
                int dx = ax - t[0];
                int dz = az - t[1];
                if (Math.abs(dx) > 3 || Math.abs(dz) > 3) {
                    continue;
                }
                int base = terrain(lotX + t[0], lotZ + t[1]);
                int y = off - base;                                         // 1 = first trunk block
                int th = t[2];
                Part log = t[3] == 1 ? Part.BIRCH_LOG : t[3] == 2 ? Part.SPRUCE_LOG : Part.TRUNK;
                Part leaf = t[3] == 1 ? Part.BIRCH_LEAVES : t[3] == 2 ? Part.SPRUCE_LEAVES : Part.LEAVES;
                if (dx == 0 && dz == 0 && y >= 1 && y <= th) {
                    return log;
                }
                int d2 = dx * dx + dz * dz;
                boolean corner = Math.abs(dx) == Math.abs(dz) && cell(lotX + ax, lotZ + az, off) < 0.5;
                if (t[3] == 2) {                                            // spruce: a cone
                    int top = th + 2;
                    if (y >= 2 && y <= top) {
                        int rad = y == top ? 0 : y == top - 1 ? 1 : (top - y) % 2 == 0 ? 1 : 2;
                        if (d2 <= rad * rad + (rad > 1 ? 1 : 0) && !(dx == 0 && dz == 0 && y <= th)) {
                            return leaf;
                        }
                    }
                    continue;
                }
                int ly = y - th;                                            // -2..1 around the crown
                int rad = ly <= -1 && ly >= -2 ? 2 : ly == 0 ? 2 : ly == 1 ? 1 : -1;
                if (rad > 0 && d2 <= rad * rad + 1 && !(rad == 2 && corner && Math.abs(dx) == 2) && !(dx == 0 && dz == 0 && y <= th)) {
                    return leaf;
                }
            }
            return null;
        }

        private Part flora(int lx, int lz) {
            double u = cell(lx, lz, 1);
            if (u < 0.2) {
                return Part.GRASS_TUFT;
            }
            if (u < 0.24) {
                return Part.FERN;
            }
            if (u < 0.32) {
                int k = (int) (cell(lx, lz, 2) * 5);
                return k == 0 ? Part.FLOWER_Y : k == 1 ? Part.FLOWER_R : k == 2 ? Part.FLOWER_B : k == 3 ? Part.FLOWER_W : Part.FLOWER_A;
            }
            return Part.AIR;
        }

        /** Centre of the third path at lx (the one the signs follow). */
        public int cityZ(int lx) {
            return LOT_Z0 + 2 * LOT_D + 3 + (int) Math.round(1.4 * Math.sin(lx * 0.11 + 2 * 1.9 + (seed & 7)));
        }

        /** 0.52.0: signs, and asphalt that slowly takes over from the gravel towards the gate. */
        private Part cityRoad(int lx, int off, int lz) {
            int d = lz - cityZ(lx);
            if (off == 0 && Math.abs(d) <= (lx > 140 ? 2 : 1) && cell(lx, lz, 11) < (lx - 84) / 60.0) {
                return Part.ASPHALT;
            }
            if (off == 1 && d == 3 && lx % 18 == 9) {
                return Part.SIGN_EAST;
            }
            if (off == 1 && lx == 150 && lz % 12 == 5 && lz > 14 && lz < W - 14 && Math.abs(d) > 8) {
                return d < 0 ? Part.SIGN_SOUTH : Part.SIGN_NORTH;
            }
            return null;
        }

        Part naturalPart(int lx, int off, int lz) {
            if (city && off <= 1) {
                Part cr = cityRoad(lx, off, lz);
                if (cr != null) {
                    return cr;
                }
            }
            int c = Math.floorDiv(lx - LOT_X0, LOT_W);
            int r = Math.floorDiv(lz - LOT_Z0, LOT_D);
            boolean inLot = c >= 0 && c < COLS && r >= 0 && r < ROWS;
            int house = inLot ? r * COLS + c : -1;
            int ax = inLot ? lx - LOT_X0 - c * LOT_W : 0;
            int az = inLot ? lz - LOT_Z0 - r * LOT_D : 0;
            if (inLot) {
                Part fixed = lotNatural(house, ax, off, az);
                if (fixed != null) {
                    return fixed;
                }
            }
            int t = terrain(lx, lz);
            int pd = pathDist(lx, lz);
            boolean path = pd <= 1 || (inLot && housePath(house, ax, az));
            if (off < t) {
                return Part.DIRT;
            }
            if (off == t) {
                if (path) {
                    return cell(lx, lz, 3) < 0.12 ? Part.COARSE_DIRT : cell(lx, lz, 3) < 0.18 ? Part.MOSSY_PATH : Part.PATH;
                }
                if (pd == 2) {
                    return cell(lx, lz, 4) < 0.35 ? Part.COARSE_DIRT : Part.LAWN;
                }
                return Part.LAWN;
            }
            if (inLot) {
                Part tr = treeAt(house, ax, off, az, lx - ax, lz - az);
                if (tr != null) {
                    return tr;
                }
                if (ax == 0 && az >= 13 && az <= 33 && !park(house) && (off - t == 1 || (off - t == 2 && cell(lx, lz, 5) < 0.6))) {
                    return Part.HEDGE;                                      // hedges between the back gardens
                }
            }
            if (off == t + 1 && !path && pd > 2) {
                if (inLot && az == 11 && ((ax >= 8 && ax <= 11) || (ax >= 17 && ax <= 20)) && !park(house)) {
                    return cell(lx, lz, 6) < 0.7 ? flower(lx, lz) : Part.GRASS_TUFT;   // flower beds by the porch
                }
                return flora(lx, lz);
            }
            return Part.AIR;
        }

        private Part flower(int lx, int lz) {
            int k = (int) (cell(lx, lz, 7) * 4);
            return k == 0 ? Part.FLOWER_R : k == 1 ? Part.FLOWER_W : k == 2 ? Part.FLOWER_B : Part.FLOWER_Y;
        }

        /** Built things of a natural lot (houses, porches, lamps, mailboxes, parks), or null for terrain. */
        Part lotNatural(int house, int ax, int off, int az) {
            if (az == 7 && ax == 2) {                                       // garden lamp by the path
                if (off >= 1 && off <= 4) {
                    return Part.LAMP_POLE;
                }
                if (off == 5) {
                    return hh(1, house) < 0.2 ? Part.LAMP_HEAD_ON : Part.LAMP_HEAD;
                }
            }
            if (park(house)) {
                return az <= 7 ? null : parkNatural(ax, off, az);
            }
            if (ax == HX0 + 8 && az == HZ0 - 3 && (off == 1 || off == 2)) {
                return off == 1 ? Part.MAILBOX_POST : Part.MAILBOX_BOX;
            }
            if (az == HZ0 - 1 && ax >= HX0 + 4 && ax <= HX0 + 8) {         // the porch
                if (off == 0) {
                    return Part.PORCH;
                }
                if (off == 1 && ax == HX0 + 6) {
                    return Part.DOORMAT;
                }
                if (off == 3 && ax == HX0 + 8) {
                    return hh(8, house) < 0.15 ? Part.PORCH_LAMP_ON : Part.PORCH_LAMP;
                }
                return off <= 4 ? Part.AIR : null;
            }
            int hx = ax - HX0;
            int hz = az - HZ0;
            if (hx >= -1 && hx <= HW && hz >= 0 && hz < HD) {
                return house5(house, hx, off, hz);
            }
            return null;
        }

        Part parkNatural(int ax, int off, int az) {
            if (off == 0) {
                double dx = (ax - 7) / 3.2;
                double dz = (az - 29) / 2.4;
                if (dx * dx + dz * dz <= 1) {
                    return Part.WATER;                                      // a small pond
                }
            }
            if (off == 1) {
                double dx = (ax - 7) / 3.2;
                double dz = (az - 29) / 2.4;
                if (dx * dx + dz * dz <= 1) {
                    return (ax * 7 + az * 3) % 5 == 0 ? Part.LILY : Part.AIR;
                }
            }
            Part p = parkLot(ax, off, az);
            return switch (p) {
                case LAWN -> null;                                          // natural ground
                case FENCE -> Part.HEDGE;
                case POST -> Part.FENCE;
                case SOFA -> ax % 2 == 0 ? Part.BENCH_0 : Part.BENCH_1;
                case AIR -> null;
                default -> p;
            };
        }

        private Part siding(int house) {
            int k = (int) (hh(7, house) * 4);
            return k == 0 ? Part.H_WALL : k == 1 ? Part.SIDING_BLUE : k == 2 ? Part.SIDING_SAGE : Part.SIDING_BEIGE;
        }

        /** 0.46.0: the two-storey house of house2, with siding, real windows and furnished rooms. */
        Part house5(int house, int hx, int off, int hz) {
            Part p = house2(house, hx, off, hz);
            if (p == null) {
                return null;
            }
            boolean inside = hx >= 0 && hx < HW;
            boolean wallX = hx == 0 || hx == HW - 1;
            boolean wallZ = hz == 0 || hz == HD - 1;
            switch (p) {
                case H_WALL -> {
                    return siding(house);
                }
                case GLASS -> {
                    return Part.GLASS;
                }
                case BOARD -> {
                    return Part.WINDOW_BOARDED;
                }
                case H_CORNER, H_FLOOR, H_ATTIC, ROOF, ROOF_S, ROOF_N, CHIMNEY, DOOR_LO, DOOR_HI, DOOR_OPEN_LO, DOOR_OPEN_HI, STAIR_E -> {
                    return p;
                }
                case RAIL -> {
                    return Part.FENCE;
                }
                default -> {
                }
            }
            if (!inside || wallX || wallZ || off == 0 || off == 5 || off >= 10) {
                return p;
            }
            int fl = off <= 4 ? 0 : 1;
            int o = off <= 4 ? off : off - 5;
            if (fl == 0) {
                if (hz == HD - 2 && hx >= 5 && hx <= 8) {
                    return p;                                               // the stairs
                }
                return ground5(house, hx, o, hz);
            }
            if ((o == 1 && hz == HD - 3 && hx >= 6 && hx <= 8) || (o == 1 && hz == HD - 2 && hx == 5)) {
                return Part.FENCE;                                          // banister
            }
            if (hz == HD - 2 && hx >= 6 && hx <= 8) {
                return Part.AIR;                                            // stairwell
            }
            return upper5(house, hx, o, hz);
        }

        Part ground5(int house, int hx, int o, int hz) {
            // kitchen along the west wall
            if (hx == 1 && hz >= 5 && hz <= 9) {
                if (hz == 9) {
                    return o == 1 ? Part.FRIDGE_LO : o == 2 ? Part.FRIDGE_HI : Part.AIR;
                }
                if (o == 1) {
                    return hz == 6 ? Part.SINK_E : hz == 7 ? Part.STOVE_E : Part.COUNTER_E;
                }
                return o == 3 && (hz == 5 || hz == 8) ? Part.WALL_CABINET_E : Part.AIR;
            }
            // dining
            if (hx == 3 && (hz == 2 || hz == 3)) {
                return o == 1 ? Part.DINING_TABLE : o == 4 && hz == 2 ? Part.PENDANT : Part.AIR;
            }
            if ((hx == 2 || hx == 4) && (hz == 2 || hz == 3)) {
                return o == 1 ? (hx == 2 ? Part.CHAIR_E : Part.CHAIR_W) : Part.AIR;
            }
            if (hx == 1 && hz == 1) {
                return o == 1 ? Part.FLOOR_LAMP_LO : o == 2 ? (hh(4, house) < 0.15 ? Part.FLOOR_LAMP_ON : Part.FLOOR_LAMP_HI) : Part.AIR;
            }
            if (hx == 5 && hz == 1) {
                return o == 1 ? Part.PLANT : Part.AIR;
            }
            // living room
            if (hx == 7 && hz >= 4 && hz <= 6) {
                return o == 1 ? (hz == 4 ? Part.SOFA_0 : hz == 5 ? Part.SOFA_1 : Part.SOFA_2) : Part.AIR;
            }
            if (hx == 9 && hz == 5) {
                return o == 1 ? Part.COFFEE_TABLE : o == 4 ? Part.PENDANT : Part.AIR;
            }
            if (hx == 11 && hz == 5) {
                return o == 1 ? Part.TV_CABINET_W : o == 2 ? Part.CRT_TV_W : Part.AIR;
            }
            if (hx == 9 && hz == 2) {
                return o == 1 ? Part.ARMCHAIR_N : Part.AIR;
            }
            if (hx == 11 && (hz == 8 || hz == 9)) {
                return o == 1 ? Part.BOOKCASE_LO : o == 2 ? Part.BOOKCASE_HI : Part.AIR;
            }
            if (hx == 11 && hz == 1) {
                return o == 1 ? Part.FLOOR_LAMP_LO : o == 2 ? Part.FLOOR_LAMP_HI : Part.AIR;
            }
            if (o == 3 && hz == 1 && (hx == 8 || hx == 10)) {
                return hx == 8 ? Part.PICTURE_S0 : Part.PICTURE_S1;
            }
            if (o == 1 && hx >= 8 && hx <= 10 && hz >= 4 && hz <= 6) {
                return Part.RUG;
            }
            return Part.AIR;
        }

        Part upper5(int house, int hx, int o, int hz) {
            if ((hx == 1 || hx == 2) && (hz == 1 || hz == 2)) {
                return o == 1 ? (hz == 1 ? Part.BED_HEAD : Part.BED_FOOT) : Part.AIR;
            }
            if (hx == 3 && hz == 1) {
                return o == 1 ? Part.NIGHTSTAND : Part.AIR;
            }
            if (hx == 1 && (hz == 5 || hz == 8)) {
                return o == 1 ? Part.WARDROBE_LO_E : o == 2 ? Part.WARDROBE_HI_E : Part.AIR;
            }
            if (o == 1 && (hx == 2 || hx == 3) && (hz == 4 || hz == 5)) {
                return Part.RUG;
            }
            if (hx == 11 && (hz == 1 || hz == 2)) {
                return o == 1 ? (hz == 1 ? Part.BED_HEAD : Part.BED_FOOT) : Part.AIR;
            }
            if (hx == 8 && hz == 1) {
                return o == 1 ? Part.DESK_S : Part.AIR;
            }
            if (hx == 8 && hz == 2) {
                return o == 1 ? Part.CHAIR_N : Part.AIR;
            }
            if (hx == 11 && hz == 5) {
                return o == 1 ? Part.WARDROBE_LO_W : o == 2 ? Part.WARDROBE_HI_W : Part.AIR;
            }
            if (hz == 9 && (hx == 10 || hx == 11)) {
                return o == 1 ? (hx == 10 ? Part.TUB_0 : Part.TUB_1) : Part.AIR;
            }
            if (hx == 11 && hz == 8) {
                return o == 1 ? Part.TOILET_W : Part.AIR;
            }
            if (hx == 5 && hz == 1) {
                return o == 1 ? Part.PLANT : Part.AIR;
            }
            if (o == 4 && hx == 6 && hz == 4) {
                return Part.PENDANT;
            }
            if (o == 3 && hz == 9 && hx == 2) {
                return Part.PICTURE_N2;
            }
            if (o == 3 && hz == 1 && hx == 10) {
                return Part.PICTURE_S0;
            }
            if (o == 3 && hz == 9 && hx == 4) {
                return Part.PICTURE_N3;
            }
            return Part.AIR;
        }

        Part parkLot(int ax, int off, int az) {
            if (az <= 7) {
                return lot(ax, off, az);
            }
            if (off == 0) {
                return ax >= 5 && ax <= 9 && az >= 13 && az <= 17 ? Part.SAND : Part.LAWN;
            }
            if (off == 1 && ax == 0) {
                return Part.FENCE;
            }
            if ((ax == 16 || ax == 20) && az == 16 && off <= 4) {           // swing frame
                return Part.POST;
            }
            if (off == 4 && az == 16 && ax > 16 && ax < 20) {
                return Part.RAIL;
            }
            if (az == 16 && (ax == 17 || ax == 19) && (off == 2 || off == 3)) {
                return Part.CHAIN;
            }
            if (az == 16 && (ax == 17 || ax == 19) && off == 1) {
                return Part.SEAT;
            }
            if (off == 1 && az == 24 && ax >= 4 && ax <= 7) {
                return Part.SOFA;                                           // bench
            }
            int dx = ax - 23;
            int dz = az - 27;
            if (dx == 0 && dz == 0 && off <= 4) {
                return Part.TRUNK;
            }
            if (off >= 4 && off <= 7 && dx * dx + dz * dz + (off - 5) * (off - 5) * 2 <= 7) {
                return Part.LEAVES;
            }
            return Part.AIR;
        }

        /** Two-storey house: ground floor 1–4, upper floor 5 (floor) / 6–9, attic 10, gable roof from 11. */
        Part house2(int house, int hx, int off, int hz) {
            boolean inside = hx >= 0 && hx < HW;
            int mid = HD / 2;
            int roofOff = 11 + Math.min(hz, HD - 1 - hz);
            if (hx == 10 && hz == 7 && off >= 10 && off <= 18) {
                return Part.CHIMNEY;
            }
            if (off == roofOff) {
                return hz < mid ? Part.ROOF_S : hz > mid ? Part.ROOF_N : Part.ROOF;
            }
            if (!inside) {
                return off == 0 ? null : off < roofOff ? null : null;
            }
            if (off == 0) {
                return Part.H_FLOOR;
            }
            boolean wallX = hx == 0 || hx == HW - 1;
            boolean wallZ = hz == 0 || hz == HD - 1;
            boolean boarded = hh(2, house) < 0.25;
            if (off == 5) {
                if (!wallX && !wallZ && hz == HD - 2 && hx >= 6 && hx <= 8) {
                    return Part.AIR;                                        // stairwell
                }
                return Part.H_ATTIC;
            }
            if (off == 10) {
                return Part.H_ATTIC;
            }
            if (off > 10) {
                if (off < roofOff && wallX) {
                    return Part.H_WALL;
                }
                return off < roofOff ? Part.AIR : null;
            }
            int fl = off <= 4 ? 0 : 1;
            int o = off <= 4 ? off : off - 5;                               // 1–4 on both floors
            if (wallX && wallZ) {
                return Part.H_CORNER;
            }
            if (wallZ) {
                if (fl == 0 && hz == 0 && hx == 6 && o <= 2) {
                    boolean open = hh(3, house) < 0.3;
                    return o == 1 ? (open ? Part.DOOR_OPEN_LO : Part.DOOR_LO) : (open ? Part.DOOR_OPEN_HI : Part.DOOR_HI);
                }
                if ((o == 2 || o == 3) && (hx == 2 || hx == 3 || hx == 9 || hx == 10)) {
                    return boarded ? Part.BOARD : Part.GLASS;
                }
                return Part.H_WALL;
            }
            if (wallX) {
                if ((o == 2 || o == 3) && (hz == 3 || hz == 4 || hz == 6 || hz == 7)) {
                    return boarded ? Part.BOARD : Part.GLASS;
                }
                return Part.H_WALL;
            }
            if (fl == 0) {
                if (hz == HD - 2 && hx >= 5 && hx <= 8) {                   // the stairs up
                    int k = hx - 4;
                    return o == k ? Part.STAIR_E : o < k ? Part.H_ATTIC : Part.AIR;
                }
                if (hx == 1 && hz == 1 && o == 2 && hh(4, house) < 0.15) {
                    return Part.LANTERN;                                    // someone left a light on
                }
                Part p = house(hx, off, hz);
                return p == Part.SHELF && hx > 3 ? Part.AIR : p;
            }
            // upper floor
            if (o == 1 && hz == HD - 3 && hx >= 6 && hx <= 8) {
                return Part.RAIL;
            }
            if (o == 1 && hz == HD - 2 && hx == 5) {
                return Part.RAIL;
            }
            if (o == 1 && hz == 1 && (hx == 2 || hx == 3 || hx == 9 || hx == 10)) {
                return Part.BED;
            }
            if (hx == 11 && hz >= 4 && hz <= 6 && o <= 2) {
                return Part.WARDROBE;
            }
            if (o == 1 && hx == 1 && hz == 7) {
                return Part.TABLE_LEG;
            }
            if (o == 2 && hx == 1 && hz == 7) {
                return hh(5, house) < 0.2 ? Part.LANTERN : Part.LAMP;
            }
            if (o == 1 && hx >= 4 && hx <= 8 && hz >= 3 && hz <= 6) {
                return Part.CARPET;
            }
            return Part.AIR;
        }
    }

    /** Block of a lot at lot-local (ax, off, az); identical for all 20 lots. */
    static Part lot(int ax, int off, int az) {
        if (az <= 5) {
            if (off != 0) {
                return Part.AIR;
            }
            return az == 3 && (ax % 8) < 4 ? Part.LINE : Part.STREET;
        }
        if (az <= 7) {
            return off == 0 ? Part.SIDEWALK : Part.AIR;
        }
        int hx = ax - HX0;
        int hz = az - HZ0;
        if (hx >= -1 && hx <= HW && hz >= 0 && hz < HD) {
            Part h = house(hx, off, hz);
            if (h != null) {
                return h;
            }
        }
        if (off == 0) {
            if (ax == HX0 + 6 && az >= 8 && az < HZ0) {
                return Part.PATH;
            }
            return Part.LAWN;
        }
        if (off == 1 && ax == 0) {
            return Part.FENCE;
        }
        return Part.AIR;
    }

    /** House-local block, or null for "lot surface" (lawn/air around the house). */
    static Part house(int hx, int off, int hz) {
        boolean inside = hx >= 0 && hx < HW;
        // Roof: gable along x, rising from the front (hz 0) and back (hz 10) to the ridge (hz 5)
        int mid = HD / 2;
        int roofOff = 6 + Math.min(hz, HD - 1 - hz);
        if (hx == 10 && hz == 7 && off >= 5 && off <= 13) {
            return Part.CHIMNEY;
        }
        if (off == roofOff) {
            return hz < mid ? Part.ROOF_S : hz > mid ? Part.ROOF_N : Part.ROOF;
        }
        if (!inside) {
            return null;
        }
        if (off == 0) {
            return Part.H_FLOOR;
        }
        if (off == 5) {
            return Part.H_ATTIC;
        }
        boolean wallX = hx == 0 || hx == HW - 1;
        boolean wallZ = hz == 0 || hz == HD - 1;
        if (off > 5) {
            if (off < roofOff && wallX) {
                return Part.H_WALL; // gable
            }
            return off < roofOff ? Part.AIR : null;
        }
        // Walls (off 1..4)
        if (wallX && wallZ) {
            return Part.H_CORNER;
        }
        if (wallZ) {
            if (hz == 0 && hx == 6) {
                return off == 1 ? Part.DOOR_LO : off == 2 ? Part.DOOR_HI : Part.H_WALL;
            }
            if ((off == 2 || off == 3) && (hx == 2 || hx == 3 || hx == 9 || hx == 10)) {
                return Part.GLASS;
            }
            return Part.H_WALL;
        }
        if (wallX) {
            if ((off == 2 || off == 3) && (hz == 3 || hz == 4 || hz == 6 || hz == 7)) {
                return Part.GLASS;
            }
            return Part.H_WALL;
        }
        // Furnishing (identical in every house)
        if (hz == HD - 2 && hx >= 1 && hx <= 3 && off <= 3) {
            return Part.SHELF;
        }
        if (hx == 9 && hz == HD - 2) {
            return off == 1 ? Part.TV_STAND : off == 2 ? Part.TV : Part.AIR;
        }
        if (hz == 6 && hx >= 8 && hx <= 10 && off == 1) {
            return Part.SOFA;
        }
        if (hx == 3 && hz == 4) {
            return off == 1 ? Part.TABLE_LEG : off == 2 ? Part.TABLE_TOP : Part.AIR;
        }
        if (hx == 11 && hz == 1) {
            return off == 1 ? Part.BED : Part.AIR;
        }
        if (off == 1 && hx >= 7 && hx <= 11 && hz >= 7 && hz <= 8 && !(hx == 9 && hz == HD - 2)) {
            return Part.CARPET;
        }
        if (hx == 1 && hz == 1 && off <= 2) {
            return off == 1 ? Part.TABLE_LEG : Part.LAMP;
        }
        return Part.AIR;
    }

    private final OfficePlanner p;
    private final PlanCache<Optional<Site>> cache = new PlanCache<>(16);

    public Neighbourhood(OfficePlanner p) {
        this.p = p;
    }

    public Site site(int rx, int rz) {
        if (Megastructures.kindOf(p, rx, rz) != Megastructures.Kind.NEIGHBOURHOOD) {
            return null;
        }
        long key = ((long) rx << 32) ^ (rz & 0xFFFFFFFFL);
        return cache.get(key, () -> Optional.ofNullable(build(rx, rz))).orElse(null);
    }

    private Site build(int rx, int rz) {
        boolean modern = p.cfg.modern();
        int[] range = Megastructures.storeyRange(p, modern ? STOREYS : LEGACY_STOREYS);
        if (range[1] <= range[0]) {
            return null;
        }
        Hashing.Rng rng = new Hashing.Rng(Hashing.hash(p.seed, rx, rz, 0x9102, 0));
        int s0 = rng.range(range[0], range[1]);
        Site made = new Site(rx, rz, s0, p.floorY(s0), p.seed, modern, p.cfg.v5());
        made.city = made.natural && p.cfg.v10();
        return made;
    }

    public boolean overlaps(int rx, int rz, Room r) {
        if (r == null) {
            return false;
        }
        Site s = site(rx, rz);
        return s != null && Megastructures.overlapsBand(r, s.s0, s.storeys);
    }

    public boolean contains(int x, int y, int z) {
        int rx = p.regionOf(x);
        int rz = p.regionOf(z);
        Site s = site(rx, rz);
        if (s == null || !s.inBand(y)) {
            return false;
        }
        return x - rx * p.regionBlocks != 0 && z - rz * p.regionBlocks != 0;
    }

    /** World-independent house helpers. */
    public static int houseCount() {
        return COLS * ROWS;
    }

    public static boolean hasResident(int house) {
        return house % 3 == 2;
    }

    /** Region-local x of the house's local origin. */
    public static int houseX(int house) {
        return LOT_X0 + (house % COLS) * LOT_W + HX0;
    }

    public static int houseZ(int house) {
        return LOT_Z0 + (house / COLS) * LOT_D + HZ0;
    }

    public Resident resident(Site s, int house) {
        double u = Hashing.unit(Hashing.hash(p.seed, s.rx, s.rz, 0x9105, house));
        if (u < 0.35) {
            return Resident.SMILER;
        }
        if (u < 0.55) {
            return Resident.HEADLESS_WARDEN;
        }
        if (u < 0.90) {
            return Resident.HOUND;
        }
        return Resident.COLONY;
    }

    /** Region-local street spots (walk level) for roaming creatures. */
    public static int[] streetSpot(Hashing.Rng rng) {
        int r = rng.nextInt(ROWS + 1);
        int lz = r < ROWS ? LOT_Z0 + r * LOT_D + 2 : LOT_Z0 + ROWS * LOT_D + 2;
        int lx = rng.range(6, W - 6);
        return new int[]{lx, lz};
    }
}
