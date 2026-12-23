package de.officerooms.megastructure;

import de.officerooms.core.Hashing;
import java.util.ArrayList;
import java.util.List;

/**
 * 0.54.0: the architecture of the hotel in new worlds (content version 12): an old grand hotel. Same footprint, vault and
 * purpose as {@link Hotel}, nine storeys: a basement with boilers, a lobby over three levels with two wooden galleries, a
 * dining hall, and five guest floors. Every level grows its own corridors: long, narrow, bending, on three slightly
 * different heights, so they climb and dip and run over and under each other. Narrow panelled staircases wind from a
 * corridor of one level to a surprising place on the next. Every corridor starts at such a staircase, at the lobby or at
 * the promenade, therefore everything can be reached.
 *
 * <p>Pure Java. The whole building is drawn once per site into a voxel array; coordinates are region-local.</p>
 */
public final class GrandHotel {

    public static final int STOREYS = 9;
    public static final int W = 160;
    public static final int H = STOREYS * 6;
    /** Lobby hall (inner box) and the depth of its galleries. */
    static final int HX0 = 52, HX1 = 107, HZ0 = 56, HZ1 = 103;
    static final int GAL = 5, GAL_S = 8;
    /** Dining hall (inner box), two levels high; the boiler hall lies below it. */
    static final int DX0 = 48, DX1 = 111, DZ0 = 112, DZ1 = 137;

    static final int[] DX = {1, 0, -1, 0};
    static final int[] DZ = {0, 1, 0, -1};

    /** Blocks; the voxel holds ordinal * 4 + direction (0 E, 1 S, 2 W, 3 N). */
    public enum P {
        SOLID, AIR, CEILING, PLASTER,
        WAINSCOT_0, WAINSCOT_1, WAINSCOT_2, PAPER_0, PAPER_1, PAPER_2, PANEL, BEAM,
        CARPET_0, CARPET_1, CARPET_2, RUNNER, PARQUET, TILE_BLACK, TILE_WHITE, GALLERY,
        LAMP, LAMP_OFF, SCONCE, SCONCE_OFF, COLUMN, COLUMN_BASE, COLUMN_CAP, RAILING, STAIR, STAIR_BODY,
        ROD, HUB, ARM, RING,
        DOOR_LO, DOOR_HI, DOOR_OPEN_LO, DOOR_OPEN_HI, LOCKED_LO, LOCKED_HI,
        COUNTER, PIGEON, PIGEON_GAP, CLOCK_LO, CLOCK_HI, CHAIR_RED, CHAIR_GREEN, VASE_TABLE, PAINTING_0, PAINTING_1, PAINTING_2, PAINTING_3,
        PAINTING_4, PAINTING_5, PAINTING_6, PAINTING_7, PLANT,
        TABLE, DINING_CHAIR, SIDEBOARD, CANDELABRA,
        BED_0, BED_1, BED_2, BED_3, NIGHT, WARDROBE_LO, WARDROBE_HI, DRESSER, DESK, STOOL, PHONE, TV, BOOKS, CART, ICE, LUGGAGE, PAPERS, MIRROR,
        BATH_TILE, BATH_FLOOR, TUB_A, TUB_B, TOILET, BASIN, LINEN, COBWEB,
        GLOW, BRICK, B_FLOOR, B_CEIL, PIPE_X, PIPE_Y, PIPE_Z, BOILER, BOILER_DOOR, BOILER_GAUGE, BOILER_CAP, B_LAMP, CRATE, SECURITY, GRATE
    }

    static final P[] ALL = P.values();

    public static P part(int code) {
        return ALL[code >> 2];
    }

    /** Something with text, a number or a block entity, placed by the decorator. */
    public record Extra(int x, int y, int z, int dir, String kind, int a, int b) {
    }

    /** A room: level, first inner cell seen from the door, sizes, direction from the door into the room, floor offset. */
    public static final class Room {
        final int lv, dx, dz, dir, side, w, d, h, u0;
        String kind = "guest";
        int number;

        Room(int lv, int dx, int dz, int dir, int side, int w, int d, int h, int u0) {
            this.lv = lv;
            this.dx = dx;
            this.dz = dz;
            this.dir = dir;
            this.side = side;
            this.w = w;
            this.d = d;
            this.h = h;
            this.u0 = u0;
        }

        /** World cell of (u, v): u across (0..w-1), v depth (0 = right behind the door wall). */
        int x(int u, int v) {
            return dx + DX[dir] * (v + 1) + DX[side] * (u - u0);
        }

        int z(int u, int v) {
            return dz + DZ[dir] * (v + 1) + DZ[side] * (u - u0);
        }
    }

    // mask values
    private static final byte FREE = 0, CORR = 1, WALL = 2, HALL = 3, ROOM = 4, STAIRS = 5;

    final short[] v = new short[W * W * H];
    final byte[][] mask = new byte[STOREYS][W * W];
    final byte[][] height = new byte[STOREYS][W * W];
    /** 1 + direction of ascent on the cell of a corridor step (its height is the lower one). */
    final byte[][] step = new byte[STOREYS][W * W];
    final List<Extra> extras = new ArrayList<>();
    public final List<Room> rooms = new ArrayList<>();
    /** Corridor centre cells per level: {x, z, direction of the run}. */
    private final List<List<int[]>> centers = new ArrayList<>();
    private final List<int[]> stairsUp = new ArrayList<>();
    private final Hashing.Rng r;
    private final int vx;
    private final int vz;

    public GrandHotel(long seed, int rx, int rz, int vx, int vz) {
        this.r = new Hashing.Rng(Hashing.hash(seed, rx, rz, 0x9C54, 0));
        this.vx = vx;
        this.vz = vz;
        for (int i = 0; i < STOREYS; i++) {
            centers.add(new ArrayList<>());
        }
        plan();
        paint();
    }

    static int i(int x, int z) {
        return z * W + x;
    }

    public int at(int x, int y, int z) {
        return v[(y * W + z) * W + x];
    }

    private void set(int x, int y, int z, P p, int d) {
        if (x >= 0 && z >= 0 && x < W && z < W && y >= 0 && y < H) {
            v[(y * W + z) * W + x] = (short) (p.ordinal() * 4 + (d & 3));
        }
    }

    private void set(int x, int y, int z, P p) {
        set(x, y, z, p, 0);
    }

