package de.officerooms.megastructure;

import de.officerooms.core.Hashing;
import java.util.ArrayList;
import java.util.List;

/**
 * 0.51.0 (content version 9): Level 37.1, "The Deep End". A neglected copy of the Poolrooms in the five storeys
 * directly beneath them (same region, 160 x 160 blocks, 28 high). Our own interpretation of the descriptions on the
 * Backrooms wikis:
 * <ul>
 *     <li>haphazardly separated rooms, each with its own detail: dark pools with ledges and ladders, long narrow
 *     flooded channels that end blind ("dead ends"), unfinished halls of bare concrete with rebar and plank bridges,
 *     arcades with shallow water;</li>
 *     <li>murky deep water everywhere (the biome tints it green), mixed tiles: white porcelain, dark blue, yellowed and
 *     grey ones, cracked and missing tiles, filthy grout;</li>
 *     <li>light only from sparse openings in the walls and cold strips in the channels;</li>
 *     <li>rooms joined by small half-submerged tunnels you have to swim through (one block of air).</li>
 * </ul>
 * You come in through a dark opening at the bottom of an extremely deep pool of the Poolrooms ({@link Poolrooms.Site#wellX})
 * and leave by a spiral staircase that climbs up into a drained pool of the Poolrooms ({@link Poolrooms.Site#exitX}).
 * A filtration room in the farthest pool hall is the vault (security door level 3).
 */
public final class DeepEnd {

    public static final int STOREYS = 5;
    public static final int H = STOREYS * 6 - 2;
    /** Top water block (offset in the band); ledges have their surface here, so you walk at WALK. */
    public static final int WL = 14;
    public static final int WALK = WL + 1;
    static final int W = 160;

    static final byte K_OFFICE = 0, K_SOLID = 1, K_WATER = 2, K_LEDGE = 3, K_PILLAR = 4, K_VWALL = 5, K_VAULT = 6;
    public static final byte T_WHITE = 0, T_BLUE = 1, T_YELLOW = 2, T_GRAY = 3, T_CONCRETE = 4;
    public static final int R_POOL = 0, R_CHANNEL = 1, R_UNFINISHED = 2, R_ARCADE = 3;

    public enum Part {
        AIR, OFFICE, WATER, TILE_WHITE, TILE_BLUE, TILE_YELLOW, TILE_GRAY, TILE_CRACKED, TILE_BROKEN, CONCRETE, LAMP, STRIP,
        LADDER_E, LADDER_S, LADDER_W, LADDER_N, REBAR, REBAR_WET, PLANK, STEP_E, STEP_S, STEP_W, STEP_N, VAULT_WALL, VAULT_LAMP
    }

