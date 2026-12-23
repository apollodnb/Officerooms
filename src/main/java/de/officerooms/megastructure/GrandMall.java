package de.officerooms.megastructure;

import de.officerooms.core.Hashing;
import java.util.ArrayList;
import java.util.List;

/**
 * 0.56.0: the Dead Mall, rebuilt (worlds from content version 14 on). The plan stays: two concourses that cross at the
 * fountain, three floors of shops with stockrooms, service corridors behind them and four closed department stores in the
 * corners. New: bridges and staircases that belong to the building, a carousel, storefronts, a guard room with working
 * cameras, and department stores that reach through all floors around a light well of their own. Pure Java;
 * {@link GalleriaBlocks} turns the voxels into blocks. The shops themselves are furnished by {@link MallDecorator}.
 */
public final class GrandMall {

    public static final int W = 160;
    public static final int H = Mall.H;
    static final int FH = Mall.FH;
    public static final int[] DX = {1, 0, -1, 0};
    public static final int[] DZ = {0, 1, 0, -1};
    static final int E = 0, S = 1, WE = 2, N = 3;

    public enum P {
        // as in Mall.Part
        AIR, OFFICE, RING, WALL, TILE, TILE_B, TILE_C, SHOP_FLOOR, SHOP_CARPET, SVC_FLOOR, SVC_WALL, CEILING, SVC_CEILING, LIGHT, LIGHT_OFF,
        SVC_LIGHT, SVC_LIGHT_OFF, SKYLIGHT, ROOF_BEAM, FRAME, FACADE, GLASS, LEASE_GLASS, SHUTTER, NIGHT_GLASS, ESC_N, ESC_S, ESC_SIDE, RAIL_OLD,
        PLANTER, PLANT, FOUNTAIN_RIM, FOUNTAIN_BASIN, FOUNTAIN_SPOUT, DEPT_FLOOR, DEPT_WALL, PILLAR,
        // new
        GLOW, THING, FL_CREAM, FL_TERRA, FL_TEAL, FL_CRACK, EDGE, PLASTER, PILASTER, CORNICE, FASCIA_0, FASCIA_1, FASCIA_2, FASCIA_3,
        AWNING_0, AWNING_1, NEON_TEAL, NEON_PINK, NEON_OFF, RAIL, COLUMN, COLUMN_BASE, COLUMN_CAP, ESCALATOR, PANEL, STEP, STEP_BODY,
        ADVERT, VAULT, STORE_0, STORE_1, STORE_2, STORE_3, PARQUET, ROSE, NAVY, WHITE, TURF, SNOW, SHOW_0, SHOW_1, SHOW_2, SHOW_3,
        STAINED, PODIUM, VITRINE, BOARDS, CORE, CANOPY_RED, CANOPY_CREAM, BULBS, ROD, GLOBE
    }

    static final P[] ALL = P.values();
    private static final P[] OLD = new P[Mall.Part.values().length];

    static {
        for (Mall.Part q : Mall.Part.values()) {
            OLD[q.ordinal()] = q == Mall.Part.RAIL ? P.RAIL_OLD : P.valueOf(q.name());
        }
    }

    public static P part(int code) {
        return ALL[code >> 2];
    }

    /** A block by name: props like "part=1", rf = what Refurbished Furniture has for it (or null); "loot:..." for boxes. */
    public record Extra(int x, int y, int z, int dir, String id, String props, String rf) {
    }

    /** What the guard sees. Positions of the cameras in the mall: x, y, z, yaw, pitch. */
    public static final int[][] CAMERAS = {
{70, 10, 60, -160, 20}, {71, 10, 84, -90, 30}, {58, 10, 69, 70, 16}, {102, 10, 91, -110, 16}, {90, 10, 131, 50, 22}, {70, 10, 147, -40, 16},
            {80, 22, 41, 0, 26}, {121, 10, 121, -45, 20}, {99, 4, 116, -90, 8}};
    public static final String[] CAMERA_NAMES = {"FOOD COURT", "FOUNTAIN", "WEST BRIDGE", "EAST BRIDGE", "CAROUSEL", "MAIN ENTRANCE", "UPPER LEVEL", "DEPARTMENT STORE", "SERVICE CORRIDOR"};
    /** The console in the guard room (floor 0, south-east). */
    public static final int[] CONSOLE = {107, 1, 124};
    public static final int[] CAROUSEL = {80, 2, 140};

    static final String[] STORES = {"BELLWORTH", "KESTREL", "LUMENS", "VANTERS"};

    private final short[] v = new short[W * W * H];
    private final Hashing.Rng r;
    private final Mall.Site s;
    final List<Extra> extras = new ArrayList<>();
    /** Shop window dummies: x, y, z of their feet. */
    public final List<int[]> mannequins = new ArrayList<>();
    /** Those that stand in the shops (added while the shops are furnished, read by the server thread). */
    public final java.util.Queue<int[]> shopDummies = new java.util.concurrent.ConcurrentLinkedQueue<>();
    /** Store in quadrant q. */
    final int[] store = new int[4];

    public GrandMall(Mall.Site s) {
        this.s = s;
        r = new Hashing.Rng(Hashing.hash(s.seed, s.rx, s.rz, 0xA1F0, 0));
        int shift = r.nextInt(4);
        for (int q = 0; q < 4; q++) {
            store[q] = (q + shift) & 3;
        }
        base();
        concourse();
        fronts();
        bridges(false);
        bridges(true);
        southStairs();
        foodBridges();
        crossing();
        carousel();
        ends();
        for (int q = 0; q < 4; q++) {
            department(q);
        }
        cameras();
        daylight();
    }

    // --- voxels ---------------------------------------------------------------------------------------------------------

    public int at(int x, int y, int z) {
        return v[(y * W + z) * W + x];
    }

    P get(int x, int y, int z) {
        return x < 1 || z < 1 || y < 0 || x >= W || z >= W || y >= H ? P.WALL : ALL[v[(y * W + z) * W + x] >> 2];
    }

    private void set(int x, int y, int z, P p, int d) {
        if (x >= 1 && z >= 1 && x < W && z < W && y >= 0 && y < H) {
            v[(y * W + z) * W + x] = (short) (p.ordinal() * 4 + (d & 3));
        }
    }