    private P get(int x, int y, int z) {
        return x < 0 || z < 0 || x >= W || z >= W || y < 0 || y >= H ? P.SOLID : part(at(x, y, z));
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, P p) {
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    set(x, y, z, p, 0);
                }
            }
        }
    }

    private static P plus(P base, int k) {
        return ALL[base.ordinal() + k];
    }

    /** Wing (wallpaper and carpet colour): 0 green, 1 red, 2 ochre; the same on every level. */
    public static int wing(int x, int z) {
        return x < 54 ? 0 : x < 106 ? 1 : 2;
    }

    // =================================================================================================================
    // plan
    // =================================================================================================================

    private boolean in(int x, int z) {
        return x >= 3 && z >= 3 && x <= W - 3 && z <= W - 3;
    }

    private void reserve(int lv, int x0, int z0, int x1, int z1, byte what) {
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                mask[lv][i(x, z)] = what;
            }
        }
    }

    private void plan() {
        for (int lv = 1; lv <= 3; lv++) {
            reserve(lv, HX0 - 1, HZ0 - 1, HX1 + 1, HZ1 + 1, WALL);
            reserve(lv, HX0, HZ0, HX1, HZ1, HALL);
        }
        for (int lv = 1; lv <= 2; lv++) {
            reserve(lv, DX0 - 1, DZ0 - 1, DX1 + 1, DZ1 + 1, WALL);
            reserve(lv, DX0, DZ0, DX1, DZ1, HALL);
        }
        reserve(0, 3, 3, W - 3, W - 3, CORR);
        reserve(0, vx - 1, vz - 1, vx + Hotel.VS, vz + Hotel.VS + 2, WALL);
        reserve(0, DX0 - 1, DZ0 - 1, DX1 + 1, DZ1 + 1, WALL);
        reserve(0, DX0, DZ0, DX1, DZ1, HALL);
        // level 1: the promenade along the office walls and the four axes to the lobby and the dining hall
        band(1, 4, 4, W - 4, 4, 0);
        band(1, 4, W - 4, W - 4, W - 4, 0);
        band(1, 4, 4, 4, W - 4, 1);
        band(1, W - 4, 4, W - 4, W - 4, 1);
        axis(79, 6, 79, HZ0 - 1, 1);
        axis(79, DZ1 + 1, 79, W - 6, 1);
        axis(6, 79, HX0 - 1, 79, 0);
        axis(HX1 + 1, 79, W - 6, 79, 0);
        axis(62, HZ1 + 1, 62, DZ0 - 1, 1);
        axis(97, HZ1 + 1, 97, DZ0 - 1, 1);
        basementStairs();
        grow(1, 700);
        for (int lv = 2; lv < STOREYS; lv++) {
            if (lv <= 3) {
                galleryDoors(lv);
            }
            stairs(lv - 1, lv == 2 || lv == 3 ? 4 : 6);
            grow(lv, 1000);
        }
        for (int lv = 1; lv < STOREYS; lv++) {
            rooms(lv);
        }
    }

    /** A straight, flat corridor 3 wide between two centre cells. */
    private void band(int lv, int x0, int z0, int x1, int z1, int dir) {
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                for (int a = -1; a <= 1; a++) {
                    int px = x + (dir == 0 ? 0 : a);
                    int pz = z + (dir == 0 ? a : 0);
                    mask[lv][i(px, pz)] = CORR;
                    height[lv][i(px, pz)] = 0;
                }
                centers.get(lv).add(new int[]{x, z, dir});
            }
        }
    }

    private void axis(int x0, int z0, int x1, int z1, int dir) {
        band(1, x0, z0, x1, z1, dir);
    }

    private boolean solidFor(int lv, int x, int z) {
        return in(x, z) && mask[lv][i(x, z)] == FREE;
    }

    /** Neither the cell nor its neighbours belong to something else (walls stay at least one block thick). */
    private boolean clear(int lv, int x, int z) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int px = x + a;
                int pz = z + b;
                if (!in(px, pz)) {
                    if (a == 0 && b == 0) {
                        return false;
                    }
                    continue;
                }
                byte m = mask[lv][i(px, pz)];
                if (m != FREE && m != WALL || a == 0 && b == 0 && m != FREE) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the three cells across the centre (x, z) of a run in direction d are flat corridor of one height; that height or -1. */
    private int row(int lv, int x, int z, int d) {
        int s = (d + 1) & 3;
        int h = -1;
        for (int a = -1; a <= 1; a++) {
            int px = x + DX[s] * a;
            int pz = z + DZ[s] * a;
            if (!in(px, pz) || mask[lv][i(px, pz)] != CORR || step[lv][i(px, pz)] != 0) {
                return -1;
            }
            int q = height[lv][i(px, pz)];
            if (h >= 0 && q != h) {
                return -1;
            }
            h = q;
        }
        return h;
    }

    private void mark(int lv, int x, int z, int d, int h, int stepDir) {
        int s = (d + 1) & 3;
        for (int a = -1; a <= 1; a++) {
            int k = i(x + DX[s] * a, z + DZ[s] * a);
            mask[lv][k] = CORR;
            height[lv][k] = (byte) h;
            step[lv][k] = (byte) (stepDir < 0 ? 0 : stepDir + 1);
        }
    }

    /**
     * Digs one straight run. (x, z) is the first centre cell, the one inside the wall. Returns {x, z, h, length, joined}
     * or null when nothing was dug. narrow: the wall itself is opened only one block wide by the caller.
     */
    private int[] run(int lv, int x, int z, int d, int h, int want, int min, boolean mustJoin, boolean narrow) {
        int s = (d + 1) & 3;
        int n = 0;
        boolean join = false;
        int jh = 0;
        int near = 0;
        while (n < want) {
            int cx = x + DX[d] * n;
            int cz = z + DZ[d] * n;
            boolean ok = true;
            for (int a = -1; a <= 1 && ok; a++) {
                int px = cx + DX[s] * a;
                int pz = cz + DZ[s] * a;
                ok = n == 0 ? narrow ? a != 0 || in(px, pz) && mask[lv][i(px, pz)] != CORR : solidFor(lv, px, pz) || in(px, pz) && mask[lv][i(px, pz)] == WALL
                        : n == 1 ? solidFor(lv, px, pz) : clear(lv, px, pz);
            }
            if (!ok) {
                // a corridor right behind this wall: break through
                int hh = n > 1 ? row(lv, cx + DX[d], cz + DZ[d], d) : -1;
                if (hh >= 0) {
                    boolean wall = true;
                    for (int a = -2; a <= 2; a++) {
                        int px = cx + DX[s] * a;
                        int pz = cz + DZ[s] * a;
                        wall &= in(px, pz) && (mask[lv][i(px, pz)] == FREE || mask[lv][i(px, pz)] == WALL);
                    }
                    if (wall && Math.abs(hh - h) + 1 < n) {
                        join = true;
                        jh = hh;
                        n++;
                    }
                }
                break;
            }
            for (int a = 3; a <= 9; a++) {
                if (in(cx + DX[s] * a, cz + DZ[s] * a) && mask[lv][i(cx + DX[s] * a, cz + DZ[s] * a)] == CORR
                        || in(cx - DX[s] * a, cz - DZ[s] * a) && mask[lv][i(cx - DX[s] * a, cz - DZ[s] * a)] == CORR) {
                    near++;
                    break;
                }
            }
            n++;
        }
        if (n < min || mustJoin && !join || !mustJoin && near > n * 0.34 && n > 4) {
            return null;
        }
        // where the floor climbs or drops
        int target = join ? jh : h;
        int from = n;
        if (join) {
            from = n - 1 - Math.abs(jh - h);
        } else if (n >= 9 && r.chance(0.55)) {
            target = r.nextInt(3);
            from = 3 + r.nextInt(n - 4 - Math.abs(target - h) - 2);
        }
        int cur = h;
        for (int k = 0; k < n; k++) {
            int cx = x + DX[d] * k;
            int cz = z + DZ[d] * k;
            if (k >= from && cur != target) {
                boolean up = target > cur;
                mark(lv, cx, cz, d, up ? cur : cur - 1, up ? d : (d + 2) & 3);
                cur += up ? 1 : -1;
            } else {
                mark(lv, cx, cz, d, cur, -1);
                if (k > 0) {
                    centers.get(lv).add(new int[]{cx, cz, d});
                }
            }
        }
        if (narrow) {
            for (int a = -1; a <= 1; a += 2) {
                mask[lv][i(x + DX[s] * a, z + DZ[s] * a)] = WALL;
            }
        }
        return new int[]{x + DX[d] * (n - 1), z + DZ[d] * (n - 1), cur, n, join ? 1 : 0};
    }

    /** Several runs with turns between them. */
    private boolean dig(int lv, int x, int z, int d, int h, boolean narrow, int min) {
        int[] e = run(lv, x, z, d, h, 10 + r.nextInt(44), min, false, narrow);
        if (e == null) {
            return false;
        }
        int turns = 1 + r.nextInt(4);
        for (int t = 0; t < turns && e[4] == 0; t++) {
            int nd = (d + (r.chance(0.5) ? 1 : 3)) & 3;
            int[] q = null;
            for (int k = 0; k < 2 && q == null; k++) {
                if (row(lv, e[0], e[1], nd) >= 0) {
                    q = run(lv, e[0] + DX[nd] * 2, e[1] + DZ[nd] * 2, nd, e[2], 6 + r.nextInt(28), 5, false, false);
                }
                if (q == null) {
                    nd = (nd + 2) & 3;
                }
            }
            if (q == null) {
                break;
            }
            e = q;
            d = nd;
        }
        return true;
    }

    /** Branches off random corridor cells until the level is full. */
    private void grow(int lv, int tries) {
        List<int[]> cs = centers.get(lv);
        for (int t = 0; t < tries && !cs.isEmpty(); t++) {
            int[] c = cs.get(r.nextInt(cs.size()));
            int d = (c[2] + (r.chance(0.5) ? 1 : 3)) & 3;
            int h = row(lv, c[0] + DX[d], c[1] + DZ[d], d);
            if (h < 0) {
                continue;
            }
            dig(lv, c[0] + DX[d] * 2, c[1] + DZ[d] * 2, d, h, false, 6);
        }
    }

    private void galleryDoors(int lv) {
        for (int side = 0; side < 4; side++) {
            int made = 0;
            for (int t = 0; t < 40 && made < (side == 1 ? 1 : 2); t++) {
                int x = side == 0 ? HX1 + 1 : side == 2 ? HX0 - 1 : HX0 + 6 + r.nextInt(HX1 - HX0 - 12);
                int z = side == 1 ? HZ1 + 1 : side == 3 ? HZ0 - 1 : HZ0 + 12 + r.nextInt(HZ1 - HZ0 - 26);
                if (dig(lv, x, z, side, 0, false, 7)) {
                    made++;
                }
            }
        }
    }

    // --- staircases ---------------------------------------------------------------------------------------------------

    /** Winding stairs from corridors of lv to new corridors on lv + 1. */
    private void stairs(int lv, int want) {
        List<int[]> cs = centers.get(lv);
        int made = 0;
        List<int[]> spots = new ArrayList<>();
        for (int t = 0; t < 4000 && made < want; t++) {
            int[] c = cs.get(r.nextInt(cs.size()));
            int d = (c[2] + (r.chance(0.5) ? 1 : 3)) & 3;
            int h = row(lv, c[0] + DX[d], c[1] + DZ[d], d);
            if (h < 0) {
                continue;
            }
            boolean close = false;
            for (int[] s : spots) {
                close |= Math.abs(s[0] - c[0]) + Math.abs(s[1] - c[1]) < (t < 2000 ? 42 : 20);
            }
            if (close || !stair(lv, c[0] + DX[d] * 2, c[1] + DZ[d] * 2, d, h, false)) {
                continue;
            }
            spots.add(c);
            made++;
        }
    }

    private void basementStairs() {
        int made = 0;
        for (int t = 0; t < 6000 && made < 3; t++) {
            int x = 8 + r.nextInt(W - 16);
            int z = 8 + r.nextInt(W - 16);
            if (stair(0, x, z, r.nextInt(4), 0, true)) {
                made++;
            }
        }
    }

    /**
     * One staircase: a lane of 1 or 2 blocks around a solid core of 3 x 3. (x, z) is the doorway in the wall, d leads into
     * it. join: the upper end must run into an existing corridor (basement), otherwise it starts a new one.
     */
    private boolean stair(int lv, int x, int z, int d, int h, boolean join) {
        int w = r.chance(0.55) ? 2 : 1;
        int size = 3 + 2 * w;
        int side = (d + (r.chance(0.5) ? 1 : 3)) & 3;
        // local (a: along d from 0 behind the wall, b: along side from 0) -> world
        int ox = x + DX[d];
        int oz = z + DZ[d];
        for (int a = -1; a <= size; a++) {
            for (int b = -1; b <= size; b++) {
                int px = ox + DX[d] * a + DX[side] * b;
                int pz = oz + DZ[d] * a + DZ[side] * b;
                boolean shell = a < 0 || b < 0 || a == size || b == size;
                if (!in(px, pz)) {
                    return false;
                }
                byte m0 = mask[lv][i(px, pz)];
                byte m1 = mask[lv + 1][i(px, pz)];
                if (lv == 0 ? m0 != CORR : shell ? m0 != FREE && m0 != WALL : m0 != FREE) {
                    return false;
                }
                if (shell ? m1 != FREE && m1 != WALL : m1 != FREE) {
                    return false;
                }
            }
        }
        if (lv > 0) {                                                          // the doorway must touch flat corridor over its whole width
            for (int b = 0; b < w; b++) {
                int k = i(x - DX[d] + DX[side] * b, z - DZ[d] + DZ[side] * b);
                if (mask[lv][k] != CORR || step[lv][k] != 0 || height[lv][k] != h) {
                    return false;
                }
            }
        } else {
            for (int a = 1; a <= 3; a++) {
                int k = i(x - DX[d] * a, z - DZ[d] * a);
                if (!in(x - DX[d] * a, z - DZ[d] * a) || mask[0][k] != CORR) {
                    return false;
                }
            }
        }
        int e = join ? 0 : r.nextInt(3);
        int rise = 6 + e - h;
        int legs = rise <= 6 && r.chance(0.4) ? 2 : 3;
        // exit: leaves the last corner outwards
        int ca = legs == 2 ? size - 1 : 0;
        int[] dirs = legs == 2 ? new int[]{d, side} : new int[]{(d + 2) & 3, side};
        int first = r.nextInt(2);
        for (int q = 0; q < 2; q++) {
            int ed = dirs[(first + q) & 1];
            // lane cell of the last corner next to the outer wall
            int la = ca;
            int lb = size - 1;
            int ex = ox + DX[d] * la + DX[side] * lb + DX[ed];
            int ez = oz + DZ[d] * la + DZ[side] * lb + DZ[ed];
            byte[] m = mask[lv + 1].clone();
            // the shaft counts as wall while the new corridor is dug
            for (int a = 0; a < size; a++) {
                for (int b = 0; b < size; b++) {
                    mask[lv + 1][i(ox + DX[d] * a + DX[side] * b, oz + DZ[d] * a + DZ[side] * b)] = STAIRS;
                }
            }
            int before = centers.get(lv + 1).size();
            boolean ok = join ? run(lv + 1, ex, ez, ed, e, 60, 4, true, true) != null : dig(lv + 1, ex, ez, ed, e, true, 7);
            if (!ok) {
                mask[lv + 1] = m;
                while (centers.get(lv + 1).size() > before) {
                    centers.get(lv + 1).remove(centers.get(lv + 1).size() - 1);
                }
                continue;
            }
            for (int a = -1; a <= size; a++) {
                for (int b = -1; b <= size; b++) {
                    int k = i(ox + DX[d] * a + DX[side] * b, oz + DZ[d] * a + DZ[side] * b);
                    if (a >= 0 && b >= 0 && a < size && b < size) {
                        mask[lv][k] = STAIRS;
                    } else {
                        if (mask[lv][k] != CORR || lv == 0) {
                            mask[lv][k] = WALL;
                        }
                        if (mask[lv + 1][k] == FREE) {
                            mask[lv + 1][k] = WALL;
                        }
                    }
                }
            }
            long slots = 0;
            int left = rise;
            int n = legs * 3;
            for (int k = 0; k < n; k++) {
                if (r.nextInt(n - k) < left) {
                    slots |= 1L << k;
                    left--;
                }
            }
            stairsUp.add(new int[]{lv, ox, oz, d, side, w, h, legs, (int) slots, ex, ez, ed, x, z, e});
            return true;
        }
        return false;
    }

    // --- rooms --------------------------------------------------------------------------------------------------------

    private boolean fits(int lv, Room q) {
        for (int u = -1; u <= q.w; u++) {
            for (int d = -1; d <= q.d; d++) {
                int px = q.x(u, d);
                int pz = q.z(u, d);
                boolean shell = u < 0 || d < 0 || u == q.w || d == q.d;
                if (shell) {
                    if (px < 2 || pz < 2 || px > W - 2 || pz > W - 2) {
                        return false;
                    }
                    byte m = in(px, pz) ? mask[lv][i(px, pz)] : WALL;
                    if (m != FREE && m != WALL) {
                        return false;
                    }
                } else if (!solidFor(lv, px, pz)) {
                    return false;
                }
            }
        }
        return true;
    }

    private void take(Room q) {
        for (int u = 0; u < q.w; u++) {
            for (int d = 0; d < q.d; d++) {
                int k = i(q.x(u, d), q.z(u, d));
                mask[q.lv][k] = ROOM;
                height[q.lv][k] = (byte) q.h;
            }
        }
        rooms.add(q);
    }

    private static final int[][] SIZES = {{9, 9}, {8, 9}, {7, 8}, {7, 7}, {6, 7}, {5, 7}, {5, 6}, {4, 5}, {3, 4}};

    private void rooms(int lv) {
        List<int[]> walls = new ArrayList<>();
        for (int z = 3; z <= W - 3; z++) {
            for (int x = 3; x <= W - 3; x++) {
                if (mask[lv][i(x, z)] != CORR || step[lv][i(x, z)] != 0) {
                    continue;
                }
                for (int d = 0; d < 4; d++) {
                    int wx = x + DX[d];
                    int wz = z + DZ[d];
                    if (solidFor(lv, wx, wz)) {
                        walls.add(new int[]{wx, wz, d, height[lv][i(x, z)]});
                    }
                }
            }
        }
        for (int k = walls.size() - 1; k > 0; k--) {
            int j = r.nextInt(k + 1);
            int[] t = walls.get(k);
            walls.set(k, walls.get(j));
            walls.set(j, t);
        }
        List<Room> own = new ArrayList<>();
        for (int s = 0; s < SIZES.length; s++) {
            for (int[] w : walls) {
                if (!solidFor(lv, w[0], w[1]) || s < 3 && r.chance(0.3) || s >= 7 && r.chance(0.6)) {
                    continue;
                }
                int side = (w[2] + 1) & 3;
                int width = SIZES[s][0];
                Room q = new Room(lv, w[0], w[1], w[2], side, width, SIZES[s][1] - (s < 6 ? r.nextInt(2) : 0), w[3], 1 + r.nextInt(width - 2));
                if (fits(lv, q)) {
                    q.kind = kind(q);
                    take(q);
                    own.add(q);
                }
            }
        }
        // small bathrooms beside the bedrooms
        for (Room q : own) {
            if (!q.kind.equals("guest") && !q.kind.equals("twin")) {
                continue;
            }
            for (int t = 0; t < 24; t++) {
                boolean right = r.chance(0.5);
                int dep = 1 + r.nextInt(q.d - 2);
                int wx = q.x(right ? q.w : -1, dep);
                int wz = q.z(right ? q.w : -1, dep);
                int dir = right ? q.side : (q.side + 2) & 3;
                int width = 3 + r.nextInt(2);
                Room b = new Room(lv, wx, wz, dir, (dir + 1) & 3, width, 3 + r.nextInt(2), q.h, r.nextInt(width));
                if (fits(lv, b)) {
                    b.kind = "bath";
                    take(b);
                    break;
                }
            }
        }
        // seating niches: open to the corridor, three wide, two deep
        for (int[] w : walls) {
            if (!solidFor(lv, w[0], w[1]) || r.chance(0.72)) {
                continue;
            }
            int side = (w[2] + 1) & 3;
            Room q = new Room(lv, w[0] - DX[w[2]], w[1] - DZ[w[2]], w[2], side, 3, 2, w[3], 1);
            boolean front = true;
            for (int u = -1; u <= 1; u++) {
                int k = i(q.dx + DX[side] * u, q.dz + DZ[side] * u);
                front &= mask[lv][k] == CORR && step[lv][k] == 0 && height[lv][k] == w[3];
            }
            for (int u = -1; u <= 3 && front; u++) {
                for (int d = 0; d <= 2; d++) {
                    int px = q.x(u, d);
                    int pz = q.z(u, d);
                    byte m = in(px, pz) ? mask[lv][i(px, pz)] : WALL;
                    boolean inner = u >= 0 && u < 3 && d < 2;
                    if (inner ? m != FREE : m != FREE && m != WALL) {
                        front = false;
                    }
                }
            }
            if (front) {
                q.kind = "niche";
                take(q);
            }
        }
    }

    private String kind(Room q) {
        int area = q.w * q.d;
        double u = r.nextDouble();
        if (area >= 49) {
            return u < 0.52 ? "guest" : u < 0.66 ? "twin" : u < 0.76 ? "lounge" : u < 0.84 ? "salon" : u < 0.90 ? "library" : u < 0.96 ? "locked" : "empty";
        }
        if (area >= 30) {
            return u < 0.62 ? "guest" : u < 0.72 ? "linen" : u < 0.80 ? "lounge" : u < 0.86 ? "phone" : u < 0.93 ? "locked" : "empty";
        }
        return u < 0.55 ? "linen" : u < 0.75 ? "phone" : u < 0.9 ? "service" : "empty";
    }

    // =================================================================================================================
    // paint
    // =================================================================================================================

    private void paint() {
        fill(0, 0, 0, W - 1, H - 1, W - 1, P.SOLID);
        basement();
        for (int lv = 1; lv < STOREYS; lv++) {
            carve(lv);
        }
        for (int[] s : stairsUp) {
            paintStair(s);
        }
        lobby();
        dining();
        number();
        for (Room q : rooms) {
            furnish(q);
        }
        lights();
        signs();
        // the outside: panelled wall towards the offices, flat roof
        for (int y = 0; y < H; y++) {
            for (int k = 0; k < W; k++) {
                for (int a = 0; a <= 2; a++) {
                    set(k, y, a, P.PANEL);
                    set(a, y, k, P.PANEL);
                    set(k, y, W - 2 + Math.min(a, 1), P.PANEL);
                    set(W - 2 + Math.min(a, 1), y, k, P.PANEL);
                }
            }
        }
        fill(0, H - 1, 0, W - 1, H - 1, W - 1, P.CEILING);
    }

    private boolean filler(int x, int y, int z) {
        P p = get(x, y, z);
        return p == P.SOLID || p == P.CEILING || p.ordinal() >= P.WAINSCOT_0.ordinal() && p.ordinal() <= P.PAPER_2.ordinal();
    }

    private void carve(int lv) {
        int b = lv * 6;
        for (int pass = 0; pass < 2; pass++) {                                 // rooms first, corridors paint the shared walls
            byte what = pass == 0 ? ROOM : CORR;
            for (int z = 3; z <= W - 3; z++) {
                for (int x = 3; x <= W - 3; x++) {
                    if (mask[lv][i(x, z)] != what) {
                        continue;
                    }
                    int h = height[lv][i(x, z)];
                    int st = step[lv][i(x, z)];
                    int wing = wing(x, z);
                    int y = b + h;
                    set(x, y, z, plus(P.CARPET_0, wing));
                    int top = st != 0 ? 4 : 3;
                    for (int k = 1; k <= top; k++) {
                        set(x, y + k, z, P.AIR);
                    }
                    if (st != 0) {
                        set(x, y + 1, z, P.STAIR, st - 1);
                    }
                    if (filler(x, y + top + 1, z)) {
                        set(x, y + top + 1, z, P.CEILING);
                    }
                    for (int d = 0; d < 8; d++) {
                        int nx = x + (d < 4 ? DX[d] : d == 4 || d == 5 ? 1 : -1);
                        int nz = z + (d < 4 ? DZ[d] : d == 4 || d == 6 ? 1 : -1);
                        byte m = in(nx, nz) ? mask[lv][i(nx, nz)] : WALL;
                        if (m == FREE || m == WALL || m == STAIRS) {
                            for (int k = 1; k <= top; k++) {
                                if (filler(nx, y + k, nz) || m == STAIRS && get(nx, y + k, nz) == P.SOLID) {
                                    set(nx, y + k, nz, plus(k == (st != 0 ? 2 : 1) || k == 1 ? P.WAINSCOT_0 : P.PAPER_0, wing));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void paintStair(int[] s) {
        int lv = s[0], ox = s[1], oz = s[2], d = s[3], side = s[4], w = s[5], h = s[6], legs = s[7], slots = s[8];
        int size = 3 + 2 * w;
        int b = lv * 6 + h;
        int top = lv * 6 + 6 + s[14];
        // panelled block, the lane is cut out of it
        for (int a = -1; a <= size; a++) {
            for (int c = -1; c <= size; c++) {
                int px = ox + DX[d] * a + DX[side] * c;
                int pz = oz + DZ[d] * a + DZ[side] * c;
                for (int y = lv == 0 ? 0 : b; y <= top + 4; y++) {
                    boolean shell = a < 0 || c < 0 || a == size || c == size;
                    if (!shell || filler(px, y, pz) && get(px, y, pz) != P.CEILING && get(px, y, pz).ordinal() < P.WAINSCOT_0.ordinal() || lv == 0 && y < 5) {
                        set(px, y, pz, lv == 0 && shell && y < 5 ? P.BRICK : P.PANEL);
                    }
                }
            }
        }
        int cur = b;
        int slot = 0;
        for (int leg = 0; leg < legs; leg++) {
            int dir = leg == 0 ? d : leg == 1 ? side : (d + 2) & 3;
            lane(ox, oz, d, side, corner(leg, size, w), w, cur);
            for (int k = 0; k < 3; k++, slot++) {
                boolean up = (slots >> slot & 1) != 0;
                for (int q = 0; q < w; q++) {
                    int a = leg == 0 ? w + k : leg == 1 ? size - 1 - q : size - 1 - w - k;
                    int c = leg == 0 ? q : leg == 1 ? w + k : size - 1 - q;
                    int px = ox + DX[d] * a + DX[side] * c;
                    int pz = oz + DZ[d] * a + DZ[side] * c;
                    set(px, cur, pz, P.STAIR_BODY);
                    for (int y = 1; y <= (up ? 4 : 3); y++) {
                        set(px, cur + y, pz, P.AIR);
                    }
                    if (up) {
                        set(px, cur + 1, pz, P.STAIR, dir);
                    }
                }
                cur += up ? 1 : 0;
            }
        }
        lane(ox, oz, d, side, corner(legs, size, w), w, cur);
        // doorways: below (w wide), above (one wide, the corridor behind it starts with one block)
        for (int q = 0; q < w; q++) {
            int px = s[12] + DX[side] * q;
            int pz = s[13] + DZ[side] * q;
            set(px, b, pz, lv == 0 ? P.B_FLOOR : P.STAIR_BODY);
            set(px, b + 1, pz, P.AIR);
            set(px, b + 2, pz, P.AIR);
            set(px, b + 3, pz, P.BEAM);
        }
        set(s[9], top, s[10], P.STAIR_BODY);
        set(s[9], top + 1, s[10], P.AIR);
        set(s[9], top + 2, s[10], P.AIR);
        set(s[9], top + 3, s[10], P.BEAM);
        // a light where the stairs turn
        int[] c = corner(1, size, w);
        int lx = ox + DX[d] * (c[0] + w - 1) + DX[side] * c[1];
        int lz = oz + DZ[d] * (c[0] + w - 1) + DZ[side] * c[1];
        for (int y = b + 8; y > b; y--) {
            if (get(lx, y, lz) == P.AIR) {
                set(lx, y - 1, lz, r.chance(0.7) ? P.SCONCE : P.SCONCE_OFF, (d + 2) & 3);
                break;
            }
        }
    }

    private static int[] corner(int leg, int size, int w) {
        return leg == 0 ? new int[]{0, 0} : leg == 1 ? new int[]{size - w, 0} : leg == 2 ? new int[]{size - w, size - w} : new int[]{0, size - w};
    }

    private void lane(int ox, int oz, int d, int side, int[] c, int w, int y) {
        for (int a = 0; a < w; a++) {
            for (int q = 0; q < w; q++) {
                int px = ox + DX[d] * (c[0] + a) + DX[side] * (c[1] + q);
                int pz = oz + DZ[d] * (c[0] + a) + DZ[side] * (c[1] + q);
                set(px, y, pz, P.STAIR_BODY);
                for (int k = 1; k <= 3; k++) {
                    set(px, y + k, pz, P.AIR);
                }
            }
        }
    }

    // --- lobby --------------------------------------------------------------------------------------------------------

    private boolean gallery(int x, int z) {
        return x < HX0 + GAL || x > HX1 - GAL || z < HZ0 + GAL || z > HZ1 - GAL_S;
    }

    private void lobby() {
        int g = 6;
        for (int z = HZ0 - 1; z <= HZ1 + 1; z++) {
            for (int x = HX0 - 1; x <= HX1 + 1; x++) {
                boolean shell = x < HX0 || z < HZ0 || x > HX1 || z > HZ1;
                if (shell) {
                    int lvOpen = 0;
                    for (int y = g; y <= 23; y++) {
                        int lv = y / 6;
                        int o = y % 6;
                        boolean open = mask[lv][i(x, z)] == CORR;
                        if (open && o >= 1 && o <= 3) {
                            continue;                                          // corridor mouth
                        }
                        set(x, y, z, open && o == 4 || o == 5 || o == 0 && y > g ? P.BEAM : o == 1 || o == 2 && y < 12 ? P.PANEL : P.PAPER_1);
                    }
                    continue;
                }
                boolean black = (x / 2 + z / 2) % 2 == 0;
                set(x, g, z, x >= 78 && x <= 80 && z <= 91 ? P.RUNNER : black ? P.TILE_BLACK : P.TILE_WHITE);
                for (int y = g + 1; y <= 22; y++) {
                    set(x, y, z, P.AIR);
                }
                set(x, 23, z, (x - HX0) % 8 == 3 || (z - HZ0) % 8 == 3 ? P.BEAM : P.CEILING);
                if (gallery(x, z)) {
                    for (int lv = 2; lv <= 3; lv++) {
                        set(x, lv * 6, z, edge(x, z) >= 0 ? P.GALLERY : P.CARPET_1);
                        set(x, lv * 6 - 1, z, edge(x, z) >= 0 ? P.BEAM : P.AIR);
                        if (edge(x, z) >= 0) {
                            rail(x, lv * 6 + 1, z);
                        }
                    }
                }
            }
        }
        // columns along the gallery edge, through all three levels
        for (int z = HZ0; z <= HZ1; z++) {
            for (int x = HX0; x <= HX1; x++) {
                if (edge(x, z) < 0) {
                    continue;
                }
                boolean col = (z == HZ0 + GAL - 1 || z == HZ1 - GAL_S + 1) ? Math.abs(2 * x - 159) % 14 == 7 || x == HX0 + GAL - 1 || x == HX1 - GAL + 1 : (z - HZ0 - GAL) % 7 == 6;
                if (!col) {
                    continue;
                }
                for (int lv = 1; lv <= 3; lv++) {
                    int y = lv * 6;
                    set(x, y + 1, z, P.COLUMN_BASE);
                    for (int k = 2; k <= 4; k++) {
                        set(x, y + k, z, P.COLUMN);
                    }
                    set(x, y + (lv == 3 ? 5 : 4), z, P.COLUMN_CAP);
                    if (lv == 3) {
                        set(x, y + 4, z, P.COLUMN);
                    }
                }
            }
        }
        // two broad flights beside the reception up to the first gallery
        for (int k = 0; k < 2; k++) {
            int x0 = k == 0 ? 64 : 91;
            for (int s = 0; s < 6; s++) {
                int z = HZ1 - GAL_S - 5 + s;
                for (int x = x0; x <= x0 + 4; x++) {
                    fill(x, g + 1, z, x, g + s, z, P.PANEL);
                    set(x, g + 1 + s, z, P.STAIR, 1);
                    for (int y = g + 2 + s; y <= g + 5 + s; y++) {
                        set(x, y, z, P.AIR);
                    }
                }
                for (int x : new int[]{x0 - 1, x0 + 5}) {
                    fill(x, g + 1, z, x, g + 1 + s, z, P.PANEL);
                    set(x, g + 2 + s, z, P.RAILING, x < x0 ? 0 : 2);
                }
            }
            int e = HZ1 - GAL_S + 1;
            for (int x = x0; x <= x0 + 4; x++) {
                set(x, 13, e, P.AIR);                                          // through the railing
                for (int y = 14; y <= 16; y++) {
                    set(x, y, e, P.AIR);
                }
                for (int y = g + 1; y <= 11; y++) {
                    fill(x, y, e, x, y, HZ1, P.PANEL);
                }
            }
            // from the first to the second gallery: along the side walls, under it a cupboard wall
            int wx = k == 0 ? HX0 : HX1 - 1;
            for (int s = 0; s < 6; s++) {
                int z = 84 - s;
                for (int x = wx; x <= wx + 1; x++) {
                    fill(x, 13, z, x, 12 + s, z, P.PANEL);
                    set(x, 13 + s, z, P.STAIR, 3);
                    for (int y = 14 + s; y <= 17 + s; y++) {
                        set(x, y, z, P.AIR);
                    }
                }
                int rx = k == 0 ? HX0 + 2 : HX1 - 2;
                if (s >= 1) {
                    set(rx, 19, z, P.RAILING, k == 0 ? 2 : 0);
                }
                for (int y = 13; y < 13 + s; y++) {
                    set(rx, y, z, P.PANEL);
                }
            }
            set(wx, 19, 85, P.RAILING, 3);
            set(wx + 1, 19, 85, P.RAILING, 3);
        }
        reception();
        chandelier(79, 22, 74, 6, 5, true);
        for (int px = 57; px <= 103; px += 9) {                                // the chandelier reaches the floor and the galleries
            for (int pz = 61; pz <= 99; pz += 9) {
                for (int y = 10; y <= 22; y += 6) {
                    if (get(px, y, pz) == P.AIR) {
                        set(px, y, pz, P.GLOW);
                    }
                }
            }
        }
        // seating at the sides, red in the west, green in the east
        for (int k = 0; k < 4; k++) {
            boolean east = k % 2 == 1;
            int cx = east ? 98 : 61;
            int cz = k < 2 ? 65 : 79;
            seats(cx, g + 1, cz, east ? P.CHAIR_GREEN : P.CHAIR_RED);
        }
        for (int lv = 1; lv <= 3; lv++) {                                      // under and on the galleries
            int y = lv * 6 + 1;
            for (int x = HX0 + 6; x <= HX1 - 6; x += 9) {
                if (mask[lv][i(x, HZ0 - 1)] != CORR && mask[lv][i(x - 1, HZ0 - 1)] != CORR && mask[lv][i(x + 1, HZ0 - 1)] != CORR
                        && mask[lv][i(x - 2, HZ0 - 1)] != CORR && mask[lv][i(x + 2, HZ0 - 1)] != CORR) {
                    set(x, y, HZ0, P.VASE_TABLE, 1);
                    set(x - 1, y, HZ0, lv == 2 ? P.CHAIR_GREEN : P.CHAIR_RED, 1);
                    set(x + 1, y, HZ0, lv == 2 ? P.CHAIR_GREEN : P.CHAIR_RED, 1);
                    set(x, y + 1 + (lv == 1 ? 1 : 1), HZ0, plus(P.PAINTING_0, r.nextInt(8)), 1);
                }
            }
            for (int z = HZ0 + 7; z <= HZ1 - 12; z += 8) {
                for (int s = 0; s < 2; s++) {
                    int x = s == 0 ? HX0 : HX1;
                    int wx = s == 0 ? HX0 - 1 : HX1 + 1;
                    if (get(x, y, z) == P.AIR && mask[lv][i(wx, z)] != CORR && mask[lv][i(wx, z - 1)] != CORR && mask[lv][i(wx, z + 1)] != CORR) {
                        set(x, y + 1, z, r.chance(0.8) ? P.SCONCE : P.SCONCE_OFF, s == 0 ? 0 : 2);
                    }
                }
            }
            for (int x = HX0 + 4; x <= HX1 - 4; x += 7) {
                if (lv > 1 && mask[lv][i(x, HZ1 + 1)] != CORR && get(x, y + 1, HZ1) == P.AIR) {
                    set(x, y + 1, HZ1, r.chance(0.8) ? P.SCONCE : P.SCONCE_OFF, 3);
                }
            }
        }
    }

    /** Direction from a gallery edge cell into the void, or -1. */
    private int edge(int x, int z) {
        if (!gallery(x, z) || x < HX0 || z < HZ0 || x > HX1 || z > HZ1) {
            return -1;
        }
        for (int d = 0; d < 4; d++) {
            int nx = x + DX[d], nz = z + DZ[d];
            if (nx >= HX0 && nz >= HZ0 && nx <= HX1 && nz <= HZ1 && !gallery(nx, nz)) {
                return d;
            }
        }
        // inner corners
        boolean cx = x == HX0 + GAL - 1 || x == HX1 - GAL + 1;
        boolean cz = z == HZ0 + GAL - 1 || z == HZ1 - GAL_S + 1;
        return cx && cz ? 0 : -1;
    }

    private void rail(int x, int y, int z) {
        set(x, y, z, P.RAILING, edge(x, z));
    }

    private void seats(int cx, int y, int cz, P chair) {
        set(cx, y, cz, P.VASE_TABLE, 3);
        set(cx - 2, y, cz, chair, 0);
        set(cx + 2, y, cz, chair, 2);
        set(cx, y, cz - 2, chair, 1);
        set(cx, y, cz + 2, chair, 3);
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                set(cx + a, y - 1, cz + b, chair == P.CHAIR_RED ? P.CARPET_1 : P.CARPET_0);
            }
        }
    }

    private void reception() {
        int y = 7;
        int back = HZ1 - GAL_S;                                                // the wall right under the gallery edge
        for (int x = 73; x <= 86; x++) {
            for (int k = 0; k < 5; k++) {
                set(x, y + k, back + 2, P.PANEL);
                if (k >= 1 && k <= 3 && x >= 75 && x <= 84) {
                    set(x, y + k, back + 1, r.chance(0.08) ? P.PIGEON_GAP : P.PIGEON, 3);
                } else if (k == 4 || k == 0) {
                    set(x, y + k, back + 1, P.PANEL);
                }
            }
            set(x, y, back - 3, P.COUNTER, 3);
        }
        for (int k = 1; k <= 3; k++) {
            set(74, y + k, back + 1, P.PANEL);
            set(85, y + k, back + 1, P.PANEL);
            set(73, y + k, back + 1, P.PANEL);
            set(86, y + k, back + 1, P.PANEL);
        }
        set(73, y, back - 2, P.COUNTER, 2);
        set(86, y, back - 2, P.COUNTER, 0);
        set(88, y, back + 1, P.CLOCK_LO, 3);
        set(88, y + 1, back + 1, P.CLOCK_HI, 3);
        set(71, y, back + 1, P.PLANT);
        extras.add(new Extra(80, y + 1, back - 3, 3, "bell", 0, 0));
        extras.add(new Extra(76, y + 1, back - 3, 3, "lamp", 0, 0));
        extras.add(new Extra(84, y, back, 3, "chest:hotel_reception", 0, 0));
        extras.add(new Extra(77, y + 1, back - 3, 3, "phone", 0, 0));
    }

    /** Brass and crystal: a rod from the ceiling (top), rings of candles around it. */
    private void chandelier(int cx, int top, int cz, int drop, int rad, boolean big) {
        int hub = top - drop;
        for (int y = top; y > hub; y--) {
            set(cx, y, cz, P.ROD);
        }
        set(cx, hub, cz, P.HUB);
        ring(cx, hub, cz, rad);
        if (big) {
            ring(cx, hub + 2, cz, rad - 2);
            ring(cx, hub - 2, cz, 2);
            set(cx, hub - 1, cz, P.ROD);
            set(cx, hub - 2, cz, P.HUB);
        }
    }

    private void ring(int cx, int y, int cz, int rad) {
        for (int a = -rad; a <= rad; a++) {
            for (int b = -rad; b <= rad; b++) {
                double q = Math.hypot(a, b);
                if (Math.abs(q - rad) < 0.5) {
                    set(cx + a, y, cz + b, P.RING);
                } else if (q < rad && q > 0 && (a == 0 || b == 0)) {
                    set(cx + a, y, cz + b, P.ARM, a == 0 ? 1 : 0);
                }
            }
        }
    }

    // --- dining hall ----------------------------------------------------------------------------------------------------

    private void dining() {
        for (int z = DZ0 - 1; z <= DZ1 + 1; z++) {
            for (int x = DX0 - 1; x <= DX1 + 1; x++) {
                boolean shell = x < DX0 || z < DZ0 || x > DX1 || z > DZ1;
                for (int y = 6; y <= 17; y++) {
                    if (shell) {
                        if (y >= 7 && y <= 9 && mask[1][i(x, z)] == CORR) {
                            continue;
                        }
                        set(x, y, z, y == 6 || y == 10 || y == 16 || y == 17 ? P.BEAM : y <= 8 ? P.PANEL : P.PAPER_1);
                    } else {
                        set(x, y, z, y == 6 ? P.PARQUET : y == 17 ? (x - DX0) % 9 == 4 || (z - DZ0) % 8 == 4 ? P.BEAM : P.CEILING : P.AIR);
                    }
                }
            }
        }
        for (int k = 0; k < 3; k++) {
            chandelier(59 + k * 20, 16, 124, 4, 3, false);
        }
        for (int x = DX0 + 5; x <= DX1 - 4; x += 7) {
            for (int j = 0; j < 4; j++) {
                int z = DZ0 + 4 + j * 6;
                if (Math.abs(x - 79) < 4 || (Math.abs(x - 62) < 3 || Math.abs(x - 97) < 3) && j == 0) {
                    continue;                                                  // the way through
                }
                set(x, 7, z, P.TABLE);
                for (int d = 0; d < 4; d++) {
                    set(x + DX[d], 7, z + DZ[d], P.DINING_CHAIR, (d + 2) & 3);
                }
                if (r.chance(0.6)) {
                    set(x, 8, z, P.CANDELABRA);
                }
            }
        }
        for (int z = DZ0 + 3; z <= DZ1 - 3; z += 5) {
            set(DX0, 9, z, r.chance(0.8) ? P.SCONCE : P.SCONCE_OFF, 0);
            set(DX1, 9, z, r.chance(0.8) ? P.SCONCE : P.SCONCE_OFF, 2);
            set(DX0, 7, z + 2, P.SIDEBOARD, 0);
            set(DX1, 7, z + 2, P.SIDEBOARD, 2);
        }
        for (int x = DX0 + 7; x < DX1; x += 12) {
            if (mask[1][i(x, DZ1 + 1)] != CORR) {
                set(x, 9, DZ1, plus(P.PAINTING_0, r.nextInt(8)), 3);
            }
            if (mask[1][i(x, DZ0 - 1)] != CORR) {
                set(x, 9, DZ0, plus(P.PAINTING_0, r.nextInt(8)), 1);
            }
        }
        for (int x = DX0 + 3; x <= DX1; x += 9) {
            for (int z = DZ0 + 3; z <= DZ1; z += 9) {
                if (get(x, 10, z) == P.AIR) {
                    set(x, 10, z, P.GLOW);
                }
            }
        }
        extras.add(new Extra(DX0, 7, DZ1, 0, "chest:hotel_room", 0, 0));
    }

    // --- basement -------------------------------------------------------------------------------------------------------

    private void basement() {
        for (int z = 3; z <= W - 3; z++) {
            for (int x = 3; x <= W - 3; x++) {
                boolean hall = x >= DX0 && x <= DX1 && z >= DZ0 && z <= DZ1;
                boolean hs = !hall && x >= DX0 - 1 && x <= DX1 + 1 && z >= DZ0 - 1 && z <= DZ1 + 1;
                set(x, 0, z, hall ? P.GRATE : P.B_FLOOR);
                set(x, 5, z, P.B_CEIL);
                if (hs) {
                    boolean open = Math.abs((x - DX0) % 21 - 10) <= 2 && (z == DZ0 - 1 || z == DZ1 + 1) || (x == DX0 - 1 || x == DX1 + 1) && Math.abs(z - 124) <= 2;
                    for (int y = 1; y <= 4; y++) {
                        set(x, y, z, open && y <= 3 ? P.AIR : P.BRICK);
                    }
                    continue;
                }
                // brick walls on a grid of 19 with wide arches: a chain of cellars
                int gx = (x - 3) % 19, gz = (z - 3) % 19;
                boolean wall = gx == 0 && x > 3 || gz == 0 && z > 3;
                boolean arch = gx == 0 && gz != 0 ? Math.abs(gz - 9) <= 2 || Hashing.unit(Hashing.hash(x / 19, z / 19, 7, vx)) < 0.3 && Math.abs(gz - 9) <= 6
                        : gz == 0 && gx != 0 && (Math.abs(gx - 9) <= 2 || Hashing.unit(Hashing.hash(x / 19, z / 19, 8, vz)) < 0.3 && Math.abs(gx - 9) <= 6);
                for (int y = 1; y <= 4; y++) {
                    set(x, y, z, wall && !hall && (!arch || y == 4) ? P.BRICK : P.AIR);
                }
                if (!wall && !hall) {
                    if (gz == 4) {
                        set(x, 4, z, P.PIPE_X);
                    } else if (gx == 14) {
                        set(x, 4, z, P.PIPE_Z);
                    } else if (gx == 9 && gz == 9 && r.chance(0.75)) {
                        set(x, 5, z, P.B_LAMP);
                    }
                }
            }
        }
        // boiler hall: six riveted boilers, fire still behind some doors
        for (int k = 0; k < 6; k++) {
            int bx0 = DX0 + 5 + k * 10;
            for (int z = DZ0 + 6; z <= DZ0 + 15; z++) {
                for (int a = 0; a < 5; a++) {
                    for (int y = 1; y <= 4; y++) {
                        boolean corner = (a == 0 || a == 4) && y == 4;
                        if (!corner) {
                            set(bx0 + a, y, z, z == DZ0 + 6 || z == DZ0 + 15 ? P.BOILER_CAP : P.BOILER);
                        }
                    }
                }
            }
            set(bx0 + 2, 1, DZ0 + 16, P.BOILER_DOOR, 1);
            set(bx0 + 2, 2, DZ0 + 16, P.BOILER_GAUGE, 1);
            for (int z = DZ0; z < DZ0 + 6; z++) {
                set(bx0 + 2, 3, z, P.PIPE_Z);
            }
            for (int y = 1; y <= 4; y++) {
                set(bx0 + 1, y, DZ0 + 17 + 5, P.PIPE_Y);
            }
        }
        for (int x = DX0; x <= DX1; x++) {
            set(x, 4, DZ1 - 3, P.PIPE_X);
            set(x, 4, DZ1 - 4, P.PIPE_X);
            if ((x - DX0) % 12 == 6) {
                set(x, 5, DZ1 - 7, P.B_LAMP);
            }
        }
        // vault, as before
        for (int a = 0; a < Hotel.VS; a++) {
            for (int b = 0; b < Hotel.VS; b++) {
                boolean shell = a == 0 || b == 0 || a == Hotel.VS - 1 || b == Hotel.VS - 1;
                for (int y = 0; y <= 5; y++) {
                    boolean door = a == Hotel.VS / 2 && b == Hotel.VS - 1 && (y == 1 || y == 2);
                    set(vx + a, y, vz + b, (y == 0 || y == 5 || shell) && !door ? P.SECURITY : P.AIR);
                }
            }
        }
        for (int a = -1; a <= Hotel.VS; a++) {
            for (int b = Hotel.VS; b <= Hotel.VS + 2; b++) {
                for (int y = 1; y <= 3; y++) {
                    set(vx + a, y, vz + b, P.AIR);
                }
            }
        }
        set(vx + Hotel.VS / 2, 5, vz + Hotel.VS / 2, P.B_LAMP);
        set(vx + Hotel.VS / 2, 5, vz + Hotel.VS + 1, P.B_LAMP);
        // things people left down here
        for (int k = 0; k < 90; k++) {
            int x = 5 + r.nextInt(W - 10), z = 5 + r.nextInt(W - 10);
            if (mask[0][i(x, z)] != CORR || get(x, 1, z) != P.AIR || (x - 3) % 19 == 9 || (z - 3) % 19 == 9 || (x - 3) % 19 == 8 || (z - 3) % 19 == 8 || (x - 3) % 19 == 10 || (z - 3) % 19 == 10) {
                continue;
            }
            set(x, 1, z, r.chance(0.55) ? P.CRATE : r.chance(0.5) ? P.LINEN : P.LUGGAGE, r.nextInt(4));
            if (r.chance(0.3)) {
                set(x, 2, z, P.CRATE);
            }
        }
    }

    // --- rooms ----------------------------------------------------------------------------------------------------------

    /** Numbers in the order in which the rooms lie along the corridors (sweeping by wing). */
    private void number() {
        for (int lv = 1; lv < STOREYS; lv++) {
            List<Room> own = new ArrayList<>();
            for (Room q : rooms) {
                if (q.lv == lv && !q.kind.equals("bath") && !q.kind.equals("niche")) {
                    own.add(q);
                }
            }
            own.sort((a, b) -> {
                int wa = wing(a.dx, a.dz) * 100 + a.dz / 20, wb = wing(b.dx, b.dz) * 100 + b.dz / 20;
                return wa != wb ? wa - wb : a.dx != b.dx ? a.dx - b.dx : a.dz - b.dz;
            });
            int n = 1;
            for (Room q : own) {
                q.number = n <= 99 ? lv * 100 + n++ : 0;
            }
        }
    }

    private void put(Room q, int u, int d, int y, P p, int dir) {
        if (u >= 0 && d >= 0 && u < q.w && d < q.d && !(d == 0 && u == q.u0 && y <= 2)) {
            set(q.x(u, d), q.lv * 6 + q.h + y, q.z(u, d), p, dir);
        }
    }

    private void furnish(Room q) {
        int far = q.dir;                                                       // looks at the far wall
        int back = (q.dir + 2) & 3;                                            // looks at the door
        int right = q.side;
        int left = (q.side + 2) & 3;
        int y0 = q.lv * 6 + q.h;
        int wing = wing(q.dx, q.dz);
        P chair = r.chance(0.5) ? P.CHAIR_RED : P.CHAIR_GREEN;
        if (q.kind.equals("niche")) {
            put(q, 0, 1, 1, chair, right);
            put(q, 2, 1, 1, r.chance(0.6) ? chair : P.PLANT, left);
            put(q, 1, 1, 1, P.VASE_TABLE, back);
            put(q, 1, 1, 2, plus(P.PAINTING_0, r.nextInt(8)), back);
            return;
        }
        // door, frame and number
        boolean bath = q.kind.equals("bath");
        boolean locked = q.kind.equals("locked");
        boolean open = !locked && r.chance(bath ? 0.7 : 0.45);
        set(q.dx, y0, q.dz, bath ? P.BATH_FLOOR : P.PARQUET);
        set(q.dx, y0 + 1, q.dz, locked ? P.LOCKED_LO : open ? P.DOOR_OPEN_LO : P.DOOR_LO, q.dir);
        set(q.dx, y0 + 2, q.dz, locked ? P.LOCKED_HI : open ? P.DOOR_OPEN_HI : P.DOOR_HI, q.dir);
        set(q.dx, y0 + 3, q.dz, P.BEAM);
        if (bath) {                                                            // nothing of the bedroom stands in front of it
            int fx = q.dx - DX[q.dir], fz = q.dz - DZ[q.dir];
            for (int k = 1; k <= 2; k++) {
                set(fx, y0 + k, fz, P.AIR);
            }
            extras.removeIf(e -> e.x == fx && e.z == fz && e.y == y0 + 1);
        }
        if (q.number > 0) {
            extras.add(new Extra(q.dx - DX[q.dir], y0 + 3, q.dz - DZ[q.dir], back, "number", q.number, 0));
        }
        int l = q.d - 1;
        int m = q.w / 2 - 1;
        boolean lampOn = r.chance(bath ? 0.85 : 0.6);
        switch (q.kind) {
            case "bath" -> {
                for (int u = -1; u <= q.w; u++) {
                    for (int d = -1; d <= q.d; d++) {
                        int px = q.x(u, d), pz = q.z(u, d);
                        boolean shell = u < 0 || d < 0 || u == q.w || d == q.d;
                        if (!shell) {
                            set(px, y0, pz, P.BATH_FLOOR);
                        }
                    }
                }
                for (int y = 1; y <= 3; y++) {                                 // tiles on the walls that nobody else sees
                    for (int u = 0; u < q.w; u++) {
                        tile(q, u, q.d, y0 + y);
                    }
                    for (int d = 0; d < q.d; d++) {
                        tile(q, -1, d, y0 + y);
                        tile(q, q.w, d, y0 + y);
                    }
                }
                put(q, 0, l, 1, P.TUB_A, right);
                put(q, 1, l, 1, P.TUB_B, right);
                int tu = q.u0 == q.w - 1 ? 0 : q.w - 1;
                put(q, tu, 0, 1, P.TOILET, tu == 0 ? right : left);
                put(q, q.w - 1, l, 1, P.BASIN, back);
                put(q, q.w - 1, l, 2, P.MIRROR, back);
            }
            case "guest", "locked" -> {
                put(q, m, l, 1, P.BED_0, back);
                put(q, m + 1, l, 1, P.BED_1, back);
                put(q, m, l - 1, 1, P.BED_2, back);
                put(q, m + 1, l - 1, 1, P.BED_3, back);
                put(q, m - 1, l, 1, P.NIGHT, back);
                put(q, m + 2, l, 1, P.NIGHT, back);
                put(q, m, l, 3, plus(P.PAINTING_0, r.nextInt(8)), back);
                int s = q.u0 < q.w / 2 ? q.w - 1 : 0;
                int in = s == 0 ? right : left;
                if (q.d >= 6) {
                    put(q, s, 0, 1, P.WARDROBE_LO, in);
                    put(q, s, 0, 2, P.WARDROBE_HI, in);
                    put(q, s, 2, 1, P.DRESSER, in);
                    put(q, s, 2, 2, r.chance(0.12) ? P.TV : r.chance(0.3) ? P.PHONE : P.MIRROR, in);
                }
                if (q.w >= 6) {
                    int o = q.w - 1 - s;
                    put(q, o, Math.max(1, l - 3), 1, chair, o == 0 ? right : left);
                    put(q, o, Math.max(2, l - 2), 1, P.VASE_TABLE, o == 0 ? right : left);
                    if (q.w >= 8) {
                        put(q, o, l, 1, P.PLANT, back);
                    }
                    int beside = o == 0 ? 1 : o - 1;
                    if (q.d >= 7 && q.u0 != o && q.u0 != beside) {             // a writing desk
                        put(q, o, 1, 1, P.DESK, o == 0 ? right : left);
                        put(q, beside, 1, 1, P.STOOL, o == 0 ? left : right);
                    }
                }
                if (locked) {
                    extras.add(new Extra(q.x(s, 1), y0 + 1, q.z(s, 1), in, "chest:hotel_room", 0, 0));
                } else if (r.chance(0.22)) {
                    extras.add(new Extra(q.x(s, Math.min(3, l - 1)), y0 + 1, q.z(s, Math.min(3, l - 1)), in, "chest:hotel_room", 0, 0));
                } else if (r.chance(0.3)) {
                    put(q, s, Math.min(3, l - 1), 1, P.LUGGAGE, in);
                }
            }
            case "twin" -> {
                for (int k = 0; k < 2; k++) {
                    int u = k == 0 ? 0 : q.w - 2;
                    put(q, u, l, 1, P.BED_0, back);
                    put(q, u + 1, l, 1, P.BED_1, back);
                    put(q, u, l - 1, 1, P.BED_2, back);
                    put(q, u + 1, l - 1, 1, P.BED_3, back);
                }
                put(q, q.w / 2, l, 1, P.NIGHT, back);
                put(q, q.w / 2, l, 3, plus(P.PAINTING_0, r.nextInt(8)), back);
                put(q, 0, 2, 1, P.DESK, right);
                put(q, 1, 2, 1, P.STOOL, left);
                put(q, q.w - 1, 2, 1, P.WARDROBE_LO, left);
                put(q, q.w - 1, 2, 2, P.WARDROBE_HI, left);
                if (q.d >= 8) {
                    put(q, 0, 4, 1, chair, right);
                    put(q, q.w - 1, 4, 1, P.DRESSER, left);
                    put(q, q.w - 1, 4, 2, P.MIRROR, left);
                }
                if (r.chance(0.25)) {
                    extras.add(new Extra(q.x(q.w - 1, 3), y0 + 1, q.z(q.w - 1, 3), left, "chest:hotel_room", 0, 0));
                }
            }
            case "lounge", "salon" -> {
                int cu = q.w / 2, cd = q.d / 2;
                put(q, cu, cd, 1, P.VASE_TABLE, back);
                put(q, cu - 2, cd, 1, chair, right);
                put(q, cu + 2, cd, 1, chair, left);
                put(q, cu, Math.min(l, cd + 2), 1, chair, back);
                put(q, 0, l, 1, P.CLOCK_LO, back);
                put(q, 0, l, 2, P.CLOCK_HI, back);
                put(q, q.w - 1, l, 1, P.PLANT, back);
                put(q, cu, l, 3, plus(P.PAINTING_0, r.nextInt(8)), back);
                if (q.kind.equals("salon")) {
                    put(q, 0, 1, 1, P.SIDEBOARD, right);
                    put(q, 0, 1, 2, P.CANDELABRA, right);
                    put(q, q.w - 1, 1, 2, P.MIRROR, left);
                }
                lampOn = true;
            }
            case "library" -> {
                for (int d = 1; d <= l; d++) {
                    for (int y = 1; y <= 3; y++) {
                        put(q, 0, d, y, P.BOOKS, right);
                        put(q, q.w - 1, d, y, P.BOOKS, left);
                    }
                }
                put(q, q.w / 2, l - 1, 1, P.DESK, back);
                put(q, q.w / 2, l, 1, chair, back);
                lampOn = true;
            }
            case "linen", "service" -> {
                for (int u = 0; u < q.w; u++) {
                    put(q, u, l, 1, u % 2 == 0 ? P.LINEN : P.CRATE, back);
                    if (r.chance(0.6)) {
                        put(q, u, l, 2, P.LINEN, back);
                    }
                }
                put(q, q.u0 == 0 ? q.w - 1 : 0, 1, 1, r.chance(0.6) ? P.CART : P.ICE, q.u0 == 0 ? left : right);
            }
            case "phone" -> {
                put(q, q.w / 2, l, 1, P.DESK, back);
                put(q, q.w / 2, l, 2, P.PHONE, back);
                put(q, q.w / 2, l - 1, 1, P.STOOL, far);
            }
            default -> {
                put(q, 0, l, 3, P.COBWEB, back);
                put(q, q.w - 1, l, 1, P.LUGGAGE, back);
            }
        }
        int cx = q.x(q.w / 2, q.d / 2), cz = q.z(q.w / 2, q.d / 2);
        if (get(cx, y0 + 4, cz) == P.CEILING && !locked) {
            set(cx, y0 + 4, cz, lampOn ? P.LAMP : P.LAMP_OFF);
        }
        // carpet of the wing stays; salons and libraries have parquet around it
        if (q.kind.equals("salon") || q.kind.equals("library") || q.kind.equals("linen") || q.kind.equals("service")) {
            for (int u = 0; u < q.w; u++) {
                for (int d = 0; d < q.d; d++) {
                    if (u == 0 || d == 0 || u == q.w - 1 || d == l || q.kind.equals("linen") || q.kind.equals("service")) {
                        set(q.x(u, d), y0, q.z(u, d), P.PARQUET);
                    }
                }
            }
        }
        if (wing < 0) {
            throw new IllegalStateException();
        }
    }

    /** Pale green tiles on a bathroom wall, unless the wall is shared with somebody else. */
    private void tile(Room q, int u, int d, int y) {
        int px = q.x(u, d), pz = q.z(u, d);
        if (!in(px, pz)) {
            return;
        }
        int ox = u < 0 ? q.x(-2, d) : u == q.w ? q.x(q.w + 1, d) : q.x(u, q.d + 1);
        int oz = u < 0 ? q.z(-2, d) : u == q.w ? q.z(q.w + 1, d) : q.z(u, q.d + 1);
        byte m = in(ox, oz) ? mask[q.lv][i(ox, oz)] : WALL;
        if (m == FREE || m == WALL) {
            set(px, y, pz, P.BATH_TILE);
        }
    }

    // --- light and signs ------------------------------------------------------------------------------------------------

    private void lights() {
        for (int lv = 1; lv < STOREYS; lv++) {
            int k = 0;
            for (int[] c : centers.get(lv)) {
                k++;
                if (k % 5 != 3 || row(lv, c[0], c[1], c[2]) < 0) {
                    continue;
                }
                int h = height[lv][i(c[0], c[1])];
                int s = (c[2] + (k % 10 == 3 ? 1 : 3)) & 3;
                int px = c[0] + DX[s], pz = c[1] + DZ[s];
                int y = lv * 6 + h + 2;
                byte m = in(px + DX[s], pz + DZ[s]) ? mask[lv][i(px + DX[s], pz + DZ[s])] : WALL;
                P behind = get(px + DX[s], y, pz + DZ[s]);
                if ((m == FREE || m == WALL) && behind != P.DOOR_HI && behind != P.DOOR_OPEN_HI && behind != P.LOCKED_HI && behind != P.AIR && get(px, y, pz) == P.AIR) {
                    set(px, y, pz, r.chance(0.8) ? P.SCONCE : P.SCONCE_OFF, (s + 2) & 3);
                } else if (get(c[0], y + 2, c[1]) == P.CEILING) {
                    set(c[0], y + 2, c[1], r.chance(0.6) ? P.LAMP : P.LAMP_OFF);
                }
            }
            // dead ends: something at the end of the corridor, never nothing
            for (int[] c : centers.get(lv)) {
                for (int e = 0; e < 2; e++) {
                    int d = (c[2] + e * 2) & 3;
                    int wx = c[0] + DX[d], wz = c[1] + DZ[d];
                    if (!in(wx, wz) || mask[lv][i(wx, wz)] == CORR || row(lv, c[0], c[1], d) < 0) {
                        continue;
                    }
                    int y = lv * 6 + height[lv][i(c[0], c[1])];
                    P b = get(wx, y + 2, wz);
                    if (b.ordinal() >= P.PAPER_0.ordinal() && b.ordinal() <= P.PANEL.ordinal() && get(c[0], y + 2, c[1]) == P.AIR) {
                        set(c[0], y + 2, c[1], plus(P.PAINTING_0, r.nextInt(8)), (d + 2) & 3);
                    }
                }
            }
        }
    }

    /** Brass signs at junctions: most tell the truth. Text ids: 0 lobby, 1 dining room, 2 stairs, 3.. rooms (see HotelGrandBlocks). */
    private void signs() {
        for (int lv = 1; lv < STOREYS; lv++) {
            int[] lobby = flow(lv, 0);
            int[] stairs = flow(lv, 1);
            List<int[]> cs = centers.get(lv);
            List<int[]> made = new ArrayList<>();
            for (int t = 0; t < 700 && made.size() < 26; t++) {
                int[] c = cs.get(r.nextInt(cs.size()));
                boolean near = false;
                for (int[] q : made) {
                    near |= Math.abs(q[0] - c[0]) + Math.abs(q[1] - c[1]) < 14;
                }
                if (near || row(lv, c[0], c[1], c[2]) < 0) {
                    continue;
                }
                int s = (c[2] + (r.chance(0.5) ? 1 : 3)) & 3;
                int px = c[0] + DX[s], pz = c[1] + DZ[s];
                int y = lv * 6 + height[lv][i(c[0], c[1])] + 2;
                P behind = get(px + DX[s], y, pz + DZ[s]);
                boolean wall = behind.ordinal() >= P.PAPER_0.ordinal() && behind.ordinal() <= P.PANEL.ordinal();
                if (!wall || get(px, y, pz) != P.AIR) {
                    continue;
                }
                double u = r.nextDouble();
                int text;
                int go;
                if (u < 0.35 && lv <= 3) {
                    text = lv == 1 && r.chance(0.3) ? 1 : 0;
                    go = text == 1 ? toward(c[0], c[1], 79, 124, c[2]) : step(lobby, c);
                } else if (u < 0.6) {
                    text = 2;
                    go = step(stairs, c);
                } else {
                    Room best = null;
                    for (Room q : rooms) {
                        if (q.lv == lv && q.number > 0 && (best == null || r.chance(0.05))) {
                            best = q;
                        }
                    }
                    if (best == null) {
                        continue;
                    }
                    text = 3 + (lv - 1) * 2 + (best.number % 100 > 49 ? 1 : 0);
                    go = toward(c[0], c[1], best.dx, best.dz, c[2]);
                }
                if (go < 0) {
                    continue;
                }
                if (r.chance(0.12)) {
                    go = (go + 2) & 3;                                         // this one lies
                }
                int face = (s + 2) & 3;                                        // the sign looks at the reader; the reader's right hand is counter-clockwise from it
                int arrow = go == ((face + 3) & 3) ? 1 : 0;
                extras.add(new Extra(px, y, pz, face, "sign", text, arrow));
                made.add(c);
            }
        }
    }

    private int toward(int x, int z, int tx, int tz, int runDir) {
        int a = runDir % 2 == 0 ? tx - x : tz - z;
        return runDir % 2 == 0 ? a > 0 ? 0 : 2 : a > 0 ? 1 : 3;
    }

    /** Distance along the corridors of a level to the lobby (0) or to the next staircase (1). */
    private int[] flow(int lv, int what) {
        int[] d = new int[W * W];
        java.util.Arrays.fill(d, Integer.MAX_VALUE);
        java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        for (int z = 3; z <= W - 3; z++) {
            for (int x = 3; x <= W - 3; x++) {
                if (mask[lv][i(x, z)] != CORR) {
                    continue;
                }
                boolean seed = false;
                for (int k = 0; k < 4; k++) {
                    seed |= what == 0 && in(x + DX[k], z + DZ[k]) && mask[lv][i(x + DX[k], z + DZ[k])] == HALL && z < DZ0 - 2;
                }
                if (what == 1) {
                    for (int[] s : stairsUp) {
                        seed |= s[0] == lv && Math.abs(s[12] - x) + Math.abs(s[13] - z) <= 1 || s[0] + 1 == lv && Math.abs(s[9] - x) + Math.abs(s[10] - z) <= 1;
                    }
                }
                if (seed) {
                    d[i(x, z)] = 0;
                    q.add(i(x, z));
                }
            }
        }
        while (!q.isEmpty()) {
            int c = q.poll();
            for (int k = 0; k < 4; k++) {
                int n = c + DX[k] + DZ[k] * W;
                if (mask[lv][n] == CORR && d[n] == Integer.MAX_VALUE) {
                    d[n] = d[c] + 1;
                    q.add(n);
                }
            }
        }
        return d;
    }

    private int step(int[] flow, int[] c) {
        int here = flow[i(c[0], c[1])];
        if (here == Integer.MAX_VALUE) {
            return -1;
        }
        int a = c[2], b = (c[2] + 2) & 3;
        int fa = flow[i(c[0] + DX[a], c[1] + DZ[a])], fb = flow[i(c[0] + DX[b], c[1] + DZ[b])];
        return fa == fb ? -1 : fa < fb ? a : b;
    }

    // --- for spawning and tests -----------------------------------------------------------------------------------------

    /** First free y (region-local offset) of the floor at (x, z) on a level, or -1. */
    public int walk(int x, int z, int lv) {
        if (lv < 0 || lv >= STOREYS || !in(x, z)) {
            return -1;
        }
        byte m = mask[lv][i(x, z)];
        if (m == FREE || m == WALL || m == STAIRS || m == HALL && lv == 2 && z >= DZ0 - 1 || m == HALL && lv >= 2 && !gallery(x, z)) {
            return -1;
        }
        if (lv == 0) {
            return 1;
        }
        return lv * 6 + (m == HALL ? 0 : height[lv][i(x, z)]) + 1;
    }

    /** Whether a body can be in this voxel (doors count as passable, locked ones do not). */
    static boolean passable(P p) {
        return switch (p) {
            case AIR, GLOW, SCONCE, SCONCE_OFF, DOOR_LO, DOOR_HI, DOOR_OPEN_LO, DOOR_OPEN_HI, PAINTING_0, PAINTING_1, PAINTING_2, PAINTING_3, PAINTING_4, PAINTING_5,
                    PAINTING_6, PAINTING_7, COBWEB, MIRROR, PAPERS -> true;
            default -> false;
        };
    }

    public List<Extra> extras() {
        return extras;
    }

    int stairCount(int lv) {
        int n = 0;
        for (int[] s : stairsUp) {
            n += s[0] == lv ? 1 : 0;
        }
        return n;
    }
}
