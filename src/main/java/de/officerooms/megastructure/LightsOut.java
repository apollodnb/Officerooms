package de.officerooms.megastructure;

import de.officerooms.core.Hashing;
import de.officerooms.room.OfficePlanner;
import de.officerooms.room.PlanCache;
import de.officerooms.room.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 0.45.0: Lights Out (worlds from 0.45.0 on, content version 4). Four office storeys of a region (160 × 160 blocks,
 * 24 high) become a pitch-black industrial yard under a black ceiling, lit only by floodlights on poles.
 *
 * <ul>
 *     <li>A covered <b>perimeter walkway</b> (always lit, the safe side) runs around it behind a chain-link fence. The
 *     office doors of the outer ring open onto it (ground storey only). Four gates (one per side) lead into the yard;
 *     next to each hangs the old works sign with the rules.</li>
 *     <li>Two roads cross the yard and end at the <b>shift office</b> in the middle: a brick building of two floors
 *     with the loudspeaker console upstairs and the vault (security door, level 2) downstairs.</li>
 *     <li>The four quarters hold a warehouse with racks, a container yard or a tank farm (from the hash).</li>
 * </ul>
 * The loudspeakers cycle GO / WAIT / STOP ({@link LightsOutEvents}); at STOP every lamp of the yard goes out.
 *
 * <p>Region-local coordinates are mirrored at 80: {@code m = min(l, 160 - l)}, so {@code m} runs 1..80 from the edge
 * to the centre on both axes.</p>
 */
public final class LightsOut {

    public static final int STOREYS = 4;
    public static final int H = 24;
    static final int W = 160;
    public static final int PERIM0 = 3;
    public static final int FENCE = 9;
    public static final int YARD0 = 10;
    /** Covered walkway: floor 0, ceiling 6 (lamps), solid above. */
    public static final int PERIM_ROOF = 6;
    /** Roads (mirrored coordinate), both axes. */
    public static final int ROAD0 = 72;
    /** Shift office: m >= OFFICE0 on both axes. */
    public static final int OFFICE0 = 66;
    public static final int OFFICE_UP = 7;
    public static final int OFFICE_ROOF = 14;
    /** Gate opening in the fence (other coordinate). */
    public static final int GATE0 = 76;
    public static final int GATE1 = 84;
    /** Vault on the ground floor of the shift office (region-local). */
    public static final int VAULT0 = 86;
    public static final int VAULT1 = 93;
    public static final int VAULT_DOOR_X = 86;
    public static final int VAULT_DOOR_Z = 89;

    // quarter kinds
    public static final int WAREHOUSE = 0, CONTAINERS = 1, TANKS = 2;

    public enum Part {
        AIR, OFFICE, RING, SOLID, PERIM_FLOOR, PERIM_CEIL, PERIM_LAMP, FENCE, ASPHALT, LINE, LOT, CRACK, VOID_CEIL,
        POLE, LAMP, BRICK, BUILDING_FLOOR, WINDOW, STAIRS, VAULT_WALL, SHED_WALL, SHED_ROOF, SHED_FLOOR, CRATE, RACK, SHELF,
        CONT_RED, CONT_BLUE, CONT_GREEN, CONT_ORANGE, CONT_GRAY, TANK, PIPE,
        // 0.46.0: the cavern
        ROCK, ROCK_DARK, ROCK_TUFF, RUBBLE, PUDDLE, PLATE, HAZARD, MACHINE, VENT, GAUGES, CONVEYOR, TANK_BAND, CATWALK, RAILING,
        STEEL, PIPES, CHAIN, CAVE_SOLID
    }

    /** 0.46.0: the cavern is six storeys high. */
    public static final int CAVE_STOREYS = 6;
    public static final int CAVE_H = CAVE_STOREYS * 6;

    static int mirror(int v) {
        return v <= 80 ? v : W - v;
    }

    public static final class Site {
        public final int rx;
        public final int rz;
        public final int s0;
        public final int yBase;
        final long seed;
        private List<int[]> lamps;
        /** 0.46.0: a huge underground cavern with machines (content version 5) instead of the open yard. */
        public final boolean cave;
        /** Height in blocks (24, or 36 for the cavern). */
        public final int h;
        public final int storeys;

