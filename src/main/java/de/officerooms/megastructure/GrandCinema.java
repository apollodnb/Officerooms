package de.officerooms.megastructure;

import de.officerooms.core.Hashing;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * 0.55.0: the cinema as a picture palace (worlds from content version 13 on). Same place, same band (160 x 160, three
 * floors of 12) and the same idea as before: a lobby atrium with galleries, a box office island and two concession
 * stands in the middle, a corridor on each side of it on every floor, auditoriums north and south. New is everything
 * between the walls. Pure Java; {@link CinePalaceBlocks} turns the voxels into blocks.
 *
 * <p>Wings use the depth v: 0 is right behind the corridor, 49 the farthest row of the hall, -1 the wall to the corridor,
 * -2..-6 the corridor, 51..53 the service corridor along the outer wall. The screens hang at the far end, the seats rise
 * towards the corridor, the way in runs underneath them, and behind the last row the projection corridor (seven blocks
 * above the public one) looks into every hall.</p>
 */
public final class GrandCinema {

    public static final int W = 160;
    public static final int H = Cinema.H;
    static final int FH = Cinema.FH;
    public static final int[] DX = {1, 0, -1, 0};
    public static final int[] DZ = {0, 1, 0, -1};
    private static final int E = 0, S = 1, WE = 2, N = 3;

    public enum P {
        SOLID, AIR, GLOW,
        // styles 0 fabric red, 1 palace red, 2 night blue, 3 deco
        WALL_0, WALL_1, WALL_2, WALL_3, TRIM_0, TRIM_1, TRIM_2, TRIM_3, CARPET_0, CARPET_1, CARPET_2, CARPET_3,
        STAIR_0, STAIR_1, STAIR_2, STAIR_3, CEIL_0, CEIL_1, CEIL_2, CEIL_3,
        // lobby
        TERR_CREAM, TERR_DARK, TERR_GOLD, DADO, PAPER, FRIEZE, LOBBY_CEIL, LOBBY_LAMP, LOBBY_LAMP_OFF, COVE, FASCIA, BULBS,
        LOBBY_STAIR, STAIR_BODY, RAIL, COLUMN, COLUMN_BASE, COLUMN_CAP, ROD, GLOBE,
        // corridors, back of house
        SLAB, SLAB_LAMP, SLAB_LAMP_OFF, BRICK, CONCRETE, CONCRETE_STAIR, B_CEIL, B_LAMP, B_LAMP_OFF, RED_LAMP, DOOR_LO, DOOR_HI,
        PORT, MACHINE_LO, MACHINE_HI, FILM_SHELF, REWIND, CANS, FILM_SPILL,
        // halls
        SCREEN, SCREEN_STATIC, SCREEN_OFF, SCREEN_TORN, SCREEN_SEPIA, SCREEN_GREY, FIG_LO, FIG_HI, CURTAIN, CURTAIN_HEM, VALANCE, FLUTED, GILT,
        BOX_FRONT, SPEAKER, UPLIGHT, UPLIGHT_OFF, AISLE, EXIT, ORGAN, STAGE, FAN, FAN_OFF, STARS,
        CH_ROD, CH_HUB, CH_ARM, CH_RING, ARMCHAIR,
        // things
        COUNTER, TICKET, POPCORN, SODA, CANDY, MENU, STANCHION, ROPE, TRASH, SPILL, BENCH, ASHTRAY, PLANT, TEA_TABLE, TEA_CHAIR, BAR,
        BOTTLES, STACKED, PARCEL, VEND_LO, VEND_HI, ARC_LO, ARC_HI, TOILET, BASIN, MIRROR, W_TILE, W_FLOOR, SAFE_DESK,
        SEAT_0, SEAT_1, SEAT_2, SEAT_3, FOLDED_0, FOLDED_1, FOLDED_2, FOLDED_3, BROKEN_0, BROKEN_1, BROKEN_2, BROKEN_3,
        SHEET_0, SHEET_1, SHEET_2, SHEET_3
    }

    static final P[] ALL = P.values();

    public static P part(int code) {
        return ALL[code >> 2];
    }

    /** Things that need more than a voxel: letters (a = glyph), posters (a = motif, b = upper), signs, boxes, leader tiles. */
    public record Extra(int x, int y, int z, int dir, String kind, int a, int b) {
    }

    /** One auditorium, for signs and tests. */
    public record Hall(int number, int floor, boolean north, int x0, int x1, int depth, int style, int kind, int enterX) {
    }

    private final short[] v = new short[W * W * H];
    private final Hashing.Rng r;
    final List<Extra> extras = new ArrayList<>();
    public final List<Hall> halls = new ArrayList<>();
    /** Doorways are cut at the very end: x0, z0, x1, z1, y0, y1. */
    private final List<int[]> doors = new ArrayList<>();
    private int count;

    /** Staircases of the staff: x of the first of five columns. */
    static final int[] CORES = {48, 108, 74, 149};

    public GrandCinema(long seed, int rx, int rz) {
        r = new Hashing.Rng(Hashing.hash(seed, rx, rz, 0x9CA0, 0));
        shell();
        lobby();
        for (int f = 0; f < 3; f++) {
            corridor(true, f);
            corridor(false, f);
            service(true, f);
            service(false, f);
        }
        grandHall();
        int f0 = halls.size();
        for (int f = 0; f < 3; f++) {
            strip(true, f, 7, 46, 0);
            strip(true, f, 114, 153, 0);
        }
        deco();
        southEast();
        for (int i = 0; i < 4; i++) {
            core(i < 2, CORES[i]);
        }
        for (int[] d : doors) {
            fill(d[0], d[4], d[1], d[2], d[5], d[3], P.AIR);
        }
        dress();
        if (halls.size() <= f0) {
            throw new IllegalStateException();
        }
    }

    // --- voxels ---------------------------------------------------------------------------------------------------------

    public int at(int x, int y, int z) {
        return v[(y * W + z) * W + x];
    }