    private void set(int x, int y, int z, P p) {
        set(x, y, z, p, 0);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, P p) {
        for (int y = y0; y <= y1; y++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
                    set(x, y, z, p);
                }
            }
        }
    }

    private static P plus(P base, int k) {
        return ALL[base.ordinal() + k];
    }

    /** A piece of furniture that blocks the way. */
    private void thing(int x, int y, int z, int d, String id, String props, String rf) {
        if (get(x, y, z) == P.AIR) {
            set(x, y, z, P.THING);
            extras.add(new Extra(x, y, z, d & 3, id, props, rf));
        }
    }

    /** Something flat or on a wall. */
    private void deco(int x, int y, int z, int d, String id, String props) {
        if (get(x, y, z) == P.AIR) {
            extras.add(new Extra(x, y, z, d & 3, id, props, null));
        }
    }

    private void tall(int x, int y, int z, int d, String id, String lo, String hi) {
        if (get(x, y, z) == P.AIR && get(x, y + 1, z) == P.AIR) {
            thing(x, y, z, d, id, lo, null);
            thing(x, y + 1, z, d, id, hi, null);
        }
    }

    private void mannequin(int x, int y, int z, int d, int outfit) {
        if (get(x, y, z) == P.AIR && get(x, y + 1, z) == P.AIR) {
            tall(x, y, z, d, "galleria_mannequin", "outfit=" + outfit + ",upper=false", "outfit=" + outfit + ",upper=true");
            mannequins.add(new int[]{x, y, z});
        }
    }

    private void text(String t, int x, int y, int z, int dir) {
        int step = dir == S || dir == WE ? 1 : -1;
        boolean ax = dir == S || dir == N;
        int h = (t.length() - 1) / 2;
        for (int k = 0; k < t.length(); k++) {
            char c = t.charAt(k);
            if (c != ' ') {
                int o = (k - h) * step;
                extras.add(new Extra(x + (ax ? o : 0), y, z + (ax ? 0 : o), dir, "cinema_letter", "glyph=" + (c >= '0' && c <= '9' ? 26 + c - '0' : c - 'A'), null));
            }
        }
    }

    private static int mx(boolean east, int x) {
        return east ? 160 - x : x;
    }

    private static int md(boolean east, int d) {
        return east && d % 2 == 0 ? 2 - d : d;
    }

    // --- what stays ---------------------------------------------------------------------------------------------------------

    private void base() {
        for (int y = 0; y < H; y++) {
            for (int z = 1; z < W; z++) {
                for (int x = 1; x < W; x++) {
                    if (!Mall.concourse(x, z) || s.ringSide(x, z) >= 0) {
                        set(x, y, z, OLD[s.part(x, y, z, false).ordinal()]);
                    }
                }
            }
        }
    }

    // --- concourses -----------------------------------------------------------------------------------------------------------

    /** Bridges over the atriums. */
    static boolean bridge(int f, int x, int z) {
        int m = Mall.mirror(x);
        if (z >= 72 && z <= 88 && (f == 1 && m >= 36 && m <= 41 || f == 2 && m >= 18 && m <= 23)) {
            return true;
        }
        return x >= 72 && x <= 88 && (z >= 36 && z <= 41 || f == 1 && z >= 124 && z <= 129);
    }

    /** Floor of a gallery or bridge. */
    static boolean slab(int f, int x, int z) {
        return x >= 3 && z >= 3 && x <= 157 && z <= 157 && Mall.concourse(x, z) && (!Mall.isVoid(x, z) || bridge(f, x, z));
    }

    private P tile(int x, int z) {
        int dx = Math.min(Math.abs(x - 64), Math.abs(x - 96)), dz = Math.min(Math.abs(z - 64), Math.abs(z - 96));
        boolean ew = z >= 64 && z <= 96, ns = x >= 64 && x <= 96;
        if (ew && !ns && dz <= 1 || ns && !ew && dx <= 1) {
            return P.FL_TERRA;
        }
        int a = Math.floorMod(x + z, 16), b = Math.floorMod(x - z, 16);
        if (a == 0 || b == 0) {
            return P.FL_TEAL;
        }
        int c = Math.min(a, 16 - a) + Math.min(b, 16 - b);
        if (c <= 4 || Math.abs(a - 8) + Math.abs(b - 8) <= 3) {
            return P.FL_TERRA;
        }
        return r.chance(0.02) ? P.FL_CRACK : P.FL_CREAM;
    }

    private void concourse() {
        for (int z = 3; z <= 157; z++) {
            for (int x = 3; x <= 157; x++) {
                if (!Mall.concourse(x, z)) {
                    continue;
                }
                boolean vd = Mall.isVoid(x, z);
                for (int y = 0; y < H; y++) {
                    int f = y / FH;
                    int o = y % FH;
                    P p = P.AIR;
                    int d = 0;
                    if (y == 0) {
                        p = tile(x, z);
                    } else if (o == 0 && slab(f, x, z)) {
                        p = tile(x, z);
                        if (p == P.FL_CRACK) {
                            p = P.FL_CREAM;
                        }
                    } else if (o == FH - 1 && y != H - 1 && slab(f + 1, x, z)) {
                        p = x % 6 == 3 && z % 6 == 3 ? r.chance(0.7) ? P.LIGHT : P.LIGHT_OFF : P.CEILING;
                    } else if (y == H - 1) {
                        p = vd ? P.SKYLIGHT : x % 6 == 3 && z % 6 == 3 ? r.chance(0.7) ? P.LIGHT : P.LIGHT_OFF : P.CEILING;
                    }
                    set(x, y, z, p, d);
                }
                if (vd) {                                                      // a glazed vault: the panes step down to the galleries
                    int e = 9;
                    for (int d = 0; d < 4; d++) {
                        for (int k = 1; k <= 5; k++) {
                            int nx = x + DX[d] * k, nz = z + DZ[d] * k;
                            if (Mall.concourse(nx, nz) && !Mall.isVoid(nx, nz) || nx < 12 || nx > 148 || nz < 12 || nz > 148) {
                                e = Math.min(e, k);
                                break;
                            }
                        }
                    }
                    boolean cross = x >= 72 && x <= 88 && z >= 72 && z <= 88;
                    boolean rib = !cross && (x >= 72 && x <= 88 ? z % 6 == 0 : x % 6 == 0);
                    int top = e == 1 ? 33 : e <= 3 ? 34 : 35;
                    for (int y = top; y <= 35; y++) {
                        set(x, y, z, y == top ? rib ? P.VAULT : P.SKYLIGHT : P.ROOF_BEAM);
                    }
                    if (rib && e > 1) {
                        set(x, top - 1, z, P.VAULT);
                    }
                }
            }
        }
        // edges: a chrome lip, neon under it, a glass rail on top
        for (int f = 1; f <= 2; f++) {
            for (int z = 3; z <= 157; z++) {
                for (int x = 3; x <= 157; x++) {
                    if (!slab(f, x, z)) {
                        continue;
                    }
                    for (int d = 0; d < 4; d++) {
                        int nx = x + DX[d], nz = z + DZ[d];
                        if (Mall.concourse(nx, nz) && nx >= 3 && nz >= 3 && nx <= 157 && nz <= 157 && !slab(f, nx, nz)) {
                            int run = (x + z) / 14;
                            set(x, f * FH, z, P.EDGE);
                            set(x, f * FH - 1, z, s.h(0xA1F1, run, f) < 0.72 ? f == 1 ? P.NEON_TEAL : P.NEON_PINK : P.NEON_OFF, d);
                            set(x, f * FH + 1, z, P.RAIL, d);
                        }
                    }
                }
            }
        }
        for (int z = 3; z <= 157; z++) {
            for (int x = 3; x <= 157; x++) {
                if (Mall.pillar(x, z)) {
                    column(x, z, 0, 2);
                }
            }
        }
    }

    private void column(int x, int z, int f0, int f1) {
        for (int f = f0; f <= f1; f++) {
            int y = f * FH;
            set(x, y + 1, z, P.COLUMN_BASE);
            fill(x, y + 2, z, x, y + 9, z, P.COLUMN);
            set(x, y + 10, z, P.COLUMN_CAP);
            if (f == 2) {
                fill(x, 34, z, x, 34, z, P.COLUMN_CAP);
            }
        }
    }

    /** Shop fronts: every unit has a coloured sign band between pilasters, a cornice, plaster above; some have an awning. */
    private void fronts() {
        for (int f = 0; f < 3; f++) {
            for (int q = 0; q < 4; q++) {
                for (int strip = 0; strip < 2; strip++) {
                    int units = strip == Mall.EW ? 5 : 3, width = strip == Mall.EW ? 11 : 12;
                    for (int idx = 0; idx < units; idx++) {
                        int kind = s.unitKind(f, q, strip, idx);
                        int uid = Mall.Site.uid(f, q, strip, idx);
                        int col = (int) (s.h(0xA1F2, uid, 0) * 4);
                        boolean awning = kind != Mall.SECURITY && kind != Mall.MANAGEMENT && s.h(0xA1F3, uid, 0) < 0.45;
                        int fr = strip == Mall.EW ? (q & 2) == 0 ? S : N : (q & 1) == 0 ? E : WE;
                        for (int w = 0; w <= width; w++) {
                            int along = strip == Mall.EW ? idx * 12 + w : 21 + idx * 13 + w;
                            if (along >= 61) {
                                continue;
                            }
                            int x = strip == Mall.EW ? MallPlan.ux(q, along) : MallPlan.ux(q, 0);
                            int z = strip == Mall.EW ? MallPlan.uz(q, 0) : MallPlan.uz(q, along);
                            int y = f * FH;
                            boolean pil = w == 0 || along == 60;
                            for (int o = pil ? 1 : 5; o <= 10; o++) {
                                set(x, y + o, z, pil ? P.PILASTER : o == 5 ? P.FRAME : o <= 7 ? plus(P.FASCIA_0, col) : o == 8 ? P.CORNICE : P.PLASTER);
                            }
                            if (awning && !pil) {
                                int ax = x + DX[fr], az = z + DZ[fr];
                                if (get(ax, y + 4, az) == P.AIR) {
                                    set(ax, y + 4, az, plus(P.AWNING_0, col & 1), fr);
                                }
                            }
                        }
                    }
                }
                for (int b = 18; b <= 20; b++) {                               // over the staff passage
                    int x = MallPlan.ux(q, 0), z = MallPlan.uz(q, b);
                    fill(x, f * FH + 5, z, x, f * FH + 10, z, P.PLASTER);
                }
            }
        }
    }

    /**
     * One side of the long atrium. A bridge on the first floor and one on the second, and between them a pair of escalators
     * in a panelled block: up to the first bridge on the north side, on to the second on the south side. The block stands on
     * the ground; an arcade with shops for small things runs underneath.
     */
    private void bridges(boolean e) {
        int up = md(e, E), back = md(e, WE);
        for (int k = 0; k < 12; k++) {
            int x = mx(e, 24 + k);
            // ground to first floor
            for (int z = 77; z <= 80; z++) {
                boolean lane = z == 78 || z == 79;
                int y = 1 + k;
                fill(x, 1, z, x, y - 1, z, P.PANEL);
                set(x, y, z, lane ? P.ESCALATOR : P.PANEL, up);
                if (z == 77) {
                    set(x, y + 1, z, P.RAIL, S);
                }
            }
            // first to second floor: the steps climb the other way
            int y = FH + 12 - k;
            for (int z = 80; z <= 83; z++) {
                boolean lane = z == 81 || z == 82;
                fill(x, 11, z, x, y - 1, z, P.PANEL);
                set(x, y, z, lane ? P.ESCALATOR : P.PANEL, back);
                if (z == 80) {
                    set(x, y + 1, z, P.RAIL, S);
                } else if (z == 83) {
                    set(x, y + 1, z, P.RAIL, N);
                }
            }
            for (int z = 81; z <= 83; z++) {                                   // arcade under the upper flight
                fill(x, 1, z, x, 10, z, k == 0 || k == 11 ? P.PANEL : z == 83 && (k == 4 || k == 7) ? P.PANEL : P.AIR);
                if (k > 0 && k < 11 && z == 83) {
                    fill(x, 6, z, x, 10, z, P.PANEL);
                    if (k % 4 != 0) {
                        set(x, 7, 84, P.AIR);
                    }
                }
            }
            if (k > 0 && k < 11) {
                fill(x, 6, 81, x, 6, 82, k == 2 || k == 5 || k == 9 ? P.LIGHT : P.CEILING);
                fill(x, 7, 81, x, 10, 82, P.PANEL);
                fill(x, 1, 80, x, 5, 80, P.PLASTER);
            }
        }
        // where the escalators meet the bridges
        for (int z = 78; z <= 79; z++) {
            set(mx(e, 36), FH + 1, z, P.AIR);
        }
        for (int z = 81; z <= 82; z++) {
            set(mx(e, 36), FH + 1, z, P.AIR);
            set(mx(e, 23), 2 * FH + 1, z, P.AIR);
        }
        // columns under the bridges
        for (int z : new int[]{74, 86}) {
            column(mx(e, 41), z, 0, 0);
            column(mx(e, 36), z, 0, 0);
            column(mx(e, 18), z, 0, 1);
            column(mx(e, 23), z, 0, 1);
            restore(mx(e, 18), z, 2);
            restore(mx(e, 23), z, 2);
            restore(mx(e, 41), z, 1);
            restore(mx(e, 36), z, 1);
        }
        column(mx(e, 18), 80, 0, 1);
        restore(mx(e, 18), 80, 2);
        // things in the arcade
        tall(mx(e, 26), 1, 82, S, "galleria_photo_booth", "upper=false", "upper=true");
        for (int k = 0; k < 2; k++) {
            thing(mx(e, 29 + k), 1, 81, S, "galleria_payphone", "", null);
        }
        thing(mx(e, 32), 1, 81, S, "galleria_gumball_machine", "", null);
        thing(mx(e, 33), 1, 81, S, "galleria_gumball_machine", "", null);
        tall(mx(e, 30), 1, 81, S, "vending_machine", "", "");
        for (int k = 0; k < 3; k++) {                                          // big light boxes on the block
            int x = mx(e, 27 + k * 3);
            extras.add(new Extra(x, 8, 84, S, "galleria_advert", "motif=" + r.nextInt(6), null));
        }
        thing(mx(e, 23), 1, 77, up, "mall_out_of_order", "", null);
    }

    /** The slab of a bridge keeps its lip where a column below ends. */
    private void restore(int x, int z, int f) {
        if (get(x, f * FH, z) == P.AIR) {
            set(x, f * FH, z, P.EDGE);
        }
    }

    /** Wide steps from the crossing up to the bridge over the carousel court. */
    private void southStairs() {
        for (int k = 0; k < 12; k++) {
            int z = 112 + k;
            for (int x = 74; x <= 86; x++) {
                boolean cheek = x == 74 || x == 86;
                fill(x, 1, z, x, k, z, P.STEP_BODY);
                set(x, 1 + k, z, cheek ? P.STEP_BODY : P.STEP, S);
                if (cheek) {
                    set(x, 2 + k, z, k % 4 == 1 ? P.PLANTER : P.STEP_BODY);
                    if (k % 4 == 1) {
                        set(x, 3 + k, z, P.PLANT);
                    }
                }
            }
        }
        fill(75, FH + 1, 124, 85, FH + 1, 124, P.AIR);
        // a passage through the base, and columns under the bridge
        fill(74, 1, 119, 86, 5, 121, P.AIR);
        fill(77, 6, 120, 83, 6, 120, P.LIGHT);
        for (int x : new int[]{73, 87}) {
            column(x, 128, 0, 0);
            set(x, FH, 128, tile(x, 128) == P.FL_CRACK ? P.FL_CREAM : P.FL_CREAM);
        }
        text("CAROUSEL", 80, 9, 130, S);
        for (int side = 0; side < 2; side++) {                                 // planters with palms at the foot
            int x = side == 0 ? 72 : 88;
            planter(x == 72 ? 71 : 87, 105, true);
        }
    }

    private void planter(int x0, int z0, boolean palm) {
        for (int a = 0; a < 3; a++) {
            for (int b = 0; b < 3; b++) {
                boolean mid = a == 1 && b == 1;
                set(x0 + a, 1, z0 + b, P.PLANTER);
                if (!mid) {
                    set(x0 + a, 2, z0 + b, (a + b) % 2 == 1 ? P.PLANT : P.AIR);
                }
            }
        }
        if (palm) {
            for (int y = 2; y <= 6; y++) {
                thing(x0 + 1, y, z0 + 1, N, y < 6 ? "galleria_palm_trunk" : "galleria_palm_crown", "", null);
            }
        } else {
            set(x0 + 1, 2, z0 + 1, P.PLANT);
        }
    }

    /** Two bridges over the food court, one above the other. */
    private void foodBridges() {
        for (int x : new int[]{75, 85}) {
            for (int z : new int[]{37, 40}) {
                column(x, z, 0, 1);
                set(x, FH, z, P.FL_CREAM);
                set(x, 2 * FH, z, P.FL_CREAM);
            }
        }
        text("FOOD COURT", 80, 21, 42, S);
        for (int k : new int[]{20, 50}) {
            for (int side = 0; side < 2; side++) {
                planter(side == 0 ? k - 1 : 160 - k - 1, 79, k == 50);
            }
        }
    }

    /** The fountain, and a clock that stopped hanging over it. */
    private void crossing() {
        for (int z = 72; z <= 88; z++) {
            for (int x = 72; x <= 88; x++) {
                int q = (x - 80) * (x - 80) + (z - 80) * (z - 80);
                if (q <= 49) {
                    set(x, 0, z, P.FOUNTAIN_BASIN);
                    if (q > 33) {
                        set(x, 1, z, P.FOUNTAIN_RIM);
                    } else if (q <= 5) {
                        set(x, 1, z, P.FOUNTAIN_RIM);
                        set(x, 2, z, q <= 1 ? P.FOUNTAIN_SPOUT : P.AIR);
                    }
                } else if (q <= 64) {
                    set(x, 0, z, P.FL_TERRA);
                }
            }
        }
        set(80, 3, 80, P.FOUNTAIN_SPOUT);
        for (int y = 34; y > 19; y--) {
            set(80, y, 80, P.ROD);
        }
        thing(80, 18, 80, S, "galleria_clock", "", null);
        for (int[] c : new int[][]{{74, 74}, {86, 74}, {74, 86}, {86, 86}}) {
            for (int y = 34; y > 29; y--) {
                set(c[0], y, c[1], P.ROD);
            }
            set(c[0], 29, c[1], P.GLOBE);
        }
        deco(84, 1, 81, WE, "mall_cart", "");
    }

    /** The carousel: boards, a mirrored core, a striped roof. The horses are drawn by the block entity in the core. */
    private void carousel() {
        int cx = CAROUSEL[0], cz = CAROUSEL[2];
        for (int a = -8; a <= 8; a++) {
            for (int b = -8; b <= 8; b++) {
                double q = Math.hypot(a, b);
                int x = cx + a, z = cz + b;
                int wedge = (int) Math.floor((Math.atan2(b, a) / Math.PI + 1) * 8) & 1;
                P stripe = wedge == 0 ? P.CANOPY_RED : P.CANOPY_CREAM;
                if (q < 6.6) {
                    set(x, 1, z, P.BOARDS);
                }
                if (q < 1.5) {
                    fill(x, 1, z, x, 9, z, P.CORE);
                }
                if (q >= 6.4 && q < 7.5) {
                    set(x, 8, z, P.BULBS);
                    set(x, 9, z, stripe);
                } else if (q < 6.4 && q >= 4.4) {
                    set(x, 9, z, stripe);
                    set(x, 10, z, stripe);
                } else if (q < 4.4 && q >= 2.4) {
                    set(x, 10, z, stripe);
                    set(x, 11, z, stripe);
                } else if (q < 2.4) {
                    set(x, 11, z, stripe);
                }
            }
        }
        set(cx, 12, cz, P.CORE);
        set(cx, 13, cz, P.GLOBE);
        set(cx, CAROUSEL[1], cz, P.THING);
        extras.add(new Extra(cx, CAROUSEL[1], cz, S, "galleria_carousel", "", null));
        for (int[] c : new int[][]{{3, 3}, {-3, 3}, {3, -3}, {-3, -3}}) {
            set(cx + c[0], 8, cz + c[1], P.GLOW);
        }
        thing(cx - 9, 1, cz + 4, WE, "cinema_ticket_window", "", null);
        thing(cx - 9, 1, cz - 5, E, "galleria_gumball_machine", "", null);
        thing(cx + 9, 1, cz + 4, WE, "mall_wet_floor_sign", "", null);
    }

    /** The far ends of the concourses and the entrance doors with the night behind them. */
    private void ends() {
        for (int k = 64; k <= 96; k++) {
            for (int y = 1; y < H - 1; y++) {
                boolean pil = (k - 80) % 8 == 0;
                P p = y % FH == 0 || y % FH == 11 ? P.CORNICE : pil ? P.PILASTER : y % FH == 6 ? P.NEON_TEAL : P.PLASTER;
                for (int x : new int[]{1, 2, 158, 159}) {
                    set(x, y, k, p, x < 80 ? E : WE);
                }
                for (int z : new int[]{1, 2, 158, 159}) {
                    set(k, y, z, p, z < 80 ? S : N);
                }
            }
        }
        for (int x = 64; x <= 96; x++) {
            for (int o = 1; o <= 10; o++) {
                P p = x >= 70 && x <= 90 ? o <= 5 ? (x - 80) % 5 == 0 ? P.FRAME : P.NIGHT_GLASS : o == 6 ? P.FRAME : o == 10 ? P.CORNICE : P.FASCIA_1 : x % 6 == 4 ? P.PILASTER : P.PLASTER;
                set(x, o, 157, p);
            }
            for (int y = 12; y <= 34; y++) {                                   // a tall window over them, just as black
                boolean win = x >= 72 && x <= 88 && y >= 14 && y <= 32;
                if (win) {
                    set(x, y, 158, (x - 80) % 4 == 0 || y % 6 == 2 ? P.FRAME : P.NIGHT_GLASS);
                }
            }
        }
        text("MERIDIAN GALLERIA", 80, 8, 156, N);
        mannequin(78, 1, 154, S, 3);                                           // looking out into the night
    }

    // --- department stores ----------------------------------------------------------------------------------------------------

    private int q;

    private int sx(int u) {
        return MallPlan.ux(q, 22 + u);
    }

    private int sz(int w) {
        return MallPlan.uz(q, 22 + w);
    }

    /** Local direction (0 +u, 1 +w, 2 -u, 3 -w) in the world. */
    private int sd(int d) {
        boolean west = (q & 1) == 0, north = (q & 2) == 0;
        return switch (d & 3) {
            case 0 -> west ? WE : E;
            case 1 -> north ? N : S;
            case 2 -> west ? E : WE;
            default -> north ? S : N;
        };
    }

    private void st(int u, int y, int w, P p, int d) {
        set(sx(u), y, sz(w), p, sd(d));
    }

    private void st(int u, int y, int w, P p) {
        set(sx(u), y, sz(w), p, 0);
    }

    private P sg(int u, int y, int w) {
        return get(sx(u), y, sz(w));
    }

    private void sthing(int u, int y, int w, int d, String id, String props, String rf) {
        thing(sx(u), y, sz(w), sd(d), id, props, rf);
    }

    private void sdeco(int u, int y, int w, int d, String id, String props) {
        deco(sx(u), y, sz(w), sd(d), id, props);
    }

    private void stall(int u, int y, int w, int d, String id, String lo, String hi) {
        tall(sx(u), y, sz(w), sd(d), id, lo, hi);
    }

    private void sman(int u, int y, int w, int d, int outfit) {
        mannequin(sx(u), y, sz(w), sd(d), outfit);
    }

    /** Light well of a store: floors 1 and 2 are open here (the flight that arrives needs its own opening). */
    static boolean well(int f, int u, int w) {
        return w >= 13 && w <= 24 && (u >= 13 && u <= 24 || f == 1 && u >= 9 && u <= 12 || f == 2 && u >= 25 && u <= 28);
    }

    private static final int PERFUME = 0, WOMEN = 1, MEN = 2, LIVING = 3, BEDROOMS = 4, KITCHENS = 5, LAMPS = 6, TVS = 7, CHRISTMAS = 8, GARDEN = 9, TOYS = 10, DUMMIES = 11;
    private static final int[][] THEMES = {{PERFUME, WOMEN, MEN}, {LIVING, BEDROOMS, KITCHENS}, {LAMPS, TVS, CHRISTMAS}, {GARDEN, TOYS, DUMMIES}};

    private void department(int q) {
        this.q = q;
        int brand = store[q];
        P wall = plus(P.STORE_0, brand);
        for (int u = -1; u <= 38; u++) {
            for (int w = -1; w <= 38; w++) {
                boolean shell = u < 0 || w < 0 || u > 37 || w > 37;
                for (int y = 0; y < H; y++) {
                    int f = y / FH, o = y % FH;
                    int theme = THEMES[brand][f];
                    if (shell) {
                        if (get(sx(u), y, sz(w)) != P.AIR) {
                            boolean pil = Math.floorMod(u, 6) == 3 && (w < 0 || w > 37) || Math.floorMod(w, 6) == 3 && (u < 0 || u > 37);
                            st(u, y, w, o == 0 ? P.EDGE : o >= 10 ? P.CORNICE : pil ? P.PILASTER : wall);
                        }
                        continue;
                    }
                    P p = P.AIR;
                    if (o == 0 && (f == 0 || !well(f, u, w))) {
                        p = floor(theme, u, w);
                    } else if (o == FH - 1 && y != H - 1 && !well(f + 1, u, w)) {
                        boolean lamp = u % 6 == 3 && w % 6 == 3;
                        p = lamp ? r.chance(theme == LAMPS ? 0.2 : theme == DUMMIES ? 0.15 : 0.72) ? P.LIGHT : P.LIGHT_OFF : P.CEILING;
                    } else if (y == H - 1) {
                        boolean open = u >= 13 && u <= 24 && w >= 13 && w <= 24;
                        boolean lamp = u % 6 == 3 && w % 6 == 3;
                        p = open ? P.STAINED : lamp ? r.chance(theme == DUMMIES ? 0.15 : 0.72) ? P.LIGHT : P.LIGHT_OFF : P.CEILING;
                    }
                    st(u, y, w, p);
                }
            }
        }
        // edges of the well
        for (int f = 1; f <= 2; f++) {
            for (int u = 0; u <= 37; u++) {
                for (int w = 0; w <= 37; w++) {
                    if (well(f, u, w)) {
                        continue;
                    }
                    for (int d = 0; d < 4; d++) {
                        int nu = u + (d == 0 ? 1 : d == 2 ? -1 : 0), nw = w + (d == 1 ? 1 : d == 3 ? -1 : 0);
                        if (well(f, nu, nw)) {
                            st(u, f * FH, w, P.EDGE);
                            st(u, f * FH - 1, w, s.h(0xA1F4, q, f) < 0.7 ? brand % 2 == 0 ? P.NEON_PINK : P.NEON_TEAL : P.NEON_OFF, d);
                            st(u, f * FH + 1, w, P.RAIL, d);
                        }
                    }
                }
            }
        }
        // the escalators along the well, each in its own block
        for (int k = 0; k < 12; k++) {
            for (int a = 0; a < 4; a++) {
                boolean lane = a == 1 || a == 2;
                int u = 9 + a, w = 13 + k, y = 1 + k;
                for (int j = 1; j < y; j++) {
                    st(u, j, w, P.PANEL);
                }
                st(u, y, w, lane ? P.ESCALATOR : P.PANEL, 1);
                if (!lane) {
                    st(u, y + 1, w, P.RAIL, a == 0 ? 0 : 2);
                }
                u = 25 + a;
                w = 24 - k;
                y = FH + 1 + k;
                for (int j = FH; j < y; j++) {
                    st(u, j, w, P.PANEL);
                }
                st(u, y, w, lane ? P.ESCALATOR : P.PANEL, 3);
                if (!lane) {
                    st(u, y + 1, w, P.RAIL, a == 0 ? 0 : 2);
                }
            }
        }
        for (int a = 1; a <= 2; a++) {
            st(9 + a, FH + 1, 25, P.AIR);
            st(25 + a, 2 * FH + 1, 12, P.AIR);
            st(9 + a, FH, 25, P.EDGE);
            st(25 + a, 2 * FH, 12, P.EDGE);
        }
        for (int[] c : new int[][]{{8, 12}, {29, 12}, {8, 25}, {29, 25}}) {
            column(sx(c[0]), sz(c[1]), 0, 2);
            for (int f = 1; f <= 2; f++) {
                st(c[0], f * FH, c[1], P.EDGE);
            }
        }
        for (int y = 34; y > 27; y--) {
            st(18, y, 18, P.ROD);
        }
        st(18, 27, 18, P.GLOBE);
        // name of the house over the well
        boolean ax = true;
        int nd = sd(1);
        text(STORES[brand], sx(18), FH - 1, sz(13), nd);
        for (int f = 0; f < 3; f++) {
            fit(f, THEMES[brand][f]);
            sdeco(f == 1 ? 11 : f == 2 ? 27 : 18, f * FH + 8, f == 2 ? 10 : 27, f == 2 ? 3 : 1, "galleria_dept_sign", "text=" + THEMES[brand][f]);
            for (int u = 10; u <= 28; u += 9) {
                for (int w : new int[]{4, 33}) {
                    if (sg(u, f * FH + 6, w) == P.AIR) {
                        st(u, f * FH + 6, w, P.GLOW);
                    }
                }
            }
        }
        for (int y = 5; y <= 29; y += 12) {
            st(18, y, 16, P.GLOW);
            st(18, y, 22, P.GLOW);
        }
        // stock boxes, as before two on every floor
        int pinQ = (int) (s.h(0xA1E0, 0, 0) * 4);
        for (int f = 0; f < 3; f++) {
            for (int k = 0; k < 2; k++) {
                boolean pin = f == 2 && q == pinQ && k == 1;
                int u = k == 0 ? 0 : 37, w = 37;
                st(u, f * FH + 1, w, P.THING);
                extras.add(new Extra(sx(u), f * FH + 1, sz(w), sd(3), "loot:" + (pin ? "mall_dept_artifact" : "mall_dept"), "", null));
            }
        }
    }

    private static P floor(int theme, int u, int w) {
        boolean aisle = u >= 7 && u <= 30 && w >= 10 && w <= 27 && !(u >= 9 && u <= 28 && w >= 13 && w <= 24 && false);
        return switch (theme) {
            case PERFUME -> (u + w) % 2 == 0 ? P.WHITE : P.NAVY;
            case WOMEN -> aisle ? P.WHITE : P.ROSE;
            case MEN -> aisle ? P.PARQUET : P.NAVY;
            case LIVING, BEDROOMS -> aisle ? P.FL_CREAM : P.PARQUET;
            case KITCHENS -> aisle ? P.FL_CREAM : (u + w) % 2 == 0 ? P.WHITE : P.FL_TERRA;
            case LAMPS -> P.NAVY;
            case TVS -> aisle ? P.WHITE : P.NAVY;
            case CHRISTMAS -> aisle ? P.ROSE : P.SNOW;
            case GARDEN -> aisle ? P.FL_TERRA : P.TURF;
            case TOYS -> aisle ? P.WHITE : (u / 2 + w / 2) % 2 == 0 ? P.FL_TEAL : P.ROSE;
            default -> P.SVC_FLOOR;
        };
    }

    /** Aisles stay free: everything stands in the four fields around the well. */
    private static boolean field(int u, int w) {
        return u >= 1 && u <= 36 && (w >= 1 && w <= 9 || w >= 28 && w <= 35) || w >= 13 && w <= 24 && (u >= 1 && u <= 6 || u >= 31 && u <= 36);
    }

    private void fit(int f, int theme) {
        int y = f * FH + 1;
        switch (theme) {
            case LIVING, BEDROOMS, KITCHENS -> {
                for (int k = 0; k < 4; k++) {
                    roomSet(y, 1 + k * 9, false, theme, k);
                    roomSet(y, 1 + k * 9, true, theme, k + 4);
                }
                for (int w = 14; w <= 23; w += 3) {
                    sthing(3, y, w, 0, theme == LIVING ? "home_armchair" : theme == BEDROOMS ? "grand_dresser" : "home_dining_table", theme == LIVING ? "part=0" : "", theme == LIVING ? "gray_sofa" : null);
                    sthing(34, y, w, 2, theme == LIVING ? "home_armchair" : theme == BEDROOMS ? "grand_desk" : "home_dining_table", theme == LIVING ? "part=0" : "", theme == LIVING ? "red_sofa" : null);
                    sdeco(1, y, w, 0, "galleria_price_tag", "");
                }
            }
            case PERFUME -> {
                for (int u = 2; u <= 32; u += 8) {
                    for (int w : new int[]{2, 29}) {
                        for (int a = 0; a < 5; a++) {
                            for (int b = 0; b < 5; b++) {
                                boolean rim = a == 0 || b == 0 || a == 4 || b == 4;
                                if (rim && !(a == 2 && b == 4)) {
                                    int d = b == 0 ? 3 : b == 4 ? 1 : a == 0 ? 2 : 0;
                                    st(u + a, y, w + b, P.VITRINE, d);
                                }
                            }
                        }
                        sman(u + 2, y, w + 2, w == 2 ? 1 : 3, r.nextInt(8));
                    }
                }
                for (int w = 14; w <= 23; w += 3) {
                    st(3, y, w, P.PODIUM);
                    sman(3, y + 1, w, 0, r.nextInt(8));
                    st(34, y, w, P.PODIUM);
                    sman(34, y + 1, w, 2, r.nextInt(8));
                }
            }
            case WOMEN, MEN -> {
                for (int u = 2; u <= 35; u++) {
                    for (int w = 2; w <= 8; w += 3) {
                        if (u % 7 != 1) {
                            sthing(u, y, w, 1, "mall_clothes_rack", "", null);
                        }
                    }
                }
                // a runway: one long podium, everybody on it looks at the escalator
                for (int u = 6; u <= 31; u++) {
                    for (int w = 30; w <= 32; w++) {
                        st(u, y, w, P.PODIUM);
                    }
                    if (u % 3 == 0) {
                        sman(u, y + 1, 31, 3, theme == MEN ? 4 + r.nextInt(3) : r.chance(0.2) ? 7 : r.nextInt(4));
                    }
                }
                for (int w = 14; w <= 23; w++) {
                    if (w % 4 != 1) {
                        sthing(2, y, w, 0, "mall_shoe_shelf", "", null);
                        sthing(2, y + 1, w, 0, "mall_shoe_shelf", "", null);
                    } else {
                        sthing(4, y, w, 2, "mall_bench", "", null);
                    }
                    if (w % 3 == 0) {
                        sman(33, y, w, 2, theme == MEN ? 4 + r.nextInt(3) : r.nextInt(4));
                    }
                    sdeco(36, y + 1, w, 2, "mall_mirror", "");
                }
            }
            case LAMPS -> {
                for (int u = 1; u <= 36; u++) {
                    for (int w = 1; w <= 35; w++) {
                        if (!field(u, w) || u % 3 != 1 || w % 3 != 1) {
                            continue;
                        }
                        double t = r.nextDouble();
                        if (t < 0.45) {
                            stall(u, y, w, r.nextInt(4), "home_floor_lamp", "part=0", r.chance(0.75) ? "part=1" : "part=2");
                        } else if (t < 0.8) {
                            sthing(u, y, w, r.nextInt(4), "grand_nightstand", "lit=" + r.chance(0.8), null);
                        } else {
                            st(u, y, w, P.PODIUM);
                            st(u, y + 1, w, P.GLOBE);
                        }
                        if (r.chance(0.5)) {
                            for (int k = 10; k > 8; k--) {
                                st(u, f * FH + k, w, P.ROD);
                            }
                            st(u, f * FH + 8, w, P.GLOBE);
                        }
                    }
                }
            }
            case TVS -> {
                for (int u = 2; u <= 35; u++) {
                    if (u % 9 == 1) {
                        continue;
                    }
                    for (int k = 0; k < 4; k++) {
                        sthing(u, y + k, 1, 1, r.chance(0.7) ? "mall_tv" : "mall_tv_off", "", null);
                        sthing(u, y + k, 35, 3, r.chance(0.5) ? "mall_tv" : "mall_tv_off", "", null);
                    }
                    if (u % 4 != 0) {
                        sthing(u, y, 6, 1, "mall_counter", "", null);
                        sthing(u, y + 1, 6, 1, r.chance(0.6) ? "mall_tv" : "mall_tv_off", "", "television");
                        sthing(u, y, 30, 3, "mall_counter", "", null);
                        sthing(u, y + 1, 30, 3, "mall_register", "", null);
                    }
                }
                for (int k = 0; k < 3; k++) {                                  // somebody is still watching
                    sthing(3, y, 17 + k, 2, "home_armchair", "part=0", "gray_sofa");
                    sthing(1, y, 17 + k, 0, "mall_tv", "", null);
                    sthing(1, y + 1, 17 + k, 0, "mall_tv", "", null);
                }
                sman(5, y, 18, 2, 6);
            }
            case CHRISTMAS -> {
                for (int u = 2; u <= 35; u += 3) {
                    for (int w : new int[]{2, 5, 8, 34}) {
                        double t = r.nextDouble();
                        if (t < 0.6) {
                            stall(u + r.nextInt(2), y, w, r.nextInt(4), "galleria_xmas_tree", "upper=false", "upper=true");
                        } else if (t < 0.85) {
                            sthing(u, y, w, r.nextInt(4), "gift_box", "", null);
                        }
                    }
                }
                // the grotto
                for (int u = 14; u <= 22; u++) {
                    for (int w = 29; w <= 32; w++) {
                        boolean back = w == 32 || u == 14 || u == 22;
                        if (back) {
                            for (int k = 0; k < 4; k++) {
                                st(u, y + k, w, P.SHOW_3);
                            }
                        } else {
                            st(u, y + 4, w, P.SNOW);
                        }
                    }
                }
                sthing(18, y, 31, 3, "grand_armchair_red", "", null);
                sthing(16, y, 31, 3, "gift_box", "", null);
                sthing(20, y, 31, 3, "gift_box", "", null);
                sman(17, y, 30, 3, 7);
                for (int w = 14; w <= 23; w += 3) {
                    stall(3, y, w, 0, "galleria_xmas_tree", "upper=false", "upper=true");
                    stall(34, y, w, 0, "galleria_xmas_tree", "upper=false", "upper=true");
                    sthing(5, y, w + 1, 0, "gift_box", "", null);
                }
            }
            case GARDEN -> {
                for (int k = 0; k < 4; k++) {
                    int u = 2 + k * 9;
                    for (int side = 0; side < 2; side++) {
                        int w = side == 0 ? 4 : 32;
                        int d = side == 0 ? 1 : 3;
                        for (int a = 0; a < 7; a++) {
                            sthing(u + a, y, side == 0 ? 1 : 35, d, "galleria_picket_fence", "", null);
                        }
                        sthing(u + 1, y, w, d, "hood_bench", "", null);
                        sthing(u + 4, y, w, d, k % 2 == 0 ? "home_dining_table" : "galleria_flamingo", "", k % 2 == 0 ? "oak_table" : null);
                        sthing(u + 3, y, w, 0, "home_dining_chair", "", "oak_chair");
                        sthing(u + 5, y, w, 2, "home_dining_chair", "", "oak_chair");
                        sthing(u + 6, y, w + (side == 0 ? 3 : -3), d, "galleria_flamingo", "", null);
                        sthing(u, y, w + (side == 0 ? 3 : -3), d, "mall_plant", "", null);
                    }
                }
                for (int w = 14; w <= 23; w += 3) {
                    sthing(3, y, w, 0, "mall_plant", "", null);
                    sthing(34, y, w, 2, "galleria_flamingo", "", null);
                    sthing(5, y, w, 0, "mall_plant", "", null);
                }
            }
            case TOYS -> {
                for (int u = 2; u <= 35; u++) {
                    for (int w : new int[]{3, 7, 31}) {
                        if (u % 7 != 1) {
                            sthing(u, y, w, 1, "mall_shelf", "", null);
                            if (r.chance(0.3)) {
                                sthing(u, y + 1, w, r.nextInt(4), r.chance(0.5) ? "gift_box" : "balloon_" + new String[]{"red", "blue", "green", "pink", "purple"}[r.nextInt(5)], "", null);
                            }
                        }
                    }
                }
                for (int w = 14; w <= 23; w += 3) {
                    sthing(3, y, w, 0, "mall_kiddie_ride", "", null);
                    sthing(34, y, w, 2, "galleria_horse", "color=" + r.nextInt(4), null);
                }
                sman(6, y, 34, 3, 2);
            }
            default -> {                                                       // where the dummies are kept
                for (int u = 1; u <= 36; u++) {
                    for (int w = 1; w <= 35; w++) {
                        if (field(u, w) && u % 2 == 1 && w % 2 == 1 && r.chance(0.72)) {
                            int du = 27 - u, dw = 12 - w;                      // all of them look at the escalator
                            int d = Math.abs(du) > Math.abs(dw) ? du > 0 ? 0 : 2 : dw > 0 ? 1 : 3;
                            sman(u, y, w, d, r.chance(0.5) ? 7 : r.nextInt(8));
                        }
                    }
                }
            }
        }
    }

    /** A furnished corner without a front wall, eight wide. mirror: at the far wall. */
    private void roomSet(int y, int u0, boolean far, int theme, int k) {
        int fw = far ? 3 : 1;                                                  // looks at the aisle
        int back = (fw + 2) & 3;
        P paper = plus(P.SHOW_0, (k + theme) % 3);
        for (int i = 0; i <= 8; i++) {
            for (int j = 0; j <= 7; j++) {
                boolean wall = j == 0 || i == 8 && u0 + 8 < 36;
                if (wall) {
                    for (int h = 0; h < (j == 0 ? 5 : 4); h++) {
                        st(u0 + i, y + h, rw(j, far), paper);
                    }
                }
            }
        }
        boolean cw = sd(0) == ((sd(fw) + 1) & 3);                              // which way the parts of long furniture run
        switch (theme) {
            case LIVING -> {
                String col = new String[]{"red", "gray", "blue", "white"}[k % 4];
                for (int a = 0; a < 3; a++) {
                    sthing(u0 + 2 + a, y, rw(1, far), fw, "home_sofa", "part=" + (cw ? a : 2 - a), col + "_sofa");
                    for (int j = 2; j <= 4; j++) {
                        if (!(a == 1 && j == 3)) {
                            sdeco(u0 + 2 + a, y, rw(j, far), fw, "home_rug", "");
                        }
                    }
                }
                sthing(u0 + 3, y, rw(3, far), fw, "home_coffee_table", "part=0", "dark_oak_table");
                sthing(u0 + 6, y, rw(3, far), 2, "home_armchair", "part=0", col + "_sofa");
                stall(u0 + 6, y, rw(1, far), fw, "home_floor_lamp", "part=0", r.chance(0.7) ? "part=1" : "part=2");
                stall(u0, y, rw(2, far), 0, "home_bookcase", "part=0", "part=1");
                sdeco(u0 + 3, y + 2, rw(1, far), fw, "grand_painting", "motif=" + r.nextInt(8));
                if (k == 2) {
                    sman(u0 + 5, y, rw(5, far), back, 1);                      // a family of one
                }
            }
            case BEDROOMS -> {
                int a = cw ? 3 : 4, b = cw ? 4 : 3;                            // part 0 lies on the right of someone who looks at the head
                int p0 = cw ? a : a, p1 = b;
                sthing(u0 + p0, y, rw(1, far), fw, "grand_bed", "part=" + (cw ? 0 : 0), null);
                sthing(u0 + p1, y, rw(1, far), fw, "grand_bed", "part=1", null);
                sthing(u0 + p0, y, rw(2, far), fw, "grand_bed", "part=2", null);
                sthing(u0 + p1, y, rw(2, far), fw, "grand_bed", "part=3", null);
                sthing(u0 + 2, y, rw(1, far), fw, "grand_nightstand", "lit=" + r.chance(0.7), null);
                sthing(u0 + 5, y, rw(1, far), fw, "grand_nightstand", "lit=" + r.chance(0.7), null);
                stall(u0, y, rw(3, far), 0, "grand_wardrobe", "upper=false", "upper=true");
                sthing(u0 + 7, y, rw(3, far), 2, "grand_dresser", "", null);
                sdeco(u0 + 7, y + 1, rw(3, far), 2, "grand_mirror", "");
                sdeco(u0 + 3, y + 3, rw(1, far), fw, "grand_painting", "motif=" + r.nextInt(8));
                if (k == 5) {
                    sman(u0 + 6, y, rw(5, far), back, 3);
                }
            }
            default -> {
                String[] rf = {"light_fridge", "white_kitchen_cabinetry", "white_kitchen_sink", "white_kitchen_drawer", "light_stove", "white_kitchen_cabinetry"};
                for (int a = 0; a < 6; a++) {
                    if (a == 0) {
                        stall(u0 + 1, y, rw(1, far), fw, "home_fridge", "part=0", "part=1");
                    } else {
                        sthing(u0 + 1 + a, y, rw(1, far), fw, "home_counter", "part=" + (a == 2 ? 1 : a == 4 ? 2 : 0), rf[a]);
                        sdeco(u0 + 1 + a, y + 2, rw(1, far), fw, "home_wall_cabinet", "");
                    }
                }
                sthing(u0 + 3, y, rw(5, far), fw, "home_dining_table", "", "oak_table");
                sthing(u0 + 4, y, rw(5, far), fw, "home_dining_table", "", "oak_table");
                for (int a = 3; a <= 4; a++) {
                    sthing(u0 + a, y, rw(4, far), fw, "home_dining_chair", "", "oak_chair");
                    sthing(u0 + a, y, rw(6, far), back, "home_dining_chair", "", "oak_chair");
                }
                if (k == 1) {
                    sman(u0 + 6, y, rw(5, far), 2, 0);
                }
            }
        }
        sdeco(u0 + 7, y, rw(7, far), fw, "galleria_price_tag", "");
    }

    private static int rw(int j, boolean far) {
        return far ? 36 - j : 1 + j;
    }

    // --- cameras, light -----------------------------------------------------------------------------------------------------------

    private void cameras() {
        for (int[] c : CAMERAS) {
            if (get(c[0], c[1], c[2]) != P.AIR) {
                set(c[0], c[1], c[2], P.AIR);
            }
            extras.add(new Extra(c[0], c[1], c[2], ((Math.round(c[3] / 90F) & 3) + 1) & 3, "galleria_camera", "", null));
        }
        // the guard room: a wall of screens, a console, a chair that is still warm
        int x0 = 97, z0 = 119;
        for (int w = 1; w <= 11; w++) {
            for (int o = 1; o <= 4; o++) {
                int z = z0 - 1 + w;
                if (get(x0 + 12, o, z) == P.AIR) {
                    thing(x0 + 12, o, z, WE, o == 1 ? "mall_counter" : (w * 7 + o * 3) % 5 == 0 ? "mall_tv_off" : "mall_tv", "", null);
                }
            }
        }
        for (int z = 122; z <= 126; z++) {
            boolean desk = z == CONSOLE[2];
            thing(CONSOLE[0], 1, z, WE, desk ? "galleria_console" : "mall_counter", "", null);
            if (!desk) {
                thing(CONSOLE[0], 2, z, WE, z % 2 == 0 ? "crt_monitor" : "office_papers", "", null);
            }
        }
        thing(CONSOLE[0] - 2, 1, 123, E, "office_chair_black", "", null);
        thing(100, 1, 129, N, "lights_out_switchboard", "", null);
        thing(99, 1, 121, E, "lab_cabinet", "", null);
        deco(98, 2, 128, E, "area_map", "");
    }

    private void daylight() {
        for (int x = 4; x < 157; x += 6) {
            for (int z = 4; z < 157; z += 6) {
                if (!Mall.isVoid(x, z)) {
                    continue;
                }
                for (int y : new int[]{5, 17, 29}) {
                    if (get(x, y, z) == P.AIR) {
                        set(x, y, z, P.GLOW);
                    }
                }
            }
        }
        for (int f = 0; f < 3; f++) {
            for (int x = 3; x < 157; x++) {
                for (int z = 3; z < 157; z++) {
                    if (Mall.concourse(x, z)) {
                        if (get(x, f * FH + 11, z) == P.LIGHT && get(x, f * FH + 6, z) == P.AIR) {
                            set(x, f * FH + 6, z, P.GLOW);
                        }
                    } else if (get(x, f * FH + 11, z) == P.LIGHT) {            // department stores
                        for (int o : new int[]{7, 4}) {
                            if (get(x, f * FH + o, z) == P.AIR) {
                                set(x, f * FH + o, z, P.GLOW);
                            }
                        }
                    } else if (get(x, f * FH + 6, z) == P.LIGHT && get(x, f * FH + 4, z) == P.AIR) {
                        set(x, f * FH + 4, z, P.GLOW);
                    }
                }
            }
        }
    }

    public List<Extra> extras() {
        return extras;
    }

    static boolean passable(P p) {
        return switch (p) {
            case AIR, GLOW, AWNING_0, AWNING_1, PLANT -> true;
            default -> false;
        };
    }
}