        Site(int rx, int rz, int s0, int yBase, long seed, boolean cave) {
            this.cave = cave;
            this.storeys = cave ? CAVE_STOREYS : STOREYS;
            this.h = storeys * 6;
            this.rx = rx;
            this.rz = rz;
            this.s0 = s0;
            this.yBase = yBase;
            this.seed = seed;
        }

        public boolean inBand(int y) {
            return y >= yBase && y < yBase + h;
        }

        public double h(int salt, int a, int b) {
            return Hashing.unit(Hashing.hash(seed, rx, rz, salt, a * 4096 + b));
        }

        /** Kind of quarter q (0 NW, 1 NE, 2 SW, 3 SE). One quarter is always a warehouse. */
        public int quarter(int q) {
            int shift = (int) (h(0xB001, 0, 0) * 4);
            int[] kinds = {WAREHOUSE, CONTAINERS, TANKS, WAREHOUSE};
            return kinds[(q + shift) & 3];
        }

        public static int quarterOf(int lx, int lz) {
            return (lx < 80 ? 0 : 1) + (lz < 80 ? 0 : 2);
        }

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

        /** Whether (lx, lz) is on the yard side of the fence (gates and fence excluded). */
        public static boolean yard(int lx, int lz) {
            return mirror(lx) >= YARD0 && mirror(lz) >= YARD0;
        }

        /** Whether (lx, lz) lies on the covered walkway (the safe side). */
        public static boolean walkway(int lx, int lz) {
            int m = Math.min(mirror(lx), mirror(lz));
            return m >= PERIM0 && m < FENCE;
        }

        public Part part(int lx, int off, int lz, boolean ringDoor) {
            if (lx == 0 || lz == 0) {
                return Part.OFFICE;
            }
            int mx = mirror(lx);
            int mz = mirror(lz);
            int m = Math.min(mx, mz);
            if (ringSide(lx, lz) >= 0) {
                if (off >= 1 && off <= 3 && ringDoor && off < 6) {
                    return Part.AIR;
                }
                return off == 0 ? Part.PERIM_FLOOR : Part.RING;
            }
            if (m < FENCE) {                                         // covered walkway
                if (off == 0) {
                    return Part.PERIM_FLOOR;
                }
                if (off < PERIM_ROOF) {
                    return Part.AIR;
                }
                if (off == PERIM_ROOF) {
                    int along = mx == m ? lz : lx;
                    return m == 5 && along % 6 == 3 ? Part.PERIM_LAMP : Part.PERIM_CEIL;
                }
                return Part.SOLID;
            }
            if (m == FENCE) {
                int along = mx == m ? lz : lx;
                boolean gate = along >= GATE0 && along < GATE1;
                if (off == 0) {
                    return Part.PERIM_FLOOR;
                }
                if (off < PERIM_ROOF) {
                    return gate ? Part.AIR : Part.FENCE;
                }
                return Part.SOLID;
            }
            if (cave) {
                return cavePart(lx, off, lz, mx, mz);
            }
            // the yard
            if (off == H - 1) {
                return Part.VOID_CEIL;
            }
            if (mx >= OFFICE0 && mz >= OFFICE0) {
                return office(lx, off, lz, mx, mz);
            }
            boolean road = mx >= ROAD0 || mz >= ROAD0;
            if (off == 0) {
                return road ? roadFloor(lx, lz, mx, mz) : lot(lx, lz);
            }
            if (road) {
                return pole(lx, off, lz, mx, mz, true);
            }
            int q = quarterOf(lx, lz);
            Part p = switch (quarter(q)) {
                case WAREHOUSE -> warehouse(lx, off, lz, mx, mz);
                case CONTAINERS -> containers(off, mx, mz, q);
                default -> tanks(off, mx, mz);
            };
            if (p == Part.AIR) {
                return pole(lx, off, lz, mx, mz, false);
            }
            return p;
        }

