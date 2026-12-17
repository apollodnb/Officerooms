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
        CONT_RED, CONT_BLUE, CONT_GREEN, CONT_ORANGE, CONT_GRAY, TANK, PIPE
    }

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

        Site(int rx, int rz, int s0, int yBase, long seed) {
            this.rx = rx;
            this.rz = rz;
            this.s0 = s0;
            this.yBase = yBase;
            this.seed = seed;
        }

        public boolean inBand(int y) {
            return y >= yBase && y < yBase + H;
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
                    for (int off = 1; off < H - 1; off++) {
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
        int[] range = Megastructures.storeyRange(p, STOREYS);
        if (range[1] <= range[0]) {
            return null;
        }
        Hashing.Rng rng = new Hashing.Rng(Hashing.hash(p.seed, rx, rz, 0xB000, 0));
        int s0 = rng.range(range[0], range[1]);
        return new Site(rx, rz, s0, p.floorY(s0), p.seed);
    }

    public boolean overlaps(int rx, int rz, Room r) {
        if (r == null) {
            return false;
        }
        Site s = site(rx, rz);
        return s != null && Megastructures.overlapsBand(r, s.s0, STOREYS);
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