    /** Spiral cells around the centre, in climbing order. */
    static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};

    public record Spot(int lx, int lz, int facing, int index) {
    }

    public static final class Site {
        public final int rx;
        public final int rz;
        public final int yBase;
        /** Absolute Y of the Poolrooms band (the well and the exit go up into it). */
        public final int poolBase;
        final byte[] kind = new byte[W * W];
        final byte[] bottom = new byte[W * W];
        final byte[] ceil = new byte[W * W];
        final byte[] style = new byte[W * W];
        final byte[] room = new byte[W * W];
        final boolean[] lamp = new boolean[W * W];
        final boolean[] strip = new boolean[W * W];
        final boolean[] rebar = new boolean[W * W];
        final boolean[] plank = new boolean[W * W];
        /** Pool ladder on a ledge: 1 + facing (0 E, 1 S, 2 W, 3 N), 0 = none. */
        final byte[] ladder = new byte[W * W];
        /** The entrance hole (2 x 2) and its tile collar; the exit shaft centre. */
        public int holeX = -1, holeZ = -1;
        public int exitX = -1, exitZ = -1;
        /** Vault (filtration room): outer box, door column and its facing (outwards), chest. */
        public int[] vault;
        public int doorX, doorZ, doorFacing;
        public final List<Spot> notes = new ArrayList<>();
        public final List<Spot> crates = new ArrayList<>();

        Site(int rx, int rz, int yBase, int poolBase) {
            this.rx = rx;
            this.rz = rz;
            this.yBase = yBase;
            this.poolBase = poolBase;
        }

        static int i(int lx, int lz) {
            return lz * W + lx;
        }

        public boolean inBand(int y) {
            return y >= yBase && y < yBase + H;
        }

        /** Room style at (lx, lz) (0 pool, 1 channel, 2 unfinished, 3 arcade), -1 outside the rooms. */
        public int roomAt(int lx, int lz) {
            if (lx <= 0 || lz <= 0 || lx >= W || lz >= W) {
                return -1;
            }
            int k = kind[i(lx, lz)];
            return k == K_WATER || k == K_LEDGE ? room[i(lx, lz)] : -1;
        }

        public boolean hole(int lx, int lz) {
            return holeX >= 0 && lx >= holeX && lx <= holeX + 1 && lz >= holeZ && lz <= holeZ + 1;
        }

        boolean collar(int lx, int lz) {
            return holeX >= 0 && lx >= holeX - 1 && lx <= holeX + 2 && lz >= holeZ - 1 && lz <= holeZ + 2 && !hole(lx, lz);
        }

        /** Index of the spiral cell (0..7), 8 for the centre post, -1 outside the shaft. */
        public int shaft(int lx, int lz) {
            if (exitX < 0 || Math.abs(lx - exitX) > 1 || Math.abs(lz - exitZ) > 1) {
                return -1;
            }
            int dx = lx - exitX;
            int dz = lz - exitZ;
            if (dx == 0 && dz == 0) {
                return 8;
            }
            for (int r = 0; r < 8; r++) {
                if (RING[r][0] == dx && RING[r][1] == dz) {
                    return r;
                }
            }
            return -1;
        }

        /** Climbing direction onto spiral cell r (0 E, 1 S, 2 W, 3 N). */
        static int stepFacing(int r) {
            int[] a = RING[(r + 7) % 8];
            int[] b = RING[r];
            int dx = b[0] - a[0];
            int dz = b[1] - a[1];
            return dx > 0 ? 0 : dz > 0 ? 1 : dx < 0 ? 2 : 3;
        }

        /** Absolute Y of the topmost step: the floor of the drained pool in the Poolrooms above. */
        public int stepTop() {
            return poolBase + Poolrooms.FLOOR - 2;
        }

        /** The spiral and the hole reach above the band (slab and Poolrooms floor): block for absolute y there. */
        public Part above(int lx, int y, int lz) {
            if (hole(lx, lz)) {
                return y <= poolBase + 1 ? Part.WATER : null;
            }
            int r = shaft(lx, lz);
            if (r >= 0 && y <= stepTop()) {
                return shaftPart(r, y);
            }
            return null;
        }

        Part shaftPart(int r, int y) {
            if (r == 8) {
                return Part.TILE_GRAY;
            }
            int step = y - (yBase + WALK);
            if (step >= 0 && Math.floorMod(step, 8) == r) {
                return Part.values()[Part.STEP_E.ordinal() + stepFacing(r)];
            }
            return Part.AIR;
        }

        public Part part(int lx, int off, int lz) {
            int i = i(lx, lz);
            byte k = kind[i];
            if (k == K_OFFICE) {
                return Part.OFFICE;
            }
            if (hole(lx, lz)) {
                return off >= bottom[i] ? Part.WATER : solid(lx, off, lz, style[i]);
            }
            int r = shaft(lx, lz);
            if (r >= 0 && off >= WALK) {
                return shaftPart(r, yBase + off);
            }
            if (off <= 0 || off >= H - 1) {
                return Part.CONCRETE;
            }
            if (collar(lx, lz) && off > WL && off < ceil[i]) {
                return solid(lx, off, lz, T_GRAY);
            }
            switch (k) {
                case K_WATER -> {
                    if (off < bottom[i]) {
                        return solid(lx, off, lz, style[i]);
                    }
                    if (off <= WL) {
                        return rebar[i] && off >= WL - 2 ? Part.REBAR_WET : Part.WATER;
                    }
                    if (off < ceil[i]) {
                        if (plank[i] && off == WALK) {
                            return Part.PLANK;
                        }
                        return rebar[i] && off <= WL + 2 ? Part.REBAR : Part.AIR;
                    }
                    if (off == ceil[i] && strip[i]) {
                        return Part.STRIP;
                    }
                    return solid(lx, off, lz, style[i]);
                }
                case K_LEDGE -> {
                    if (off <= WL) {
                        return solid(lx, off, lz, style[i]);
                    }
                    if (off == WALK && ladder[i] != 0) {
                        return Part.values()[Part.LADDER_E.ordinal() + ladder[i] - 1];
                    }
                    if (off < ceil[i]) {
                        return Part.AIR;
                    }
                    return solid(lx, off, lz, style[i]);
                }
                case K_VWALL -> {
                    if (off <= WL + 5) {
                        if (lx == doorX && lz == doorZ && (off == WALK || off == WALK + 1)) {
                            return Part.AIR;                                // the security door goes here
                        }
                        return Part.VAULT_WALL;
                    }
                    return off < ceil[i] ? Part.AIR : solid(lx, off, lz, style[i]);
                }
                case K_VAULT -> {
                    if (off <= WL) {
                        return Part.VAULT_WALL;
                    }
                    if (off <= WL + 4) {
                        return Part.AIR;
                    }
                    if (off == WL + 5) {
                        return vault != null && lx == (vault[0] + vault[2]) / 2 && lz == (vault[1] + vault[3]) / 2 ? Part.VAULT_LAMP : Part.VAULT_WALL;
                    }
                    return off < ceil[i] ? Part.AIR : solid(lx, off, lz, style[i]);
                }
                default -> {
                    if (lamp[i] && off == WL + 3) {
                        return Part.LAMP;
                    }
                    return solid(lx, off, lz, style[i]);
                }
            }
        }

        /** Wall and floor surface: the room's tile with cracked and missing ones, raw concrete in unfinished parts. */
        Part solid(int lx, int off, int lz, int st) {
            double h = Hashing.unit(Hashing.hash(yBase, lx, lz, off, 0x371));
            if (st == T_CONCRETE) {
                return h < 0.55 ? Part.CONCRETE : h < 0.62 ? Part.TILE_BROKEN : h < 0.8 ? Part.TILE_GRAY : Part.TILE_WHITE;
            }
            if (h < 0.05) {
                return Part.TILE_CRACKED;
            }
            if (h < 0.08) {
                return Part.TILE_BROKEN;
            }
            if (h < 0.12) {
                return Part.TILE_GRAY;                                      // off-coloured odd tiles everywhere
            }
            return switch (st) {
                case T_BLUE -> Part.TILE_BLUE;
                case T_YELLOW -> Part.TILE_YELLOW;
                case T_GRAY -> Part.TILE_GRAY;
                default -> Part.TILE_WHITE;
            };
        }
    }

    // ---------------------------------------------------------------------------------------------------------------

    private DeepEnd() {
    }

    /** Plan the Deep End under a Poolrooms site (needs the site's well and exit). */
    static Site build(Poolrooms.Site pool, int yBase) {
        Site s = new Site(pool.rx, pool.rz, yBase, pool.yBase);
        new Builder(s, new Hashing.Rng(Hashing.hash(pool.yBase * 31L + 371, pool.rx, pool.rz, 0x3710, 0)), pool).run();
        return s;
    }

    private static final class Builder {
        final Site s;
        final Hashing.Rng rng;
        final Poolrooms.Site pool;
        final List<int[]> leaves = new ArrayList<>();
        /** Split walls: {axis (0 = wall along z at x = pos), pos, thickness, from, to}. */
        final List<int[]> walls = new ArrayList<>();

        Builder(Site s, Hashing.Rng rng, Poolrooms.Site pool) {
            this.s = s;
            this.rng = rng;
            this.pool = pool;
        }

        void set(int lx, int lz, byte k, int bottom, int ceil, int style, int room) {
            int i = Site.i(lx, lz);
            s.kind[i] = k;
            s.bottom[i] = (byte) bottom;
            s.ceil[i] = (byte) Math.min(ceil, H - 2);
            s.style[i] = (byte) style;
            s.room[i] = (byte) room;
        }

        boolean open(int lx, int lz) {
            if (lx < 4 || lz < 4 || lx > W - 4 || lz > W - 4) {
                return false;
            }
            byte k = s.kind[Site.i(lx, lz)];
            return k == K_WATER || k == K_LEDGE;
        }

        void run() {
            for (int lz = 0; lz < W; lz++) {
                for (int lx = 0; lx < W; lx++) {
                    int i = Site.i(lx, lz);
                    s.kind[i] = lx == 0 || lz == 0 ? K_OFFICE : K_SOLID;
                    s.style[i] = T_GRAY;
                }
            }
            split(4, 4, W - 3, W - 3, 0);
            for (int k = 0; k < leaves.size(); k++) {
                leaves.set(k, carve(leaves.get(k)));
            }
            connect();
            landing();
            exit();
            vault();
            lamps();
            spots();
        }

        /** Haphazard BSP: uneven walls (1-3 thick) at uneven positions. */
        void split(int x0, int z0, int x1, int z1, int depth) {
            int w = x1 - x0;
            int d = z1 - z0;
            boolean canX = w >= 30;
            boolean canZ = d >= 30;
            if ((!canX && !canZ) || (depth >= 3 && Math.max(w, d) < 52 && rng.chance(0.4))) {
                leaves.add(new int[]{x0, z0, x1, z1});
                return;
            }
            boolean alongX = canX && (!canZ || (w > d ? rng.chance(0.75) : rng.chance(0.25)));
            int t = rng.range(1, 3);
            if (alongX) {
                int pos = x0 + rng.range(Math.max(14, w * 3 / 10), Math.min(w - 14 - t, w * 7 / 10));
                walls.add(new int[]{0, pos, t, z0, z1});
                split(x0, z0, pos, z1, depth + 1);
                split(pos + t, z0, x1, z1, depth + 1);
            } else {
                int pos = z0 + rng.range(Math.max(14, d * 3 / 10), Math.min(d - 14 - t, d * 7 / 10));
                walls.add(new int[]{1, pos, t, x0, x1});
                split(x0, z0, x1, pos, depth + 1);
                split(x0, pos + t, x1, z1, depth + 1);
            }
        }

        int[] carve(int[] l) {
            int x0 = l[0], z0 = l[1], x1 = l[2] - 1, z1 = l[3] - 1;
            double u = rng.nextDouble();
            int type = u < 0.42 ? R_POOL : u < 0.66 ? R_CHANNEL : u < 0.85 ? R_UNFINISHED : R_ARCADE;
            if ((x1 - x0) < 10 || (z1 - z0) < 10) {
                type = R_CHANNEL;
            }
            switch (type) {
                case R_POOL -> pool(x0, z0, x1, z1);
                case R_CHANNEL -> channels(x0, z0, x1, z1);
                case R_UNFINISHED -> unfinished(x0, z0, x1, z1);
                default -> arcade(x0, z0, x1, z1);
            }
            return new int[]{l[0], l[1], l[2], l[3], type};
        }

        /** Dark pools: deep water, a ledge along one or two walls with pool ladders. */
        void pool(int x0, int z0, int x1, int z1) {
            int st = rng.chance(0.4) ? T_WHITE : rng.chance(0.5) ? T_BLUE : T_GRAY;
            int bot = rng.range(1, 4);
            int c = rng.range(21, 26);
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    set(x, z, K_WATER, bot, c, st, R_POOL);
                }
            }
            int sides = 0;
            for (int side = 0; side < 4; side++) {
                if (!rng.chance(sides == 0 && side == 3 ? 1.0 : 0.45)) {
                    continue;
                }
                sides++;
                int wdt = rng.range(1, 2);
                for (int k = 0; k < wdt; k++) {
                    if (side == 0 || side == 2) {
                        int x = side == 0 ? x0 + k : x1 - k;
                        for (int z = z0; z <= z1; z++) {
                            set(x, z, K_LEDGE, bot, c, st, R_POOL);
                        }
                        if (k == wdt - 1) {
                            for (int z = z0 + 3; z <= z1 - 3; z += rng.range(6, 10)) {
                                s.ladder[Site.i(x, z)] = (byte) (1 + (side == 0 ? 0 : 2));
                            }
                        }
                    } else {
                        int z = side == 1 ? z0 + k : z1 - k;
                        for (int x = x0; x <= x1; x++) {
                            set(x, z, K_LEDGE, bot, c, st, R_POOL);
                        }
                        if (k == wdt - 1) {
                            for (int x = x0 + 3; x <= x1 - 3; x += rng.range(6, 10)) {
                                s.ladder[Site.i(x, z)] = (byte) (1 + (side == 1 ? 1 : 3));
                            }
                        }
                    }
                }
            }
        }

        /** Dead ends: parallel flooded channels under a low ceiling, joined at one end only, a cold strip of light. */
        void channels(int x0, int z0, int x1, int z1) {
            int st = rng.chance(0.7) ? T_YELLOW : T_WHITE;
            int c = WL + rng.range(4, 5);
            boolean alongX = (x1 - x0) >= (z1 - z0);
            boolean crossAtStart = rng.chance(0.5);
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    set(x, z, K_WATER, 1, c, st, R_CHANNEL);
                }
            }
            int a0 = alongX ? z0 : x0;
            int a1 = alongX ? z1 : x1;
            int b0 = alongX ? x0 : z0;
            int b1 = alongX ? x1 : z1;
            int a = a0;
            while (a <= a1) {
                int cw = rng.range(3, 5);
                int end = Math.min(a1, a + cw - 1);
                // a cold strip along the near edge of the channel's ceiling
                for (int b = b0; b <= b1; b++) {
                    int x = alongX ? b : a;
                    int z = alongX ? a : b;
                    if ((b & 1) == 0) {
                        s.strip[Site.i(x, z)] = true;
                    }
                }
                int wall = end + 1;
                if (wall >= a1) {
                    break;
                }
                for (int b = b0; b <= b1; b++) {
                    boolean cross = crossAtStart ? b <= b0 + 2 : b >= b1 - 2;
                    if (cross) {
                        continue;
                    }
                    int x = alongX ? b : wall;
                    int z = alongX ? wall : b;
                    set(x, z, K_SOLID, 1, c, st, R_CHANNEL);
                }
                a = wall + 1;
            }
        }

        /** Never finished: raw concrete, rebar out of the water, islands of rubble with plank bridges. */
        void unfinished(int x0, int z0, int x1, int z1) {
            int bot = rng.range(2, 5);
            int c = rng.range(22, 25);
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    set(x, z, K_WATER, bot, c, T_CONCRETE, R_UNFINISHED);
                    if (rng.chance(0.02)) {
                        s.rebar[Site.i(x, z)] = true;
                    }
                }
            }
            List<int[]> isles = new ArrayList<>();
            for (int z = z0 + 2; z <= z1 - 4; z += rng.range(8, 11)) {
                for (int x = x0 + 2; x <= x1 - 4; x += rng.range(8, 11)) {
                    int ix = x + rng.range(0, 2);
                    int iz = z + rng.range(0, 2);
                    for (int dz = 0; dz < 3; dz++) {
                        for (int dx = 0; dx < 3; dx++) {
                            set(ix + dx, iz + dz, K_LEDGE, bot, c, T_CONCRETE, R_UNFINISHED);
                            s.rebar[Site.i(ix + dx, iz + dz)] = false;
                        }
                    }
                    isles.add(new int[]{ix + 1, iz + 1});
                }
            }
            // plank bridges between some neighbouring islands (straight, along one axis)
            for (int k = 0; k + 1 < isles.size(); k++) {
                int[] p = isles.get(k);
                int[] q = isles.get(k + 1);
                if (p[1] != q[1] && p[0] != q[0] && !rng.chance(0.5)) {
                    continue;
                }
                int x = p[0];
                int z = p[1];
                while (x != q[0]) {
                    x += Integer.signum(q[0] - x);
                    plank(x, z);
                }
                while (z != q[1]) {
                    z += Integer.signum(q[1] - z);
                    plank(x, z);
                }
            }
        }

        void plank(int x, int z) {
            int i = Site.i(x, z);
            if (s.kind[i] == K_WATER) {
                s.plank[i] = true;
                s.rebar[i] = false;
            }
        }

        /** Arcades: pillars and arches over shallow water. */
        void arcade(int x0, int z0, int x1, int z1) {
            int st = rng.chance(0.6) ? T_WHITE : T_GRAY;
            int c = rng.range(23, 25);
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    int px = (x - x0) % 6;
                    int pz = (z - z0) % 6;
                    boolean pillar = px >= 4 && pz >= 4 && x < x1 - 1 && z < z1 - 1;
                    boolean lintel = (px >= 4 || pz >= 4) && !pillar;
                    set(x, z, pillar ? K_PILLAR : K_WATER, WL, lintel ? c - 5 : c, st, R_ARCADE);
                }
            }
        }

        /** One opening across every split wall; most are half-submerged tunnels, some full-height arches. */
        void connect() {
            for (int[] wl : walls) {
                int n = rng.chance(0.35) ? 2 : 1;
                for (int k = 0; k < n; k++) {
                    for (int attempt = 0; attempt < 40; attempt++) {
                        int at = rng.range(wl[3] + 2, wl[4] - 4);
                        boolean ok = true;
                        for (int j = 0; j < 2 && ok; j++) {
                            int a = wl[0] == 0 ? wl[1] - 1 : at + j;
                            int b = wl[0] == 0 ? at + j : wl[1] - 1;
                            int c = wl[0] == 0 ? wl[1] + wl[2] : at + j;
                            int d = wl[0] == 0 ? at + j : wl[1] + wl[2];
                            ok = open(a, b) && open(c, d);
                        }
                        if (!ok) {
                            continue;
                        }
                        boolean tunnel = rng.chance(0.7);
                        for (int j = 0; j < 2; j++) {
                            for (int t = 0; t < wl[2]; t++) {
                                int x = wl[0] == 0 ? wl[1] + t : at + j;
                                int z = wl[0] == 0 ? at + j : wl[1] + t;
                                set(x, z, K_WATER, 1, tunnel ? WL + 2 : WL + 5, T_GRAY, R_POOL);
                            }
                            // the rooms on both sides must have water (not a ledge) in front of a tunnel
                            for (int side = 0; side < 2; side++) {
                                int x = wl[0] == 0 ? (side == 0 ? wl[1] - 1 : wl[1] + wl[2]) : at + j;
                                int z = wl[0] == 0 ? at + j : (side == 0 ? wl[1] - 1 : wl[1] + wl[2]);
                                int i = Site.i(x, z);
                                if (tunnel && s.kind[i] == K_LEDGE) {
                                    s.kind[i] = K_WATER;
                                    s.ladder[i] = 0;
                                }
                            }
                        }
                        break;
                    }
                }
            }
        }

        /** Under the Poolrooms well: open deep water, the hole with its tile collar coming down from the ceiling. */
        void landing() {
            s.holeX = pool.wellX + 2;
            s.holeZ = pool.wellZ + 2;
            for (int z = s.holeZ - 4; z <= s.holeZ + 5; z++) {
                for (int x = s.holeX - 4; x <= s.holeX + 5; x++) {
                    int i = Site.i(x, z);
                    int c = Math.max(s.kind[i] == K_WATER ? s.ceil[i] : 0, 22);
                    set(x, z, K_WATER, 1, c, T_BLUE, R_POOL);
                    s.rebar[i] = false;
                    s.plank[i] = false;
                }
            }
            // a way out of the landing pool if it fell inside a wall
            stitch(s.holeX, s.holeZ);
        }

        /** The spiral staircase: a 7 x 7 tile landing around a 3 x 3 shaft that climbs into the Poolrooms. */
        void exit() {
            s.exitX = pool.exitX;
            s.exitZ = pool.exitZ;
            for (int z = s.exitZ - 5; z <= s.exitZ + 5; z++) {
                for (int x = s.exitX - 5; x <= s.exitX + 5; x++) {
                    int i = Site.i(x, z);
                    int c = Math.max(s.kind[i] == K_WATER || s.kind[i] == K_LEDGE ? s.ceil[i] : 0, 23);
                    boolean platform = Math.abs(x - s.exitX) <= 3 && Math.abs(z - s.exitZ) <= 3;
                    set(x, z, platform ? K_LEDGE : K_WATER, 1, c, T_GRAY, R_POOL);
                    s.ladder[i] = 0;
                    s.rebar[i] = false;
                    s.plank[i] = false;
                }
            }
            stitch(s.exitX, s.exitZ);
        }

        /** Make sure a forced area reaches the rest: a tunnel toward the nearest open column of another room. */
        void stitch(int cx, int cz) {
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                int x = cx + d[0] * 6;
                int z = cz + d[1] * 6;
                int run = 0;
                while (run < 20 && x > 5 && z > 5 && x < W - 6 && z < W - 6 && !open(x, z)) {
                    x += d[0];
                    z += d[1];
                    run++;
                }
                if (run == 0 || run >= 20 || !open(x, z)) {
                    continue;
                }
                int bx = cx + d[0] * 6;
                int bz = cz + d[1] * 6;
                for (int t = 0; t <= run; t++) {
                    for (int j = 0; j < 2; j++) {
                        int x2 = bx + d[0] * t + (d[0] == 0 ? j : 0);
                        int z2 = bz + d[1] * t + (d[1] == 0 ? j : 0);
                        if (!open(x2, z2)) {
                            set(x2, z2, K_WATER, 1, WL + 2, T_GRAY, R_POOL);
                        }
                    }
                }
                return;
            }
        }

        /** The filtration room: a concrete box standing in the pool hall farthest from the landing, door on a ledge. */
        void vault() {
            int[] best = null;
            int bestD = -1;
            for (int[] l : leaves) {
                if (l.length < 5 || l[4] != R_POOL || l[2] - l[0] < 17 || l[3] - l[1] < 15) {
                    continue;
                }
                int mx = (l[0] + l[2]) / 2;
                int mz = (l[1] + l[3]) / 2;
                if (Math.abs(mx - s.exitX) < 14 && Math.abs(mz - s.exitZ) < 14 || Math.abs(mx - s.holeX) < 14 && Math.abs(mz - s.holeZ) < 14) {
                    continue;
                }
                int d = Math.abs(mx - s.holeX) + Math.abs(mz - s.holeZ);
                if (d > bestD) {
                    bestD = d;
                    best = l;
                }
            }
            if (best == null) {
                // no pool hall big enough: take the largest leaf and make it one
                for (int[] l : leaves) {
                    int mx = (l[0] + l[2]) / 2;
                    int mz = (l[1] + l[3]) / 2;
                    if (Math.abs(mx - s.exitX) < 14 && Math.abs(mz - s.exitZ) < 14 || Math.abs(mx - s.holeX) < 14 && Math.abs(mz - s.holeZ) < 14) {
                        continue;
                    }
                    if (l[2] - l[0] >= 15 && l[3] - l[1] >= 13 && (best == null || (l[2] - l[0]) * (l[3] - l[1]) > (best[2] - best[0]) * (best[3] - best[1]))) {
                        best = l;
                    }
                }
                if (best == null) {
                    return;
                }
                pool(best[0], best[1], best[2] - 1, best[3] - 1);
            }
            int cx = (best[0] + best[2]) / 2;
            int cz = (best[1] + best[3]) / 2;
            int x0 = cx - 4, x1 = cx + 4, z0 = cz - 3, z1 = cz + 3;
            int c = Math.max(s.ceil[Site.i(cx, cz)], WL + 8);
            for (int z = z0 - 2; z <= z1 + 2; z++) {
                for (int x = x0 - 2; x <= x1 + 2; x++) {
                    int i = Site.i(x, z);
                    boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
                    boolean in = x > x0 && x < x1 && z > z0 && z < z1;
                    byte k = wall ? K_VWALL : in ? K_VAULT : K_WATER;
                    set(x, z, k, s.bottom[i] == 0 ? 2 : s.bottom[i], c, T_GRAY, R_POOL);
                    s.ladder[i] = 0;
                }
            }
            s.vault = new int[]{x0, z0, x1, z1};
            // the door in the middle of the south wall, a ledge in front of it
            s.doorX = cx;
            s.doorZ = z1;
            s.doorFacing = 1;
            for (int z = z1 + 1; z <= z1 + 2; z++) {
                for (int x = cx - 1; x <= cx + 1; x++) {
                    set(x, z, K_LEDGE, 2, c, T_GRAY, R_POOL);
                }
            }
            s.ladder[Site.i(cx, z1 + 2)] = 2;                                  // ladder facing south, into the water
        }

        /** Sparse openings in the walls that glow (cold, pale): one every 7-12 blocks of wall next to a room. */
        void lamps() {
            for (int lz = 5; lz < W - 5; lz++) {
                for (int lx = 5; lx < W - 5; lx++) {
                    int i = Site.i(lx, lz);
                    if (s.kind[i] != K_SOLID) {
                        continue;
                    }
                    int ceil = 0;
                    boolean next = false;
                    int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] e : d) {
                        int j = Site.i(lx + e[0], lz + e[1]);
                        if (s.kind[j] == K_WATER || s.kind[j] == K_LEDGE) {
                            next = true;
                            ceil = Math.max(ceil, s.ceil[j]);
                        }
                    }
                    if (!next || ceil < WL + 5) {
                        continue;
                    }
                    if (Hashing.unit(Hashing.hash(s.yBase, lx, lz, 0x372)) < 0.11) {
                        boolean near = false;
                        for (int dz = -4; dz <= 4 && !near; dz++) {
                            for (int dx = -4; dx <= 4 && !near; dx++) {
                                if ((dx != 0 || dz != 0) && lx + dx > 0 && lz + dz > 0 && lx + dx < W && lz + dz < W && s.lamp[Site.i(lx + dx, lz + dz)]) {
                                    near = true;
                                }
                            }
                        }
                        s.lamp[i] = !near;
                    }
                }
            }
        }

        /** Lecterns with notes (against walls, on ledges) and crates with rare loot. */
        void spots() {
            List<int[]> wallLedges = new ArrayList<>();
            List<int[]> ledges = new ArrayList<>();
            for (int lz = 6; lz < W - 6; lz++) {
                for (int lx = 6; lx < W - 6; lx++) {
                    int i = Site.i(lx, lz);
                    if (s.kind[i] != K_LEDGE || s.ladder[i] != 0 || s.shaft(lx, lz) >= 0 || near(lx, lz, s.exitX, s.exitZ, 1)) {
                        continue;
                    }
                    if (s.vault != null && near(lx, lz, s.doorX, s.doorZ, 3)) {
                        continue;
                    }
                    ledges.add(new int[]{lx, lz});
                    int[][] d = {{1, 0, 2}, {-1, 0, 0}, {0, 1, 3}, {0, -1, 1}};    // facing away from the wall
                    for (int[] e : d) {
                        if (s.kind[Site.i(lx + e[0], lz + e[1])] == K_SOLID) {
                            wallLedges.add(new int[]{lx, lz, e[2]});
                            break;
                        }
                    }
                }
            }
            for (int n = 0; n < 3 && !wallLedges.isEmpty(); n++) {
                int[] c = wallLedges.remove(rng.nextInt(wallLedges.size()));
                s.notes.add(new Spot(c[0], c[1], c[2], n));
            }
            for (int n = 0; n < 6 && !wallLedges.isEmpty(); n++) {
                int[] c = wallLedges.remove(rng.nextInt(wallLedges.size()));
                s.crates.add(new Spot(c[0], c[1], c[2], n));
            }
            for (int n = 0; n < 3 && !ledges.isEmpty(); n++) {
                int[] c = ledges.remove(rng.nextInt(ledges.size()));
                if (s.kind[Site.i(c[0], c[1])] == K_LEDGE && s.room[Site.i(c[0], c[1])] == R_UNFINISHED) {
                    s.crates.add(new Spot(c[0], c[1], 1, 10 + n));
                }
            }
        }

        static boolean near(int x, int z, int cx, int cz, int r) {
            return Math.abs(x - cx) <= r && Math.abs(z - cz) <= r;
        }
    }
}