        private Part roadFloor(int lx, int lz, int mx, int mz) {
            if (mx >= ROAD0 && mz >= ROAD0) {
                return Part.ASPHALT;
            }
            // dashed centre line (lx or lz = 80), plus solid edge lines
            int along = mx >= ROAD0 ? lz : lx;
            int across = mx >= ROAD0 ? lx : lz;
            if (across == 80 && (along / 3) % 2 == 0) {
                return Part.LINE;
            }
            if (mirror(across) == ROAD0) {
                return Part.LINE;
            }
            return h(0xB010, lx, lz) < 0.03 ? Part.CRACK : Part.ASPHALT;
        }

        private Part lot(int lx, int lz) {
            double u = h(0xB011, lx, lz);
            return u < 0.05 ? Part.CRACK : Part.LOT;
        }

        /** Floodlight poles: along the roads every 12 blocks, and at the corners of each quarter. */
        private Part pole(int lx, int off, int lz, int mx, int mz, boolean road) {
            boolean at;
            if (road) {
                int across = mx >= ROAD0 ? mz : mx;
                int along = mx >= ROAD0 ? lz : lx;
                at = (mx >= ROAD0) != (mz >= ROAD0) && across == ROAD0 && along % 12 == 6 && mirror(along) < OFFICE0 - 2;
            } else {
                at = (mx == 12 || mx == 37 || mx == 62) && (mz == 12 || mz == 37 || mz == 62)
                        && !(quarter(quarterOf(lx, lz)) == WAREHOUSE && mx >= SHED0 && mx <= SHED1 && mz >= SHED0 && mz <= SHED1);
            }
            if (!at) {
                return Part.AIR;
            }
            if (off <= 6) {
                return Part.POLE;
            }
            return off == 7 ? Part.LAMP : Part.AIR;
        }

        // --- the shift office ------------------------------------------------------------------------------------

        private Part office(int lx, int off, int lz, int mx, int mz) {
            boolean wall = mx == OFFICE0 || mz == OFFICE0;
            if (off > OFFICE_ROOF) {
                return Part.AIR;
            }
            if (off == OFFICE_ROOF) {
                return wall ? Part.BRICK : (mx % 6 == 1 && mz % 6 == 1 ? Part.LAMP : Part.BUILDING_FLOOR);
            }
            if (wall) {
                int along = mx == OFFICE0 ? lz : lx;
                if (off == 0 || off == OFFICE_UP) {
                    return Part.BRICK;
                }
                if (mirror(along) >= 79 && off >= 1 && off <= 3) {
                    return Part.AIR;                                   // doors in the middle of each side
                }
                int o = off % OFFICE_UP;
                boolean byVault = lx >= VAULT0 - 1 && lz >= VAULT0 - 1 && off < OFFICE_UP;
                if (!byVault && (o == 2 || o == 3 || o == 4) && along % 4 != 0 && mirror(along) > OFFICE0 + 1 && mirror(along) < 77) {
                    return Part.WINDOW;
                }
                return Part.BRICK;
            }
            if (off == 0) {
                return Part.BUILDING_FLOOR;
            }
            // stairs to the upper floor along the west wall (lx 68–69, rising south from lz 70)
            if (lx >= 68 && lx <= 69 && lz >= 70 && lz <= 76) {
                int step = lz - 70 + 1;
                if (off == step) {
                    return Part.STAIRS;
                }
                if (off < step) {
                    return Part.BRICK;
                }
                if (off == OFFICE_UP) {
                    return Part.AIR;
                }
            }
            if (off == OFFICE_UP) {
                return mx % 6 == 1 && mz % 6 == 1 ? Part.LAMP : Part.BUILDING_FLOOR;
            }
            // the vault (ground floor, south-east corner)
            if (off < OFFICE_UP && lx >= VAULT0 && lx <= VAULT1 && lz >= VAULT0 && lz <= VAULT1) {
                if (lx == VAULT0 || lz == VAULT0) {
                    if (lx == VAULT_DOOR_X && lz == VAULT_DOOR_Z && off <= 2) {
                        return Part.AIR;                               // the security door goes here
                    }
                    return Part.VAULT_WALL;
                }
                return off == 6 ? Part.VAULT_WALL : Part.AIR;
            }
            return Part.AIR;
        }

        // --- the quarters ------------------------------------------------------------------------------------------

        static final int SHED0 = 16, SHED1 = 59, SHED_H = 14;