    P get(int x, int y, int z) {
        return x < 0 || z < 0 || y < 0 || x >= W || z >= W || y >= H ? P.SOLID : ALL[v[(y * W + z) * W + x] >> 2];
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
                for (int x = x0; x <= x1; x++) {
                    set(x, y, z, p);
                }
            }
        }
    }

    private static P plus(P base, int k) {
        return ALL[base.ordinal() + k];
    }

    /** z of depth v in the north or south wing. */
    static int z(boolean north, int v) {
        return north ? 56 - v : 104 + v;
    }

    /** Direction to the screens (away from the corridor). */
    static int out(boolean north) {
        return north ? N : S;
    }

    private void wv(boolean n, int x, int y, int v, P p, int d) {
        set(x, y, z(n, v), p, d);
    }

    private void wv(boolean n, int x, int y, int v, P p) {
        set(x, y, z(n, v), p, 0);
    }

    private P gv(boolean n, int x, int y, int v) {
        return get(x, y, z(n, v));
    }

    private void open(boolean n, int x0, int x1, int v0, int v1, int y0, int y1) {
        doors.add(new int[]{x0, z(n, v0), x1, z(n, v1), y0, y1});
    }

    /** Paints a wall cell unless something has already been opened there. */
    private void wall(int x, int y, int z, P p) {
        if (get(x, y, z) != P.AIR) {
            set(x, y, z, p);
        }
    }

    /** A plain wall, unless the other side of it is already a hall. */
    private void plain(int x, int y, int z, P p) {
        P q = get(x, y, z);
        if (q != P.AIR && !(q.ordinal() >= P.WALL_0.ordinal() && q.ordinal() <= P.TRIM_3.ordinal()) && q != P.GILT && q != P.FLUTED) {
            set(x, y, z, p);
        }
    }

    /** Free-standing wall-mounted things: only into air. */
    private void hang(int x, int y, int z, P p, int d) {
        if (get(x, y, z) == P.AIR) {
            set(x, y, z, p, d);
        }
    }

    private void text(String s, int x, int y, int z, int dir) {
        int step = dir == S || dir == WE ? 1 : -1;                              // the reader's left to right
        boolean ax = dir == S || dir == N;
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            if (c != ' ') {
                extras.add(new Extra(x + (ax ? k * step : 0), y, z + (ax ? 0 : k * step), dir, "letter", c >= '0' && c <= '9' ? 26 + c - '0' : c - 'A', 0));
            }
        }
    }

    /** Lettering centred on a point. */
    private void centred(String s, int x, int y, int z, int dir) {
        int h = (s.length() - 1) / 2;
        text(s, x + (dir == S ? -h : dir == N ? h : 0), y, z + (dir == E ? h : dir == WE ? -h : 0), dir);
    }

    private void sign(int x, int y, int z, int dir, int text) {
        extras.add(new Extra(x, y, z, dir, "sign", text, 0));
    }

    // --- shell and lobby --------------------------------------------------------------------------------------------------

    private void shell() {
        for (int y = 0; y < H; y++) {
            for (int z = 1; z < W; z++) {
                for (int x = 1; x < W; x++) {
                    boolean mid = z >= 57 && z <= 103;
                    int o = y % FH;
                    set(x, y, z, o == 0 ? P.CONCRETE : mid ? (o == 11 ? P.FRIEZE : pilaster(x) && (z == 63 || z == 97) ? P.FLUTED : o == 1 ? P.DADO : P.PAPER) : P.BRICK);
                }
            }
        }
    }

    /** Pilasters of the lobby stand opposite the columns. */
    private static boolean pilaster(int x) {
        int a = Math.abs(x - 80);
        return a == 6 || a == 20 || a == 34 || a == 48 || a == 57 || a == 66;
    }

    static boolean gallery(int x, int z) {
        return z <= 67 || z >= 93 || x <= 23 || x >= 137;
    }

    /** West half as drawn, east half mirrored. */
    private static int mx(boolean east, int x) {
        return east ? 160 - x : x;
    }

    private static int md(boolean east, int d) {
        return east && d % 2 == 0 ? 2 - d : d;
    }

    private void lobby() {
        fill(3, 1, 64, 157, 34, 96, P.AIR);
        for (int z = 64; z <= 96; z++) {
            for (int x = 3; x <= 157; x++) {
                // a compass of terrazzo in the middle, a lattice everywhere else
                double q = Math.hypot(x - 80, (z - 80) * 1.15);
                P t;
                if (q < 16) {
                    t = ((int) Math.floor((Math.atan2(z - 80, x - 80) / Math.PI + 1) * 8) & 1) == 0 ? P.TERR_CREAM : P.TERR_DARK;
                } else if (q < 17.2) {
                    t = P.TERR_GOLD;
                } else {
                    int a = Math.floorMod(x + z, 10), b = Math.floorMod(x - z, 10);
                    t = a == 0 && b == 0 ? P.TERR_GOLD : a == 0 || b == 0 ? P.TERR_DARK : P.TERR_CREAM;
                }
                set(x, 0, z, t);
                boolean beam = Math.floorMod(x - 80, 12) == 6 || (z - 80) % 8 == 4;
                boolean lamp = Math.floorMod(x - 80, 12) == 0 && (z - 80) % 8 == 0;
                set(x, 35, z, lamp ? r.chance(0.7) ? P.LOBBY_LAMP : P.LOBBY_LAMP_OFF : P.LOBBY_CEIL);
                if (beam) {
                    set(x, 34, z, P.FRIEZE);
                }
                if (!gallery(x, z)) {
                    continue;
                }
                for (int f = 1; f <= 2; f++) {
                    boolean spot = Math.floorMod(x, 8) == 4 && (z == 65 || z == 95 || x < 24 && z % 8 == 0 || x > 136 && z % 8 == 0);
                    set(x, f * FH - 1, z, spot ? r.chance(0.65) ? P.LOBBY_LAMP : P.LOBBY_LAMP_OFF : P.LOBBY_CEIL);
                    set(x, f * FH, z, (x + z) % 2 == 0 && (x % 6 == 0 || z % 6 == 0) ? P.TERR_DARK : P.TERR_CREAM);
                }
            }
        }
        // edges of the galleries: a band of bulbs, a gold moulding, a balustrade
        for (int f = 1; f <= 2; f++) {
            int y = f * FH;
            for (int z = 64; z <= 96; z++) {
                for (int x = 3; x <= 157; x++) {
                    if (!gallery(x, z)) {
                        continue;
                    }
                    for (int d = 0; d < 4; d++) {
                        int nx = x + DX[d], nz = z + DZ[d];
                        if (nz >= 64 && nz <= 96 && nx >= 3 && nx <= 157 && !gallery(nx, nz)) {
                            set(x, y - 1, z, P.BULBS);
                            set(x, y, z, P.FASCIA);
                            set(x, y + 1, z, P.RAIL, d);
                        }
                    }
                }
            }
        }
        // columns carry the galleries from the floor to the roof
        for (int k : new int[]{6, 20, 34, 48}) {                               // none on the axis
            for (int x : new int[]{80 - k, 80 + k}) {
                column(x, 67);
                column(x, 93);
            }
        }
        for (int east = 0; east < 2; east++) {
            boolean e = east == 1;
            column(mx(e, 23), 72);
            column(mx(e, 23), 88);
            column(mx(e, 23), 67);
            column(mx(e, 23), 93);
            stairs(e);
            under(e);
        }
        boxOffice();
        stand(40);
        stand(94);
        for (int x = 44; x <= 116; x += 12) {
            int len = 5 + Math.abs(x - 80) / 12 % 2 * 4 + r.nextInt(2);
            for (int y = 34; y > 34 - len; y--) {
                set(x, y, 80, P.ROD);
            }
            set(x, 34 - len, 80, P.GLOBE);
        }
        for (int x = 26; x <= 134; x += 12) {
            for (int z = 72; z <= 88; z += 8) {
                for (int y = 5; y <= 29; y += 12) {
                    if (get(x, y, z) == P.AIR) {
                        set(x, y, z, P.GLOW);
                    }
                }
            }
        }
        // ways through the long walls
        for (int f = 0; f < 3; f++) {
            for (int x : new int[]{10, 30, 54, 102, 126, 146}) {
                open(true, x, x + 3, -7, -7, f * FH + 1, f * FH + 4);
                if (f > 0 || x != 54 && x != 102) {
                    open(false, x, x + 3, -7, -7, f * FH + 1, f * FH + 4);
                }
            }
            open(true, 77, 83, -7, -7, f * FH + 1, f * FH + 5);
            if (f > 0) {
                open(false, 78, 81, -7, -7, f * FH + 1, f * FH + 4);
            }
        }
        for (int z = 58; z <= 69; z++) {
            fill(78, 0, z, 82, 0, z, P.CARPET_1);
        }
        centred("NOW SHOWING", 80, 8, 64, S);
        centred("BALCONY", 80, 19, 64, S);
        centred("CIRCLE", 80, 31, 64, S);
        centred("PALACE 1931", 32, 7, 96, N);
    }

    private void column(int x, int z) {
        for (int f = 0; f < 3; f++) {
            int y = f * FH;
            set(x, y + 1, z, P.COLUMN_BASE);
            for (int k = 2; k <= 9; k++) {
                set(x, y + k, z, P.COLUMN);
            }
            set(x, y + 10, z, P.COLUMN_CAP);
            if (f == 2) {
                set(x, 34, z, P.COLUMN_CAP);
                set(x, 33, z, P.COLUMN);
            }
        }
        // the shaft goes on behind the edge of the gallery
        set(x, FH - 1, z, P.FASCIA);
        set(x, 2 * FH - 1, z, P.FASCIA);
    }

    /** The two public staircases of one side: a broad one up to the mezzanine, two narrower ones along its sides to the top. */
    private void stairs(boolean e) {
        int up = md(e, WE);
        int[] lx = {37, 36, 35, 34, 33, 32, 31, 30, 29, 28, 27, 26, 25, 24};
        int[] ly = {1, 2, 3, 4, 5, 6, 6, 6, 7, 8, 9, 10, 11, 12};
        for (int k = 0; k < lx.length; k++) {
            int x = mx(e, lx[k]);
            boolean flat = k == 6 || k == 7;
            for (int z = 75; z <= 85; z++) {
                boolean cheek = z == 75 || z == 85;
                fill(x, 1, z, x, ly[k] - 1, z, P.STAIR_BODY);
                if (cheek) {
                    set(x, ly[k], z, P.STAIR_BODY);
                    set(x, ly[k] + 1, z, P.FASCIA);
                } else if (flat) {
                    set(x, ly[k], z, z >= 78 && z <= 82 ? P.CARPET_1 : P.TERR_CREAM);
                } else {
                    set(x, ly[k], z, z >= 78 && z <= 82 ? P.STAIR_1 : P.LOBBY_STAIR, up);
                }
            }
        }
        for (int z : new int[]{75, 85}) {                                     // newel posts with lamps
            set(mx(e, 38), 1, z, P.COLUMN_BASE);
            set(mx(e, 38), 2, z, P.GLOBE);
            set(mx(e, 24), 14, z, P.GLOBE);
        }
        for (int z = 76; z <= 84; z++) {
            set(mx(e, 23), 13, z, P.AIR);
            set(mx(e, 23), 12, z, z >= 78 && z <= 82 ? P.CARPET_1 : P.TERR_CREAM);
        }
        fill(Math.min(mx(e, 26), mx(e, 28)), 1, 75, Math.max(mx(e, 26), mx(e, 28)), 4, 85, P.AIR);      // the arch under the upper flight
        // mezzanine to the top, both sides
        for (int s = 0; s < 2; s++) {
            int z0 = s == 0 ? 69 : 89;
            for (int k = 0; k < 12; k++) {
                int x = mx(e, 22 - k);
                for (int z = z0; z < z0 + 3; z++) {
                    fill(x, FH + 1, z, x, FH + k, z, P.STAIR_BODY);
                    set(x, FH + 1 + k, z, z == z0 + 1 ? P.STAIR_1 : P.LOBBY_STAIR, up);
                }
            }
            int x0 = Math.min(mx(e, 12), mx(e, 19)), x1 = Math.max(mx(e, 12), mx(e, 19));
            for (int z = z0; z < z0 + 3; z++) {
                for (int x = x0; x <= x1; x++) {
                    for (int y = 23; y <= 24; y++) {
                        if (get(x, y, z) != P.LOBBY_STAIR && get(x, y, z) != P.STAIR_1 && get(x, y, z) != P.STAIR_BODY) {
                            set(x, y, z, P.AIR);
                        }
                    }
                }
            }
            for (int x = x0; x <= x1; x++) {
                set(x, 25, z0 - 1, P.RAIL, S);
                set(x, 25, z0 + 3, P.RAIL, N);
            }
            for (int z = z0; z < z0 + 3; z++) {
                set(mx(e, 20), 25, z, P.RAIL, up);
            }
            // a handrail wall on the open side of the flight, stepping up with it
            int side = s == 0 ? z0 + 3 : z0 - 1;
            for (int k = 1; k < 12; k++) {
                int x = mx(e, 22 - k);
                int top = Math.min(FH + 1 + k, 2 * FH - 2);
                fill(x, FH + 1, side, x, top, side, P.STAIR_BODY);
                if (top < 2 * FH - 2) {
                    set(x, top + 1, side, P.FASCIA);
                }
            }
        }
    }

    /** Under the mezzanine: the restrooms in the west, the arcade in the east. */
    private void under(boolean e) {
        int x0 = e ? 141 : 10, x1 = e ? 150 : 19;
        fill(x0 - 1, 1, 71, x1 + 1, 10, 87, P.PAPER);
        fill(x0 - 1, 1, 71, x1 + 1, 1, 87, P.DADO);
        if (e) {
            fill(x0, 1, 72, x1, 5, 86, P.AIR);
            fill(x0, 0, 72, x1, 0, 86, P.CARPET_2);
            fill(x0, 6, 72, x1, 6, 86, P.STARS);
            fill(140, 1, 76, 140, 4, 82, P.AIR);
            for (int z = 72; z <= 86; z++) {
                if (z % 2 == 0) {
                    arcade(x1, z, WE);
                }
            }
            for (int x = 142; x <= 149; x += 2) {
                arcade(x, 72, S);
                arcade(x, 86, N);
            }
            arcade(145, 78, WE);
            arcade(145, 80, WE);
            arcade(146, 78, E);
            arcade(146, 80, E);
            centred("ARCADE", 139, 6, 79, WE);
            return;
        }
        for (int k = 0; k < 2; k++) {
            int z0 = k == 0 ? 72 : 80;
            fill(x0, 1, z0, x1, 4, z0 + 6, P.AIR);
            fill(x0, 0, z0, x1, 0, z0 + 6, P.W_FLOOR);
            fill(x0, 5, z0, x1, 5, z0 + 6, P.B_CEIL);
            fill(x0 - 1, 1, z0 - 1, x1, 4, z0 - 1, P.W_TILE);
            fill(x0 - 1, 1, z0 + 7, x1, 4, z0 + 7, P.W_TILE);
            fill(x0 - 1, 1, z0, x0 - 1, 4, z0 + 6, P.W_TILE);
            for (int j = 0; j < 4; j++) {                                      // cubicles
                int cx = x0 + j * 2 + j / 4;
                wall(cx, 1, z0, P.TOILET);
                set(cx, 1, z0, P.TOILET, S);
                fill(cx + 1, 1, z0, cx + 1, 2, z0 + 1, P.W_TILE);
            }
            for (int x = x0 + 1; x <= x1 - 2; x += 2) {
                set(x, 1, z0 + 6, P.BASIN, N);
                set(x, 2, z0 + 6, P.MIRROR, N);
            }
            set(x0 + 3, 5, z0 + 3, P.B_LAMP);
            set(x0 + 7, 5, z0 + 3, k == 0 ? P.B_LAMP : P.B_LAMP_OFF);
            fill(x1 + 1, 1, z0 + 3, x1 + 1, 3, z0 + 4, P.AIR);
        }
        centred("RESTROOMS", 21, 6, 79, E);
    }

    private void arcade(int x, int z, int d) {
        set(x, 1, z, P.ARC_LO, d);
        set(x, 2, z, P.ARC_HI, d);
    }

    private void boxOffice() {
        int x0 = 70, x1 = 90, z0 = 70, z1 = 76;
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                for (int y = 1; y <= 9; y++) {
                    P p = P.AIR;
                    int d = 0;
                    if (y == 5) {
                        p = P.LOBBY_CEIL;
                    } else if (y == 6 || y == 8) {
                        p = edge ? P.BULBS : y == 8 ? P.FASCIA : P.AIR;
                    } else if (y == 7) {
                        p = edge ? P.FRIEZE : P.AIR;
                    } else if (y < 5 && corner) {
                        p = P.FLUTED;
                    } else if (y < 5 && z == z1) {
                        p = y == 1 ? P.COUNTER : y <= 3 ? x % 4 == 2 ? P.FLUTED : P.TICKET : P.FRIEZE;
                        d = S;
                    } else if (y < 5 && edge) {
                        p = y == 1 ? P.DADO : y == 4 ? P.FRIEZE : P.PAPER;
                    }
                    set(x, y, z, p, d);
                }
            }
        }
        set(80, 5, 73, P.LOBBY_LAMP);
        set(74, 5, 73, P.LOBBY_LAMP);
        set(86, 5, 73, P.LOBBY_LAMP);
        fill(x0, 1, 72, x0, 2, 73, P.AIR);
        for (int x = 73; x <= 87; x += 7) {
            set(x, 1, 74, P.SAFE_DESK, S);
        }
        extras.add(new Extra(80, 1, 71, S, "box:cinema_box_office", 0, 0));
        centred("TICKETS", 80, 7, 77, S);
        for (int x = 72; x <= 88; x++) {
            for (int z : new int[]{79, 82}) {
                if (Math.abs(x - 80) > 1) {
                    set(x, 1, z, Math.abs(x - 80) % 4 == 2 ? P.STANCHION : P.ROPE, N);
                }
            }
        }
    }

    private void stand(int sx) {
        for (int a = 0; a <= 26; a++) {
            int x = sx + a;
            boolean end = a == 0 || a == 26;
            for (int z = 88; z <= 96; z++) {
                if (end) {
                    fill(x, 1, z, x, 6, z, z == 88 ? P.FLUTED : P.PAPER);
                }
                if (get(x, 7, z) == P.AIR || z == 93) {
                    set(x, 7, z, z == 88 ? P.BULBS : P.LOBBY_CEIL);
                }
                if (z > 88 && !end) {
                    set(x, 0, z, P.TERR_DARK);
                    if (z == 92 && a % 6 == 3) {
                        set(x, 7, z, P.LOBBY_LAMP);
                    }
                }
                if (!end && z == 93) {
                    fill(x, 1, z, x, 6, z, P.AIR);                             // the counter hall is free of columns
                }
            }
            if (end) {
                continue;
            }
            set(x, 6, 88, P.FRIEZE);
            if (a > 1) {
                set(x, 1, 88, a % 9 == 5 ? P.CANDY : P.COUNTER, N);
                if (a % 9 == 3 || a % 9 == 7) {
                    set(x, 2, 88, a % 9 == 3 ? P.POPCORN : P.SODA, N);
                }
            }
            if (a % 5 != 2) {
                set(x, 1, 96, P.COUNTER, N);
                if (a % 5 == 4) {
                    set(x, 2, 96, r.chance(0.5) ? P.POPCORN : P.SODA, N);
                }
            }
            if (a % 7 >= 2 && a % 7 <= 5) {
                set(x, 4, 96, P.MENU, N);
                set(x, 5, 96, P.MENU, N);
            }
        }
        extras.add(new Extra(sx + 12, 1, 96, N, "box:cinema_concessions", 0, 0));
        centred("CONCESSIONS", sx + 13, 6, 87, N);
    }

    // --- corridors, projection, service -------------------------------------------------------------------------------------

    private void corridor(boolean n, int f) {
        int y = f * FH;
        for (int x = 3; x <= 157; x++) {
            boolean old = !n && x <= 73;                                       // the wing of 1931
            for (int v = -6; v <= -2; v++) {
                wv(n, x, y, v, old ? P.CARPET_3 : v == -2 || v == -6 ? P.CARPET_1 : P.CARPET_0);
                for (int k = 1; k <= 5; k++) {
                    wv(n, x, y + k, v, P.AIR);
                }
                boolean lamp = v == -4 && x % 7 == 4;
                wv(n, x, y + 6, v, lamp ? r.chance(0.7) ? P.SLAB_LAMP : P.SLAB_LAMP_OFF : P.SLAB);
                for (int k = 7; k <= 10; k++) {
                    wv(n, x, y + k, v, P.AIR);
                }
                boolean work = v == -4 && x % 11 == 5;
                wv(n, x, y + 11, v, work ? r.chance(0.6) ? P.B_LAMP : P.B_LAMP_OFF : P.B_CEIL);
            }
            for (int k = 1; k <= 5; k++) {
                wall(x, y + k, z(n, -1), old ? k == 1 ? P.TRIM_3 : P.WALL_3 : k == 1 ? P.DADO : k == 5 ? P.FRIEZE : P.PAPER);
            }
            for (int k = 6; k <= 10; k++) {
                wall(x, y + k, z(n, -1), P.BRICK);
            }
        }
        if (!n) {                                                              // an arch where the old house begins
            for (int v : new int[]{-2, -6}) {
                for (int k = 1; k <= 5; k++) {
                    wv(false, 73, y + k, v, P.FLUTED);
                }
            }
            for (int v = -5; v <= -3; v++) {
                wv(false, 73, y + 5, v, P.GILT);
            }
            sign(74, y + 4, z(false, -6) + 1, E, 7);
        }
    }

    private void service(boolean n, int f) {
        int y = f * FH;
        for (int x = 3; x <= 157; x++) {
            for (int v = 0; v <= 53; v++) {
                if (v < 51 && x > 5 && x < 155) {
                    continue;
                }
                wv(n, x, y, v, P.CONCRETE);
                for (int k = 1; k <= 4; k++) {
                    wv(n, x, y + k, v, P.AIR);
                }
                boolean lamp = v == 52 && x % 9 == 4 || (x == 4 || x == 156) && v % 9 == 4 && v < 50;
                wv(n, x, y + 5, v, lamp ? r.chance(0.6) ? P.B_LAMP : P.B_LAMP_OFF : P.B_CEIL);
            }
        }
        open(n, 3, 5, -1, -1, y + 1, y + 3);
        open(n, 155, 157, -1, -1, y + 1, y + 3);
    }

    /** Staff staircase: two flights of three steps around a wall for every half floor; public landings and projection landings in turn. */
    private void core(boolean n, int x0) {
        int o = out(n), c = (o + 2) & 3;
        fill(x0 - 1, 0, z(n, 0), x0 + 5, 35, z(n, 7), P.BRICK);
        fill(x0, 1, z(n, 0), x0 + 4, 34, z(n, 6), P.AIR);
        fill(x0, 0, z(n, 0), x0 + 4, 0, z(n, 6), P.CONCRETE);
        fill(x0 + 2, 1, z(n, 2), x0 + 2, 34, z(n, 4), P.BRICK);
        for (int half = 0; half <= 5; half++) {
            int y = half * 6;
            fill(x0, y, z(n, 0), x0 + 4, y, z(n, 1), P.CONCRETE);
            boolean pub = half % 2 == 0;
            wv(n, x0 + 2, y + 1, -1, P.DOOR_LO, o);
            wv(n, x0 + 2, y + 2, -1, P.DOOR_HI, o);
            if (pub) {
                sign(x0 + 3, y + 2, z(n, -2), c, 4);
            }
            if (half == 5) {
                break;
            }
            for (int k = 0; k < 3; k++) {
                for (int w = 0; w < 2; w++) {
                    wv(n, x0 + w, y + k, 2 + k, P.CONCRETE);
                    wv(n, x0 + w, y + 1 + k, 2 + k, P.CONCRETE_STAIR, o);
                    wv(n, x0 + 3 + w, y + 3 + k, 4 - k, P.CONCRETE);
                    wv(n, x0 + 3 + w, y + 4 + k, 4 - k, P.CONCRETE_STAIR, c);
                }
            }
            fill(x0, y + 3, z(n, 5), x0 + 4, y + 3, z(n, 6), P.CONCRETE);
            hang(x0 + 2, y + 6, z(n, 6), P.RED_LAMP, c);
        }
    }

    // --- auditoriums --------------------------------------------------------------------------------------------------------

    private int kind() {
        double u = r.nextDouble();
        return u < 0.22 ? Cinema.NORMAL : u < 0.42 ? 5 : u < 0.55 ? Cinema.STATIC : u < 0.7 ? Cinema.DARK : u < 0.87 ? Cinema.WRECKED : Cinema.FIGURE;
    }

    private static final int[][] FORTY = {{25, 14}, {14, 25}, {19, 20}, {20, 19}, {40}, {25, 14}};

    /** Fills a 40 wide strip of one floor with halls of different sizes. */
    private void strip(boolean n, int f, int x0, int x1, int style) {
        int x = x0;
        int col = r.nextInt(3);                                                // neighbours share a wall, so they share the colour
        for (int w : FORTY[r.nextInt(FORTY.length)]) {
            hall(n, f, x, x + w - 1, w < 18 ? 26 + r.nextInt(6) : w < 24 ? 34 + r.nextInt(8) : w < 30 ? 40 + r.nextInt(5) : 50, 1, 6, col, r.chance(0.5));
            x += w + 1;
        }
    }

    private void southEast() {
        boolean left = r.chance(0.5);                                          // the big screen: two floors high
        int bx = left ? 80 : 108;
        hall(false, 0, bx, bx + 39, 50, 2, 12, 2, left);
        for (int f = 0; f < 2; f++) {
            int a = left ? 121 : 80;
            hall(false, f, a, a + 26, 41 + r.nextInt(4), 1, 6, 2, !left);
        }
        int x = 80;
        int col = r.nextInt(2);
        int[][] parts = {{25, 25, 16}, {16, 25, 25}, {16, 16, 16, 17}, {33, 34}, {40, 27}};
        for (int w : parts[r.nextInt(parts.length)]) {
            hall(false, 2, x, x + w - 1, w < 18 ? 26 + r.nextInt(6) : w < 30 ? 38 + r.nextInt(7) : 50, 1, 6, col, r.chance(0.5));
            x += w + 1;
        }
    }

    /**
     * Rows of seats that rise towards the corridor from depth v1 to 0; every row is three deep. Below them a way in at the
     * level of the corridor: an open cutting at the front, a tunnel once there are four blocks above it.
     */
    private void tier(boolean n, int x0, int x1, int y, int v1, IntUnaryOperator lf, int tx0, int tx1, int[][] aisles, int style, int carpet, int kind, boolean parapet) {
        int o = out(n), c = (o + 2) & 3;
        int before = 0;
        for (int v = v1; v >= 0; v--) {
            int s = v1 - v;
            int lv = lf.applyAsInt(s / 3);
            boolean step = lv > before;
            for (int x = x0; x <= x1; x++) {
                boolean way = x >= tx0 && x <= tx1;
                boolean edge = x == tx0 - 1 || x == tx1 + 1;
                boolean aisle = false;
                for (int[] a : aisles) {
                    aisle |= x >= a[0] && x <= a[1];
                }
                if (way && lv < 4) {
                    wv(n, x, y, v, P.CARPET_1);
                    continue;
                }
                for (int k = way ? 4 : 1; k <= lv; k++) {
                    wv(n, x, y + k, v, plus(P.CARPET_0, carpet));
                }
                if (way) {
                    wv(n, x, y, v, P.CARPET_1);
                    if (x == (tx0 + tx1) / 2 && v % 6 == 2) {
                        wv(n, x, y + 4, v, kind == Cinema.WRECKED && r.chance(0.5) ? P.SLAB_LAMP_OFF : P.SLAB_LAMP);
                    }
                    if (before < 4) {
                        wv(n, x, y + lv + 1, v, P.RAIL, o);
                    }
                }
                if (edge && lv >= 1 && lv <= 3) {
                    wv(n, x, y + lv + 1, v, P.RAIL, x < tx0 ? E : WE);
                    continue;
                }
                if (aisle && !way) {
                    if (step) {
                        wv(n, x, y + lv, v, plus(P.STAIR_0, carpet), c);
                    }
                    continue;
                }
                if (parapet && s == 0) {
                    if (!way) {
                        wv(n, x, y + 1, v, P.BOX_FRONT, o);
                    } else {
                        wv(n, x, y + 1, v, P.BOX_FRONT, o);
                    }
                    continue;
                }
                if (s % 3 == 1 && gv(n, x, y + lv + 1, v) == P.AIR) {
                    double u = r.nextDouble();
                    double gone = kind == Cinema.WRECKED ? 0.25 : 0.03;
                    double broken = kind == Cinema.WRECKED ? 0.6 : 0.1;
                    if (u >= gone) {
                        P seat = u < broken ? P.BROKEN_0 : style == 3 && u > 0.72 ? P.SHEET_0 : u < 0.55 ? P.FOLDED_0 : P.SEAT_0;
                        wv(n, x, y + lv + 1, v, plus(seat, style), o);
                    }
                } else if (r.chance(kind == Cinema.WRECKED ? 0.05 : 0.008) && gv(n, x, y + lv + 1, v) == P.AIR) {
                    wv(n, x, y + lv + 1, v, P.SPILL);
                }
            }
            if (s % 3 == 1 && kind != Cinema.DARK) {                           // step lights at the walls
                for (int x : new int[]{x0, x1}) {
                    if ((x < tx0 || x > tx1) && gv(n, x, y + lv + 1, v) == P.AIR) {
                        wv(n, x, y + lv + 1, v, P.AISLE, x == x0 ? E : WE);
                    }
                }
            }
            before = lv;
        }
    }

    /** An auditorium of any size. tall: floors it reaches through; m: height of the last row; wayLeft: side of the way in. */
    private void hall(boolean n, int f, int x0, int x1, int depth, int tall, int m, int style, boolean wayLeft) {
        int y = f * FH;
        int hh = tall * FH - 2;
        int w = x1 - x0 + 1;
        int o = out(n), c = (o + 2) & 3;
        int kind = style == 3 ? r.chance(0.6) ? 6 : kind() : kind();
        for (int v = -1; v <= depth; v++) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                boolean shell = v < 0 || v == depth || x < x0 || x > x1;
                if (shell) {
                    if (v < 0) {                                               // seen from the last row
                        for (int k = 7; k <= hh; k++) {
                            int o12 = k % FH;
                            if (x >= x0 && x <= x1 && (o12 >= 7 && o12 <= 10 || k == FH || k == FH - 1)) {
                                wall(x, y + k, z(n, -1), k == hh ? plus(P.TRIM_0, style) : plus(P.WALL_0, style));
                            }
                        }
                        continue;
                    }
                    for (int k = 1; k <= hh; k++) {
                        boolean pil = v % 8 == 4 || v == depth && Math.floorMod(x - x0, 6) == 3;
                        wall(x, y + k, z(n, v), style == 3 && pil ? P.GILT : k == hh || pil ? plus(P.TRIM_0, style) : plus(P.WALL_0, style));
                    }
                    continue;
                }
                wv(n, x, y, v, plus(P.CARPET_0, style));
                for (int k = 1; k <= hh; k++) {
                    wv(n, x, y + k, v, P.AIR);
                }
                boolean cove = x == x0 || x == x1;
                wv(n, x, y + hh + 1, v, style == 3 && !cove && v % 6 != 0 ? P.CEIL_3 : cove && kind != Cinema.DARK && kind != Cinema.WRECKED && v % 2 == 0 ? P.COVE : plus(P.CEIL_0, style));
            }
        }
        int pw = w >= 24 ? 3 : 2;
        int tx0 = wayLeft ? x0 : x1 - pw + 1, tx1 = tx0 + pw - 1;
        int[][] aisles = w >= 30 ? new int[][]{wayLeft ? new int[]{x1 - 1, x1} : new int[]{x0, x0 + 1}, {(x0 + x1) / 2 - 1, (x0 + x1) / 2 + 1}}
                : new int[][]{wayLeft ? new int[]{x1 - 1, x1} : new int[]{x0, x0 + 1}};
        int front = depth - 8;
        int rows = (front + 1) / 3;
        IntUnaryOperator lf = q -> (Math.min(rows - 1, q) + 1) * m / rows + ((Math.min(rows - 1, q) + 1) * m % rows == 0 ? 0 : 1);
        tier(n, x0, x1, y, front, lf, tx0, tx1, aisles, style, style, kind, false);
        open(n, tx0, tx1, -1, -1, y + 1, y + 3);
        // the screen with its curtain; the exit beside it
        int sv = depth - 1;
        int ex0 = wayLeft ? x1 - 1 : x0, ex1 = ex0 + 1;
        int sx0 = x0 + 3, sx1 = x1 - 3;
        int sy0 = tall == 1 ? 2 : 3, sy1 = tall == 1 ? 9 : Math.min(hh - 3, 3 + (sx1 - sx0 + 1) * 5 / 9);
        for (int x = x0; x <= x1; x++) {
            boolean exit = x >= ex0 && x <= ex1;
            for (int k = 1; k <= hh; k++) {
                if (exit && k <= 4) {
                    continue;
                }
                P p;
                if (x >= sx0 && x <= sx1 && k >= sy0 && k <= sy1) {
                    p = switch (kind) {
                        case Cinema.STATIC -> P.SCREEN_STATIC;
                        case Cinema.DARK -> P.SCREEN_OFF;
                        case Cinema.WRECKED -> r.chance(0.16) ? P.SCREEN_OFF : P.SCREEN_TORN;
                        case 6 -> P.SCREEN_SEPIA;
                        case 5 -> P.SCREEN_GREY;
                        default -> P.SCREEN;
                    };
                } else if (x >= sx0 && x <= sx1) {
                    p = k < sy0 ? P.STAGE : k == sy1 + 1 ? P.VALANCE : style == 3 ? P.GILT : P.TRIM_0;
                } else {
                    p = style == 3 && (x == sx0 - 1 || x == sx1 + 1) ? P.FLUTED : k == 1 || exit && k == 5 ? P.CURTAIN_HEM : P.CURTAIN;
                }
                wv(n, x, y + k, sv, p, c);
            }
        }
        int mid = (x0 + x1) / 2;
        if (kind == Cinema.FIGURE) {
            wv(n, mid + 1, y + sy0, sv, P.FIG_LO, c);
            wv(n, mid + 1, y + sy0 + 1, sv, P.FIG_HI, c);
        }
        if (kind == 5) {
            int ly = (sy0 + sy1 + 1) / 2 - 4;
            for (int a = 0; a < 8; a++) {
                for (int b = 0; b < 8; b++) {
                    int tx = c == S ? mid - 3 + a : mid + 4 - a;               // a runs to the reader's right
                    extras.add(new Extra(tx, y + ly + 7 - b, z(n, sv), c, "leader", b * 8 + a, 0));
                }
            }
        }
        wv(n, ex0, y + 4, sv, P.EXIT, c);
        wv(n, ex1, y + 4, sv, P.EXIT, c);
        open(n, ex0, ex1, depth, depth, y + 1, y + 3);
        if (depth < 47) {
            backroom(n, f, x0, x1, depth + 1, 49);
        }
        // lamps and loudspeakers on the side walls
        for (int v = 3; v < depth - 3; v += 8) {
            int s = front - v;
            int lv = s < 0 ? 0 : lf.applyAsInt(s / 3);
            for (int side = 0; side < 2; side++) {
                int x = side == 0 ? x0 : x1, d = side == 0 ? E : WE;
                boolean lit = kind != Cinema.DARK && r.chance(kind == Cinema.WRECKED ? 0.35 : 0.8);
                int ly = Math.min(hh - 1, lv + 3);
                hang(x, y + ly, z(n, v), style == 3 ? lit ? P.FAN : P.FAN_OFF : lit ? P.UPLIGHT : P.UPLIGHT_OFF, d);
                if (tall == 2) {
                    hang(x, y + Math.max(17, ly), z(n, v), style == 3 ? P.FAN : P.UPLIGHT, d);
                }
                hang(x, y + Math.min(hh, Math.max(lv + 4, 8)), z(n, v + 4), P.SPEAKER, d);
            }
        }
        if (w >= 30 && kind != Cinema.DARK) {                                  // the light of the screen reaches the middle
            for (int v = 6; v < depth - 4; v += 9) {
                int s = front - v;
                int gy = y + (s < 0 ? 0 : lf.applyAsInt(s / 3)) + 4;
                for (int x = x0 + 9; x <= x1 - 8; x += 11) {
                    if (gv(n, x, gy, v) == P.AIR) {
                        wv(n, x, gy, v, P.GLOW);
                    }
                }
            }
        }
        // the projector looks over the last row
        int py = y + (tall - 1) * FH + 6;
        projector(n, mid + (style == 3 ? 1 : 0), py, kind != Cinema.DARK && kind != Cinema.WRECKED);
        int number = ++count;
        halls.add(new Hall(number, f, n, x0, x1, depth, style, kind, (tx0 + tx1) / 2));
        centred(Integer.toString(number), (tx0 + tx1) / 2, y + 4, z(n, -2), c);
        if (m == FH) {                                                         // the last row is level with the floor above
            for (int[] a : aisles) {
                open(n, a[0], a[1], -1, -1, y + FH + 1, y + FH + 3);
            }
        }
        if (r.chance(0.55)) {
            int bx = mid + (wayLeft ? 3 : -3);
            wv(n, bx, y + m + 1, 0, P.AIR);
            extras.add(new Extra(bx, y + m + 1, z(n, 0), o, "box:cinema_lost_found", 0, 0));
        }
    }

    /** A machine in the projection corridor (floor block at py) and the glass in front of it. */
    private void projector(boolean n, int x, int py, boolean lit) {
        int o = out(n);
        for (int k = 1; k <= 3; k++) {
            wall(x - 2, py + k, z(n, -1), P.FLUTED);
            wall(x + 2, py + k, z(n, -1), P.FLUTED);
        }
        for (int a = -1; a <= 1; a++) {
            wv(n, x + a, py + 2, -1, P.PORT, o);
            wv(n, x + a, py + 3, -1, P.PORT, o);
        }
        wv(n, x, py + 1, -2, P.MACHINE_LO, o);
        wv(n, x, py + 2, -2, P.MACHINE_HI, o);
        extras.add(new Extra(x, py + 2, z(n, -2), o, lit ? "beam" : "nobeam", 0, 0));
        wv(n, x + 3, py + 1, -2, P.REWIND, (o + 2) & 3);
        wv(n, x - 3, py + 1, -2, P.CANS, (o + 2) & 3);
    }

    /** Rooms behind the smaller screens: nobody was meant to see them. */
    private void backroom(boolean n, int f, int x0, int x1, int v0, int v1) {
        int y = f * FH;
        int o = out(n), c = (o + 2) & 3;
        for (int v = v0; v <= v1; v++) {
            for (int x = x0; x <= x1; x++) {
                wv(n, x, y, v, P.CONCRETE);
                for (int k = 1; k <= 4; k++) {
                    wv(n, x, y + k, v, P.AIR);
                }
                boolean lamp = (x - x0) % 7 == 3 && (v - v0) % 6 == 2;
                wv(n, x, y + 5, v, lamp ? r.chance(0.5) ? P.B_LAMP : P.B_LAMP_OFF : P.B_CEIL);
            }
        }
        for (int v = v0 - 1; v <= v1 + 1; v++) {
            for (int k = 1; k <= 4; k++) {
                if (v >= v0 && v <= v1) {
                    plain(x0 - 1, y + k, z(n, v), P.BRICK);
                    plain(x1 + 1, y + k, z(n, v), P.BRICK);
                }
            }
        }
        int mid = (x0 + x1) / 2;
        open(n, mid, mid + 1, 50, 50, y + 1, y + 3);
        int what = r.nextInt(4);
        for (int v = v0; v <= v1; v++) {
            for (int x = x0; x <= x1; x++) {
                boolean clear = x <= x0 + 2 || x >= x1 - 2 || Math.abs(x - mid) <= 2 || v == v0 || v == v1;
                if (clear) {
                    continue;
                }
                int a = x - x0, b = v - v0;
                switch (what) {
                    case 0 -> {                                                // seats taken out of a hall, in rows
                        if (b % 3 == 1 && r.chance(0.75)) {
                            wv(n, x, y + 1, v, plus(r.chance(0.5) ? P.BROKEN_0 : P.SHEET_0, r.nextInt(3)), r.nextInt(4));
                        }
                    }
                    case 1 -> {                                                // film archive
                        if (b % 3 == 1) {
                            for (int k = 1; k <= 3; k++) {
                                wv(n, x, y + k, v, P.FILM_SHELF, c);
                            }
                        } else if (r.chance(0.05)) {
                            wv(n, x, y + 1, v, r.chance(0.5) ? P.FILM_SPILL : P.CANS, r.nextInt(4));
                        }
                    }
                    case 2 -> {                                                // stock room
                        if (b % 3 == 1 && a % 5 != 4 && r.chance(0.8)) {
                            wv(n, x, y + 1, v, r.chance(0.8) ? P.PARCEL : P.TRASH, c);
                            if (r.chance(0.4)) {
                                wv(n, x, y + 2, v, P.PARCEL, o);
                            }
                        }
                    }
                    default -> {                                               // canteen of the staff
                        if (b % 4 == 2 && a % 5 == 2) {
                            wv(n, x, y + 1, v, P.TEA_TABLE);
                        } else if (b % 4 == 2 && (a % 5 == 1 || a % 5 == 3)) {
                            wv(n, x, y + 1, v, P.STACKED, a % 5 == 1 ? E : WE);
                        }
                    }
                }
            }
        }
        if (what == 3) {
            wv(n, x0 + 3, y + 1, v0, P.VEND_LO, o);
            wv(n, x0 + 3, y + 2, v0, P.VEND_HI, o);
        }
        if (what == 1) {
            wv(n, x0 + 3, y + 3, v0, P.RED_LAMP, o);
        }
    }

    // --- the great hall ------------------------------------------------------------------------------------------------------

    /** Three floors high: stalls, balcony, circle, eight boxes, a stage behind a gilt arch, a chandelier under a false sky. */
    private void grandHall() {
        final boolean n = true;
        for (int v = 0; v <= 49; v++) {
            for (int x = 57; x <= 103; x++) {
                boolean side = x == 57 || x == 103;
                double e = Math.hypot((x - 80) / 23.0, (v - 26) / 20.0);
                int top = side ? 35 : e > 1 ? 32 : e > 0.78 ? 33 : e > 0.56 ? 34 : 35;
                if (v >= 43) {
                    top = 28;
                }
                for (int y = 0; y < H; y++) {
                    P p;
                    if (side || y >= top) {
                        boolean pil = v % 6 == 2;
                        p = !side ? y == top && top == 35 ? P.STARS : y == top ? e <= 1 && e > 0.97 || Math.abs(e - 0.78) < 0.02 || Math.abs(e - 0.56) < 0.03 ? P.COVE : P.CEIL_1 : P.GILT
                                : y % FH == 0 || y % FH == 11 ? P.GILT : pil ? P.FLUTED : y % FH == 1 ? P.TRIM_1 : P.WALL_1;
                    } else {
                        p = y == 0 ? P.CARPET_1 : P.AIR;
                    }
                    wv(n, x, y, v, p);
                }
            }
        }
        for (int x = 57; x <= 103; x++) {                                      // the wall behind the stage
            for (int y = 1; y < H; y++) {
                wv(n, x, y, 50, P.BRICK);
            }
        }
        // side passages on every floor: to the boxes, to the stalls, to the service corridor
        for (int s = 0; s < 2; s++) {
            boolean e = s == 1;
            int x0 = e ? 104 : 54;
            for (int f = 0; f < 3; f++) {
                int y = f * FH;
                for (int v = 0; v <= 49; v++) {
                    for (int x = x0; x <= x0 + 2; x++) {
                        wv(n, x, y, v, P.CARPET_1);
                        for (int k = 1; k <= 4; k++) {
                            wv(n, x, y + k, v, P.AIR);
                        }
                        wv(n, x, y + 5, v, x == x0 + 1 && v % 8 == 4 ? r.chance(0.7) ? P.LOBBY_LAMP : P.LOBBY_LAMP_OFF : P.LOBBY_CEIL);
                    }
                    for (int k = 1; k <= 4; k++) {
                        wall(e ? 107 : 53, y + k, z(n, v), k == 1 ? P.TRIM_1 : P.WALL_1);
                    }
                }
                open(n, x0, x0 + 2, -1, -1, y + 1, y + 3);
                open(n, x0, x0 + 2, 50, 50, y + 1, y + 3);
                sign(e ? x0 - 1 : x0 + 3, y + 3, z(n, -2), S, f == 0 ? 0 : 3);
            }
            int wx = e ? 103 : 57;
            open(n, wx, wx, 39, 40, 1, 3);
        }
        // stalls
        tier(n, 58, 102, 0, 37, q -> Math.min(6, (q + 1) / 2), 78, 82, new int[][]{{58, 60}, {68, 69}, {91, 92}, {100, 102}}, 1, 1, Cinema.NORMAL, false);
        for (int s = 0; s < 2; s++) {                                          // two steps up from the cutting into the rows
            int x = s == 0 ? 77 : 83;
            for (int v = 32; v <= 33; v++) {
                wv(n, x, 1, v, P.STAIR_1, s == 0 ? WE : E);
                wv(n, x, 2, v, P.AIR);
                wv(n, s == 0 ? x - 1 : x + 1, 2, v, P.AIR);
            }
        }
        open(n, 78, 82, -1, -1, 1, 4);
        // balcony and circle
        slab(12, 22);
        tier(n, 58, 102, 12, 22, q -> Math.min(5, q), 78, 82, new int[][]{{58, 60}, {68, 69}, {91, 92}, {100, 102}}, 1, 1, Cinema.NORMAL, true);
        open(n, 78, 82, -1, -1, 13, 16);
        slab(24, 13);
        tier(n, 58, 102, 24, 13, q -> Math.min(3, q), 78, 82, new int[][]{{58, 60}, {68, 69}, {91, 92}, {100, 102}}, 1, 1, Cinema.NORMAL, true);
        open(n, 78, 82, -1, -1, 25, 28);
        // boxes
        for (int f = 1; f <= 2; f++) {
            for (int b = 0; b < 3; b++) {
                box(f * FH, 24 + b * 6, false);
                box(f * FH, 24 + b * 6, true);
            }
        }
        // the arch and the stage
        for (int x = 58; x <= 102; x++) {
            for (int y = 1; y < 32; y++) {
                boolean hole = x >= 64 && x <= 96 && y <= 24 && !(y > 21 && (x < 66 || x > 94));
                boolean frame = x >= 62 && x <= 98 && y <= 26;
                if (!hole) {
                    wv(n, x, y, 42, frame ? y > 24 || x == 63 || x == 97 ? P.GILT : P.FLUTED : y % 6 == 0 ? P.TRIM_1 : P.WALL_1);
                }
            }
            for (int v = 42; v <= 49; v++) {
                if (v > 42 || x >= 64 && x <= 96) {
                    wv(n, x, 1, v, P.STAGE);
                    wv(n, x, 2, v, P.STAGE);
                }
            }
        }
        wv(n, 80, 27, 42, P.GILT);
        for (int x = 64; x <= 96; x++) {
            boolean leg = x <= 68 || x >= 92;
            for (int y = 3; y <= 24; y++) {
                if (leg && y < 23) {
                    wv(n, x, y, 44, y == 3 ? P.CURTAIN_HEM : P.CURTAIN, S);
                } else if (y >= 21 && y < 24 && !leg) {
                    wv(n, x, y, 44, y == 21 ? P.VALANCE : P.CURTAIN, S);
                } else if (y >= 23) {
                    wv(n, x, y, 44, P.CURTAIN, S);
                }
            }
        }
        for (int x = 66; x <= 94; x++) {
            for (int y = 4; y <= 20; y++) {
                wv(n, x, y, 47, P.SCREEN, S);
            }
        }
        wv(n, 80, 4, 47, P.FIG_LO, S);
        wv(n, 80, 5, 47, P.FIG_HI, S);
        for (int s = 0; s < 2; s++) {                                          // steps to the stage, stairs down behind it
            int x = s == 0 ? 64 : 95;
            for (int k = 0; k < 2; k++) {
                wv(n, x + k, 1, 41, P.STAIR_1, N);
                wv(n, x + k, 2, 42, P.STAIR_1, N);
                int bx = s == 0 ? 58 + k : 101 + k;
                wv(n, bx, 1, 49, P.AIR);
                wv(n, bx, 2, 49, P.AIR);
                wv(n, bx, 1, 48, P.CONCRETE_STAIR, S);
                wv(n, bx, 2, 48, P.AIR);
                wv(n, bx, 2, 47, P.CONCRETE_STAIR, S);
            }
            open(n, s == 0 ? 58 : 101, s == 0 ? 59 : 102, 50, 50, 1, 3);
        }
        wv(n, 72, 1, 40, P.ORGAN, S);
        wv(n, 73, 1, 40, P.STACKED, WE);
        // light
        for (int s = 0; s < 2; s++) {
            int x = s == 0 ? 58 : 102;
            for (int v = 4; v <= 40; v += 6) {
                for (int f = 0; f < 3; f++) {
                    int y = f * FH + 9;
                    hang(x, y, z(n, v), r.chance(0.85) ? P.FAN : P.FAN_OFF, s == 0 ? E : WE);
                }
            }
        }
        int cz = z(n, 28);
        for (int y = 34; y > 25; y--) {
            set(80, y, cz, P.CH_ROD);
        }
        for (int k = 0; k < 3; k++) {
            int y = 28 - k * 2;
            set(80, y, cz, P.CH_HUB);
            ring(80, y, cz, k == 0 ? 3 : k == 1 ? 5 : 2);
        }
        for (int x = 62; x <= 98; x += 9) {
            for (int v = 26; v <= 40; v += 7) {
                for (int y = 8; y <= 20; y += 12) {
                    if (gv(n, x, y, v) == P.AIR) {
                        wv(n, x, y, v, P.GLOW);
                    }
                }
            }
        }
        for (int x = 62; x <= 98; x += 9) {                                    // a little light under the overhangs
            for (int v = 5; v <= 19; v += 7) {
                for (int y = 9; y <= 21; y += 12) {
                    if (gv(n, x, y, v) == P.AIR) {
                        wv(n, x, y, v, P.GLOW);
                    }
                }
            }
        }
        for (int x = 58; x <= 102; x++) {
            for (int y = 7; y < 34; y++) {
                int o12 = y % FH;
                if (o12 >= 7 || o12 == 0) {
                    wall(x, y, z(n, -1), o12 == 0 || o12 == 11 ? P.GILT : P.WALL_1);
                }
            }
        }
        projector(n, 80, 18, true);
        projector(n, 72, 18, false);
        halls.add(new Hall(++count, 0, true, 58, 102, 50, 1, Cinema.FIGURE, 80));
        centred("1", 80, 6, z(n, -1) + 1, S);
        extras.add(new Extra(95, 7, z(n, 0), N, "box:cinema_lost_found", 0, 0));
        wv(n, 95, 7, 0, P.AIR);
        extras.add(new Extra(65, 18, z(n, 0), N, "box:cinema_lost_found", 0, 0));
        wv(n, 65, 18, 0, P.AIR);
    }

    private void slab(int y, int front) {
        for (int v = 0; v <= front; v++) {
            for (int x = 58; x <= 102; x++) {
                boolean lamp = v % 7 == 3 && Math.floorMod(x - 80, 8) == 0;
                wv(true, x, y - 1, v, v == front ? P.GILT : lamp ? P.LOBBY_LAMP : P.LOBBY_CEIL);
                wv(true, x, y, v, v == front ? P.GILT : P.CARPET_1);
            }
        }
    }

    private void box(int y, int v0, boolean e) {
        int wx = e ? 103 : 57, in = e ? WE : E;
        for (int a = 0; a < 3; a++) {
            int x = e ? 102 - a : 58 + a;
            for (int v = v0; v < v0 + 5; v++) {
                boolean end = v == v0 || v == v0 + 4;
                wv(true, x, y - 1, v, P.GILT);
                wv(true, x, y, v, a == 2 || end ? P.GILT : P.CARPET_1);
                if (a == 0 && end) {                                           // a bracket down the wall
                    wv(true, x, y - 2, v, P.GILT);
                }
                if (a == 2) {
                    wv(true, x, y + 1, v, P.BOX_FRONT, in);
                } else if (end) {
                    wv(true, x, y + 1, v, P.BOX_FRONT, v == v0 ? S : N);
                }
                if (end && a == 2) {
                    for (int k = 1; k <= 4; k++) {
                        wv(true, x, y + k, v, P.FLUTED);
                    }
                }
                wv(true, x, y + 5, v, P.GILT);
                if (a == 2 && !end) {
                    wv(true, x, y + 4, v, P.VALANCE, in);
                }
            }
        }
        int cx = e ? 101 : 59;
        wv(true, cx, y + 1, v0 + 1, P.ARMCHAIR, in);
        wv(true, cx, y + 1, v0 + 3, P.ARMCHAIR, in);
        doors.add(new int[]{wx, z(true, v0 + 2), wx, z(true, v0 + 2), y + 1, y + 3});
    }

    private void ring(int cx, int y, int cz, int rad) {
        for (int a = -rad; a <= rad; a++) {
            for (int b = -rad; b <= rad; b++) {
                double q = Math.hypot(a, b);
                if (Math.abs(q - rad) < 0.5) {
                    set(cx + a, y, cz + b, P.CH_RING);
                } else if (q < rad && q > 0 && (a == 0 || b == 0)) {
                    set(cx + a, y, cz + b, P.CH_ARM, a == 0 ? 1 : 0);
                }
            }
        }
    }

    // --- the wing of 1931 ------------------------------------------------------------------------------------------------------

    private void deco() {
        final boolean n = false;
        // the old palace: two floors, stalls and a balcony
        hall(n, 0, 20, 59, 50, 2, 6, 3, false);
        for (int v = 0; v <= 14; v++) {
            for (int x = 20; x <= 59; x++) {
                wv(n, x, 11, v, v == 14 ? P.GILT : v % 7 == 3 && x % 8 == 0 ? P.LOBBY_LAMP : P.CEIL_3);
                wv(n, x, 12, v, v == 14 ? P.GILT : P.CARPET_3);
            }
        }
        for (int v = 0; v <= 14; v++) {                                        // whatever the hall had put there
            for (int x = 20; x <= 59; x++) {
                for (int y = 13; y <= 22; y++) {
                    wv(n, x, y, v, P.AIR);
                }
            }
        }
        tier(n, 20, 59, 12, 14, q -> Math.min(3, q), 38, 41, new int[][]{{20, 21}, {58, 59}}, 3, 3, Cinema.NORMAL, true);
        open(n, 38, 41, -1, -1, 13, 15);
        for (int v = 3; v <= 11; v += 8) {
            hang(20, 18, z(n, v), P.FAN, E);
            hang(59, 18, z(n, v), P.FAN, WE);
        }
        for (int x = 26; x <= 54; x += 9) {
            for (int v = 18; v <= 40; v += 11) {
                if (gv(n, x, 12, v) == P.AIR) {
                    wv(n, x, 12, v, P.GLOW);
                }
            }
        }
        // a stair hall on each side of it
        decoStairs(7);
        decoStairs(61);
        for (int f = 0; f < 2; f++) {
            backroom(n, f, 7, 18, 16, 49);
            backroom(n, f, 61, 72, 16, 49);
        }
        // top floor: tea room, newsreel theatre, small hall
        tearoom();
        hall(n, 2, 28, 51, 44, 1, 6, 3, r.chance(0.5));
        hall(n, 2, 53, 72, 36, 1, 6, 3, r.chance(0.5));
    }

    private void decoStairs(int x0) {
        final boolean n = false;
        int x1 = x0 + 11;
        for (int v = -1; v <= 14; v++) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                boolean shell = v == 14 || x < x0 || x > x1;
                if (v < 0) {
                    continue;
                }
                for (int y = 1; y <= 22; y++) {
                    if (shell) {
                        wall(x, y, z(n, v), y == 1 || y == 13 ? P.TRIM_3 : y == 12 || y == 22 || v % 5 == 3 ? P.GILT : P.WALL_3);
                    } else {
                        wv(n, x, y, v, P.AIR);
                    }
                }
                if (!shell) {
                    wv(n, x, 0, v, (x + v) % 2 == 0 ? P.TERR_CREAM : P.TERR_DARK);
                    wv(n, x, 23, v, P.CEIL_3);
                }
            }
        }
        for (int x = x0; x <= x1; x++) {
            boolean a = x <= x0 + 3, b = x >= x1 - 3;
            for (int k = 0; k < 6; k++) {
                boolean cheek = x == x0 + 3 || x == x1 - 3;
                if (a) {
                    for (int y = 1; y <= k; y++) {
                        wv(n, x, y, 3 + k, P.STAIR_BODY);
                    }
                    wv(n, x, 1 + k, 3 + k, cheek ? P.STAIR_BODY : P.STAIR_3, S);
                    if (cheek) {
                        wv(n, x, 2 + k, 3 + k, P.GILT);
                    }
                }
                if (b) {
                    for (int y = 1; y <= 6 + k; y++) {
                        wv(n, x, y, 8 - k, P.STAIR_BODY);
                    }
                    wv(n, x, 7 + k, 8 - k, cheek ? P.STAIR_BODY : P.STAIR_3, N);
                    if (cheek) {
                        wv(n, x, 8 + k, 8 - k, P.GILT);
                    }
                }
            }
            for (int v = 9; v <= 13; v++) {                                    // half landing
                for (int y = 1; y <= 5; y++) {
                    wv(n, x, y, v, P.STAIR_BODY);
                }
                wv(n, x, 6, v, P.CARPET_3);
            }
            for (int v = 0; v <= 2; v++) {
                wv(n, x, 11, v, P.CEIL_3);
                wv(n, x, 12, v, P.CARPET_3);
            }
            if (!b) {
                wv(n, x, 13, 2, P.RAIL, S);
                if (x > x0 + 3) {
                    wv(n, x, 7, 9, P.RAIL, N);
                }
            }
        }
        wv(n, x0 + 5, 7, 13, P.ARMCHAIR, N);
        wv(n, x0 + 6, 7, 13, P.ASHTRAY, N);
        wv(n, x0 + 2, 7, 13, P.PLANT, N);
        for (int x : new int[]{x0 + 3, x0 + 8}) {
            wv(n, x, 10, 13, P.FAN, N);
            wv(n, x, 16, 13, P.FAN, N);
        }
        int motif = r.nextInt(6);
        extras.add(new Extra(x0 + 5, 9, z(n, 13), N, "poster", motif, 0));
        extras.add(new Extra(x0 + 5, 10, z(n, 13), N, "poster", motif, 1));
        wv(n, x0 + 5, 11, 1, P.LOBBY_LAMP);
        for (int y : new int[]{3, 18}) {
            wv(n, x0 + 5, y, 5, P.GLOW);
        }
        open(n, x0 + 3, x0 + 8, -1, -1, 1, 4);
        open(n, x0 + 3, x0 + 8, -1, -1, 13, 16);
        sign(x0 + 9, 3, z(n, -2), N, 1);
        sign(x0 + 9, 15, z(n, -2), N, 0);
    }

    private void tearoom() {
        final boolean n = false;
        int y = 24, x0 = 7, x1 = 26;
        for (int v = 0; v <= 25; v++) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                boolean shell = v == 25 || x < x0 || x > x1;
                for (int k = 1; k <= 7; k++) {
                    if (shell) {
                        wall(x, y + k, z(n, v), k == 1 ? P.TRIM_3 : k == 7 || v % 5 == 2 ? P.GILT : P.WALL_3);
                    } else {
                        wv(n, x, y + k, v, P.AIR);
                    }
                }
                if (!shell) {
                    wv(n, x, y, v, (x / 2 + v / 2) % 2 == 0 ? P.TERR_CREAM : P.TERR_DARK);
                    wv(n, x, y + 8, v, x % 6 == 4 && v % 6 == 3 ? r.chance(0.7) ? P.LOBBY_LAMP : P.LOBBY_LAMP_OFF : P.CEIL_3);
                }
            }
        }
        for (int v = 3; v <= 18; v += 5) {
            for (int x = x0 + 2; x <= x1 - 2; x += 5) {
                wv(n, x, y + 1, v, P.TEA_TABLE);
                for (int d = 0; d < 4; d++) {
                    set(x + DX[d], y + 1, z(n, v) + DZ[d], P.TEA_CHAIR, (d + 2) & 3);
                }
            }
        }
        for (int x = x0 + 2; x <= x1; x++) {                                   // the bar
            wv(n, x, y + 1, 22, P.BAR, N);
            if (x % 4 != 1) {
                wv(n, x, y + 1, 24, P.BOTTLES, N);
                wv(n, x, y + 2, 24, P.BOTTLES, N);
                wv(n, x, y + 3, 24, P.BOTTLES, N);
            }
        }
        for (int v = 5; v <= 20; v += 5) {
            hang(x0, y + 4, z(n, v), P.FAN, E);
            hang(x1, y + 4, z(n, v), P.FAN, WE);
        }
        open(n, x0 + 7, x0 + 12, -1, -1, y + 1, y + 4);
        centred("TEA ROOM", x0 + 9, y + 5, z(n, -2), N);
        backroom(n, 2, x0, x1, 27, 49);
        extras.add(new Extra(x1, y + 1, z(n, 24), N, "box:cinema_concessions", 0, 0));
        wv(n, x1, y + 1, 24, P.AIR);
        wv(n, x1, y + 2, 24, P.AIR);
        wv(n, x1, y + 3, 24, P.AIR);
    }

    // --- furniture of the public corridors ----------------------------------------------------------------------------------

    private void dress() {
        for (int f = 0; f < 3; f++) {
            int y = f * FH;
            for (int s = 0; s < 2; s++) {
                boolean n = s == 0;
                int o = out(n), c = (o + 2) & 3;
                for (int x = 8; x < 154; x++) {
                    // against the wall of the halls: posters, benches, bins; never in front of a doorway
                    boolean free = true;
                    for (int a = -2; a <= 2; a++) {
                        free &= solid(x + a, y + 2, z(n, -1)) && get(x + a, y + 1, z(n, -2)) == P.AIR;
                    }
                    if (free && x % 5 == 1) {
                        int m = r.nextInt(6);
                        extras.add(new Extra(x, y + 2, z(n, -2), c, "poster", m, 0));
                        extras.add(new Extra(x, y + 3, z(n, -2), c, "poster", m, 1));
                    } else if (free && x % 10 == 3) {
                        wv(n, x, y + 1, -2, P.BENCH, c);
                    } else if (free && x % 10 == 4) {
                        wv(n, x, y + 1, -2, r.chance(0.5) ? P.ASHTRAY : P.TRASH, c);
                    }
                    // the projection corridor: shelves along the lobby wall
                    if (get(x, y + 7, z(n, -6)) == P.AIR && Math.floorMod(x, 17) < 6) {
                        for (int k = 7; k <= 9; k++) {
                            wv(n, x, y + k, -6, P.FILM_SHELF, o);
                        }
                    } else if (x % 17 == 8 && r.chance(0.6)) {
                        wv(n, x, y + 7, -6, r.chance(0.5) ? P.STACKED : P.CANS, o);
                    } else if (x % 17 == 11) {
                        hang(x, y + 9, z(n, -6), P.RED_LAMP, o);
                    } else if (r.chance(0.03)) {
                        hang(x, y + 7, z(n, -3 - r.nextInt(3)), P.FILM_SPILL, r.nextInt(4));
                    }
                }
                // lobby side: posters and plants on the galleries
                int zl = n ? 64 : 96;
                for (int x = 6; x < 155; x++) {
                    boolean free = true;
                    for (int a = -1; a <= 1; a++) {
                        free &= solid(x + a, y + 2, n ? 63 : 97) && get(x + a, y + 1, zl) == P.AIR && get(x + a, y + 4, zl) == P.AIR;
                    }
                    if (!free) {
                        continue;
                    }
                    if (x % 6 == 2) {
                        int m = r.nextInt(6);
                        extras.add(new Extra(x, y + 2, zl, c, "poster", m, 0));
                        extras.add(new Extra(x, y + 3, zl, c, "poster", m, 1));
                    } else if (x % 12 == 5) {
                        set(x, y + 1, zl, r.chance(0.5) ? P.PLANT : P.TRASH, c);
                    } else if (x % 12 == 11) {
                        set(x, y + 1, zl, P.BENCH, c);
                    }
                }
            }
            if (f > 0) {
                int lo = 99, hi = 0;
                for (Hall h : halls) {
                    if (h.floor == f) {
                        lo = Math.min(lo, h.number);
                        hi = Math.max(hi, h.number);
                    }
                }
                centred("FLOOR " + (f + 1), 80, y + 7, 96, N);
            }
        }
        for (int k = 0; k < 40; k++) {
            int x = 40 + r.nextInt(80), z = 77 + r.nextInt(10);
            hang(x, 1, z, P.SPILL, 0);
        }
    }

    private boolean solid(int x, int y, int z) {
        P p = get(x, y, z);
        return p == P.PAPER || p == P.WALL_3 || p == P.GILT || p == P.DADO || p == P.TRIM_3;
    }

    public List<Extra> extras() {
        return extras;
    }

    /** Whether a body can be in this voxel. */
    static boolean passable(P p) {
        return switch (p) {
            case AIR, GLOW, DOOR_LO, DOOR_HI, SPILL, FILM_SPILL, UPLIGHT, UPLIGHT_OFF, FAN, FAN_OFF, AISLE, SPEAKER, EXIT, RED_LAMP, MIRROR, MENU, VALANCE -> true;
            default -> false;
        };
    }
}