        private Part warehouse(int lx, int off, int lz, int mx, int mz) {
            if (mx < SHED0 || mx > SHED1 || mz < SHED0 || mz > SHED1) {
                return Part.AIR;
            }
            boolean wall = mx == SHED0 || mx == SHED1 || mz == SHED0 || mz == SHED1;
            if (off > SHED_H) {
                return Part.AIR;
            }
            if (off == SHED_H) {
                return !wall && (mx - SHED0) % 8 == 4 && (mz - SHED0) % 8 == 4 ? Part.LAMP : Part.SHED_ROOF;
            }
            if (wall) {
                boolean xFace = mx == SHED1;                          // faces towards a road
                boolean zFace = mz == SHED1;
                int along = (mx == SHED0 || mx == SHED1) ? mz : mx;
                if ((xFace || zFace) && along >= 34 && along <= 41 && off <= 7) {
                    return Part.AIR;                                   // big roller doors, left open
                }
                if (!xFace && !zFace && along >= 36 && along <= 38 && off <= 3) {
                    return Part.AIR;                                   // small back doors
                }
                return Part.SHED_WALL;
            }
            // racks: rows along x, aisles between
            int a = mx - SHED0;
            int b = mz - SHED0;
            if (a >= 4 && a <= 39 && (a < 17 || a > 24) && b >= 4 && b <= 39 && b % 6 >= 4) {
                if (a % 4 == 0) {
                    return off <= 9 ? Part.RACK : Part.AIR;
                }
                if (off == 3 || off == 6 || off == 9) {
                    return Part.SHELF;                                 // a top slab: the crates above stand on it
                }
                int top = (int) (h(0xB020, lx, lz) * 3);
                int level = off < 3 ? 0 : off < 6 ? 1 : 2;
                int start = level == 0 ? 1 : level * 3 + 1;
                return off >= start && off <= start + top - 1 && h(0xB021 + level, lx, lz) < 0.55 ? Part.CRATE : Part.AIR;
            }
            return Part.AIR;
        }

        private Part containers(int off, int mx, int mz, int q) {
            // stacks of 7 x 3 containers, 3 high each, up to three stacked; lanes in between
            int[] xs = {14, 23, 32, 41, 50};
            int[] zs = {14, 19, 26, 31, 38, 43, 50, 55};
            for (int i = 0; i < xs.length; i++) {
                if (mx < xs[i] || mx > xs[i] + 6) {
                    continue;
                }
                for (int j = 0; j < zs.length; j++) {
                    if (mz < zs[j] || mz > zs[j] + 2) {
                        continue;
                    }
                    int id = q * 100 + i * 10 + j;
                    int stack = 1 + (int) (h(0xB030, id, 0) * 3.2);
                    if (h(0xB031, id, 0) < 0.12) {
                        return Part.AIR;                               // a gap in the rows
                    }
                    int level = (off - 1) / 3;
                    if (level >= stack) {
                        return Part.AIR;
                    }
                    int col = (int) (h(0xB032, id, level) * 5);
                    return switch (col) {
                        case 0 -> Part.CONT_RED;
                        case 1 -> Part.CONT_BLUE;
                        case 2 -> Part.CONT_GREEN;
                        case 3 -> Part.CONT_ORANGE;
                        default -> Part.CONT_GRAY;
                    };
                }
            }
            return Part.AIR;
        }

        private Part tanks(int off, int mx, int mz) {
            int[][] centres = {{26, 26}, {26, 50}, {50, 26}, {50, 50}};
            for (int[] c : centres) {
                int dx = mx - c[0];
                int dz = mz - c[1];
                int d2 = dx * dx + dz * dz;
                if (d2 <= 49 && off <= 16) {
                    return Part.TANK;
                }
            }
            // pipes between the tanks at height 5
            if (off == 5 && ((mx == 26 || mx == 50) && mz >= 26 && mz <= 50 || (mz == 26 || mz == 50) && mx >= 26 && mx <= 50)) {
                return Part.PIPE;
            }
            if (off >= 1 && off <= 4 && (mx == 38 && mz % 12 == 2 && mz >= 26 && mz <= 50 || mz == 38 && mx % 12 == 2 && mx >= 26 && mx <= 50)) {
                return Part.PIPE;                                      // pipe supports
            }
            return Part.AIR;
        }


        // --- 0.46.0: the cavern ---------------------------------------------------------------------------------------

        private double corner(int gx, int gz, int salt) {
            return Hashing.unit(Hashing.hash(seed, rx * 7919L + rz, 0xB400 + salt, gx, gz));
        }

        /** Smooth value noise 0..1 on a grid of {@code g} blocks. */
        double noise(int lx, int lz, int g, int salt) {
            int gx = Math.floorDiv(lx, g);
            int gz = Math.floorDiv(lz, g);
            double fx = (lx - gx * g) / (double) g;
            double fz = (lz - gz * g) / (double) g;
            fx = fx * fx * (3 - 2 * fx);
            fz = fz * fz * (3 - 2 * fz);
            double a = corner(gx, gz, salt) + (corner(gx + 1, gz, salt) - corner(gx, gz, salt)) * fx;
            double b = corner(gx, gz + 1, salt) + (corner(gx + 1, gz + 1, salt) - corner(gx, gz + 1, salt)) * fx;
            return a + (b - a) * fz;
        }

        /** Lowest rock offset of the cavern ceiling over (lx, lz). */
        int ceilingBottom(int lx, int lz, int mx, int mz) {
            int m = Math.min(mx, mz);
            double depth = 3 + noise(lx, lz, 9, 1) * 6 + noise(lx, lz, 4, 2) * 2;
            depth += Math.max(0, 17 - m) * 1.6;                               // the cave walls slope down to the fence
            int bottom = h - 1 - (int) depth;
            double u = h(0xB401, lx, lz);
            if (u < 0.025 && m > 14) {                                        // stalactites
                bottom -= 2 + (int) (h(0xB402, lx, lz) * 6);
            }
            boolean central = mx >= OFFICE0 - 4 && mz >= OFFICE0 - 4;
            return Math.max(bottom, central ? OFFICE_ROOF + 6 : 25);
        }

        private Part rock(int lx, int off, int lz) {
            double v = noise(lx + off * 3, lz - off * 2, 6, 3);
            return v < 0.33 ? Part.ROCK_DARK : v < 0.66 ? Part.ROCK : Part.ROCK_TUFF;
        }

        /** Rock pillars from the floor to the ceiling (mirrored spots, away from the machines). */
        private boolean pillar(int off, int mx, int mz) {
            int[][] spots = {{64, 24}, {24, 64}, {64, 48}, {48, 64}, {13, 38}, {38, 13}};
            for (int[] c : spots) {
                double r = 2.4 + 0.7 * Math.sin(off * 0.45 + c[0]) + Math.max(0, 3 - off) * 0.8 + Math.max(0, off - (h - 6)) * 0.9;
                double dx = mx - c[0];
                double dz = mz - c[1];
                if (dx * dx + dz * dz <= r * r) {
                    return true;
                }
            }
            return false;
        }

        Part cavePart(int lx, int off, int lz, int mx, int mz) {
            if (off >= ceilingBottom(lx, lz, mx, mz)) {
                return rock(lx, off, lz);
            }
            if (pillar(off, mx, mz)) {
                return rock(lx, off, lz);
            }
            if (mx >= OFFICE0 && mz >= OFFICE0) {
                return office(lx, off, lz, mx, mz);
            }
            boolean road = mx >= ROAD0 || mz >= ROAD0;
            if (road) {
                if (off == 0) {
                    if (mx >= ROAD0 && mz >= ROAD0) {
                        return Part.PLATE;
                    }
                    int across = mx >= ROAD0 ? mx : mz;
                    return across == ROAD0 ? Part.HAZARD : Part.PLATE;
                }
                Part pl = pole(lx, off, lz, mx, mz, true);
                return pl == Part.POLE ? Part.STEEL : pl;
            }
            int q = quarterOf(lx, lz);
            int kind = quarter(q);
            Part p = kind == WAREHOUSE ? machines(lx, off, lz, mx, mz) : kind == CONTAINERS ? containers(off, mx, mz, q) : caveTanks(off, mx, mz);
            if (off == 0) {
                if (p != Part.AIR) {
                    return p;
                }
                double u = h(0xB410, lx, lz);
                if (u < 0.015) {
                    return Part.PUDDLE;
                }
                return u < 0.25 ? Part.RUBBLE : rock(lx, 0, lz);
            }
            if (p != Part.AIR) {
                return p;
            }
            // rock mounds on free floor, chains and cables hanging from the ceiling
            if (off <= 2 && cavePartFree(lx, lz, mx, mz, q, kind)) {
                double v = noise(lx, lz, 5, 4);
                int mound = v > 0.8 ? 2 : v > 0.64 ? 1 : 0;
                if (off <= mound) {
                    return off == mound && h(0xB411, lx, lz) < 0.3 ? Part.RUBBLE : rock(lx, off, lz);
                }
            }
            int cb = ceilingBottom(lx, lz, mx, mz);
            if (h(0xB412, lx, lz) < 0.012 && off >= cb - 1 - (int) (h(0xB413, lx, lz) * 7)) {
                return Part.CHAIN;
            }
            return pole(lx, off, lz, mx, mz, false) == Part.LAMP ? Part.LAMP : pole(lx, off, lz, mx, mz, false) == Part.POLE ? Part.STEEL : Part.AIR;
        }

        private boolean cavePartFree(int lx, int lz, int mx, int mz, int q, int kind) {
            for (int o = 1; o <= 3; o++) {
                Part p = kind == WAREHOUSE ? machines(lx, o, lz, mx, mz) : kind == CONTAINERS ? containers(o, mx, mz, q) : caveTanks(o, mx, mz);
                if (p != Part.AIR) {
                    return false;
                }
            }
            return pole(lx, 1, lz, mx, mz, false) == Part.AIR;
        }

        static final int[] MACHINE_X = {20, 33, 46, 59};
        static final int[] MACHINE_Z = {20, 33, 46, 59};

        /** The machine hall: rows of big machines joined by conveyors, with pipes overhead. */
        private Part machines(int lx, int off, int lz, int mx, int mz) {
            for (int i = 0; i < MACHINE_X.length; i++) {
                for (int j = 0; j < MACHINE_Z.length; j++) {
                    int a = mx - MACHINE_X[i];
                    int b = mz - MACHINE_Z[j];
                    int id = i * 4 + j;
                    int hgt = 5 + (int) (h(0xB420, id, quarterOf(lx, lz)) * 4);
                    if (Math.abs(a) <= 3 && Math.abs(b) <= 2) {
                        boolean edge = Math.abs(a) == 3 || Math.abs(b) == 2;
                        if (off == 0) {
                            return Part.HAZARD;
                        }
                        if (off < hgt) {
                            if (edge && Math.abs(b) == 2 && (off == 2 || off == 3) && Math.abs(a) <= 1) {
                                return Part.GAUGES;
                            }
                            return Part.MACHINE;
                        }
                        if (off == hgt) {
                            if (a == 0 && b == 0) {
                                return Part.LAMP;                          // the red warning light on top
                            }
                            return !edge && (a + b) % 2 == 0 ? Part.VENT : edge ? Part.RAILING : Part.AIR;
                        }
                        if (a == 2 && b == 1 && off <= hgt + 7) {
                            return Part.STEEL;                             // exhaust stack
                        }
                        return Part.AIR;
                    }
                    // conveyor from this machine to the next one along x
                    if (b == 0 && a > 3 && a < 10 && i < MACHINE_X.length - 1 && off == 1) {
                        return Part.CONVEYOR;
                    }
                    if (b == 0 && a > 3 && a < 10 && i < MACHINE_X.length - 1 && off == 0) {
                        return Part.HAZARD;
                    }
                }
            }
            // overhead pipe bundles along both axes, on steel supports
            boolean pipeRow = (mz - 26) % 13 == 0 && mz >= 26 && mz <= 52 && mx >= 14 && mx <= 64;
            boolean pipeCol = (mx - 26) % 13 == 0 && mx >= 26 && mx <= 52 && mz >= 14 && mz <= 64;
            if ((pipeRow || pipeCol) && off == 11) {
                return Part.PIPES;
            }
            if (pipeRow && pipeCol && off >= 1 && off < 11) {
                return Part.STEEL;
            }
            return Part.AIR;
        }

        /** The tank farm: four big riveted tanks with a catwalk ring, joined by pipes. */
        private Part caveTanks(int off, int mx, int mz) {
            int[][] centres = {{26, 26}, {26, 50}, {50, 26}, {50, 50}};
            for (int[] c : centres) {
                int dx = mx - c[0];
                int dz = mz - c[1];
                int d2 = dx * dx + dz * dz;
                if (d2 <= 49 && off <= 18) {
                    if (off == 0) {
                        return Part.HAZARD;
                    }
                    return off == 3 || off == 13 ? Part.TANK_BAND : Part.TANK;
                }
                if (off == 19 && d2 <= 30) {
                    return dx == 0 && dz == 0 ? Part.TANK : Part.TANK;
                }
                if (off == 20 && d2 <= 9) {
                    return dx == 0 && dz == 0 ? Part.LAMP : Part.TANK;
                }
                if (off == 11 && d2 > 49 && d2 <= 72) {
                    return Part.CATWALK;
                }
                if (off == 12 && d2 > 64 && d2 <= 80) {
                    return Part.RAILING;
                }
                if (off >= 1 && off <= 10 && (d2 == 65 || d2 == 68) && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz) + 1)) {
                    return Part.STEEL;                                     // catwalk supports
                }
            }
            if (off == 6 && ((mx == 26 || mx == 50) && mz >= 26 && mz <= 50 || (mz == 26 || mz == 50) && mx >= 26 && mx <= 50)) {
                return Part.PIPES;
            }
            if (off >= 1 && off <= 5 && (mx == 38 && mz % 12 == 2 && mz >= 26 && mz <= 50 || mz == 38 && mx % 12 == 2 && mx >= 26 && mx <= 50)) {
                return Part.STEEL;
            }
            return Part.AIR;
        }

        /** World positions of every lamp of the yard (the ones that go out at STOP). Computed once. */
        public synchronized List<int[]> lamps(int regionBlocks) {
            if (lamps != null) {
                return lamps;
            }
            List<int[]> out = new ArrayList<>();
            int bx = rx * regionBlocks;
            int bz = rz * regionBlocks;
            for (int lx = YARD0; lx <= W - YARD0; lx++) {
                for (int lz = YARD0; lz <= W - YARD0; lz++) {
                    for (int off = 1; off < h - 1; off++) {
                        if (part(lx, off, lz, false) == Part.LAMP) {
                            out.add(new int[]{bx + lx, yBase + off, bz + lz});
                        }
                    }
                }
            }
            lamps = out;
            return out;
        }
    }

    private final OfficePlanner p;
    private final PlanCache<Optional<Site>> cache = new PlanCache<>(16);

    public LightsOut(OfficePlanner p) {
        this.p = p;
    }

    public Site site(int rx, int rz) {
        if (Megastructures.kindOf(p, rx, rz) != Megastructures.Kind.LIGHTS_OUT) {
            return null;
        }
        long key = ((long) rx << 32) ^ (rz & 0xFFFFFFFFL);
        return cache.get(key, () -> Optional.ofNullable(build(rx, rz))).orElse(null);
    }

    private Site build(int rx, int rz) {
        boolean cave = p.cfg.v5();
        int[] range = Megastructures.storeyRange(p, cave ? CAVE_STOREYS : STOREYS);
        if (range[1] <= range[0]) {
            return null;
        }
        Hashing.Rng rng = new Hashing.Rng(Hashing.hash(p.seed, rx, rz, 0xB000, 0));
        int s0 = rng.range(range[0], range[1]);
        return new Site(rx, rz, s0, p.floorY(s0), p.seed, cave);
    }

    public boolean overlaps(int rx, int rz, Room r) {
        if (r == null) {
            return false;
        }
        Site s = site(rx, rz);
        return s != null && Megastructures.overlapsBand(r, s.s0, s.storeys);
    }

    public boolean contains(int x, int y, int z) {
        return at(x, y, z) != null;
    }

    public Site at(int x, int y, int z) {
        int rx = p.regionOf(x);
        int rz = p.regionOf(z);
        Site s = site(rx, rz);
        if (s == null || !s.inBand(y)) {
            return null;
        }
        return x - rx * p.regionBlocks != 0 && z - rz * p.regionBlocks != 0 ? s : null;
    }
}
