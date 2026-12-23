package de.officerooms.city;

import static de.officerooms.city.Canvas.AIR;
import static de.officerooms.city.Canvas.st;
import static de.officerooms.city.CityPlan.FH;
import static de.officerooms.city.CityPlan.G;

import de.officerooms.core.Hashing;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** 0.52.0: paints one cell (street strips and building block) of the Endless City into a chunk. */
class CityPainter {

    static final Direction N = Direction.NORTH, S = Direction.SOUTH, E = Direction.EAST, W = Direction.WEST;
    static final Direction[] DIRS = {E, S, W, N};

    final CityPlan plan;
    final Canvas c;
    final int cx;
    final int cz;
    /** World coordinates of the cell corner. */
    final int bx;
    final int bz;

    CityPainter(CityPlan plan, Canvas c, int cx, int cz) {
        this.plan = plan;
        this.c = c;
        this.cx = cx;
        this.cz = cz;
        this.bx = cx * CityPlan.CELL;
        this.bz = cz * CityPlan.CELL;
    }

    void paint() {
        c.fill(bx, 0, bz, bx + 63, 0, bz + 63, st("minecraft:bedrock"));
        c.fill(bx, 1, bz, bx + 63, G - 5, bz + 63, st("minecraft:deepslate"));
        c.fill(bx, G - 4, bz, bx + 63, G - 1, bz + 63, st("minecraft:dirt"));
        streets();
        if (plan.places) {
            CitySubway sub = new CitySubway(this);
            sub.canal();
            sub.subway();
        }
        c.fill(bx + 16, G, bz + 16, bx + 63, G, bz + 63, st("city_paving"));
        if (!c.touches(bx + 16, bz + 16, bx + 63, bz + 63)) {
            return;
        }
        block(plan.kind(cx, cz));
    }

    void block(CityPlan.Kind k) {
        Hashing.Rng r = plan.rng(20, cx, cz);
        switch (k) {
            case SUBURB -> suburb(r);
            case MID -> mid(r);
            case HIGH -> high(r);
            case PARK -> park(r);
            case TOWER -> new CityTower(this).paint();
            case HOTEL -> exit(r, "HOTEL", 1, 8, 3);
            case CINEMA -> exit(r, "CINEMA", 2, 3, 3);
            case MALL -> exit(r, "MALL", 3, 3, 0);
            case SHOPS -> new CityPlaces(this).shops();
            case SCHOOL -> new CityPlaces(this).school();
            case HOSPITAL -> new CityPlaces(this).hospital();
            case BASE -> new CityPlaces(this).base();
            case PLANT -> new CityPlaces(this).plant();
            case SKY -> new CityPlaces(this).sky();
            case OFFICES -> exit(r, "OFFICES", 4, 14, 1);
            default -> mid(r);
        }
    }

    // --- streets ----------------------------------------------------------------------------------------------------

    void streets() {
        for (int lz = 0; lz < 64; lz++) {
            for (int lx = 0; lx < 64; lx++) {
                if (!CityPlan.street(lx, lz) || !c.touches(bx + lx, bz + lz, bx + lx, bz + lz)) {
                    continue;
                }
                c.set(bx + lx, G, bz + lz, surface(lx, lz));
            }
        }
        double dens = plan.density(cx, cz);
        // lamps, traffic lights and the small things on the sidewalks
        for (int k = 0; k < 3; k++) {
            int at = 22 + k * 16;
            if (!plan.station(cx, cz) || k > 1) {
                lamp(bx + 1, bz + at, E, 100 + k);
            }
            lamp(bx + 14, bz + at + 8 - (k == 2 ? 2 : 0), W, 110 + k);
            lamp(bx + at, bz + 1, S, 120 + k);
            lamp(bx + at + 8 - (k == 2 ? 2 : 0), bz + 14, N, 130 + k);
        }
        if (dens > 0.22) {
            light(bx + 2, bz + 2, N, 0);
            light(bx + 13, bz + 13, S, 0);
            light(bx + 13, bz + 2, E, 2);
            light(bx + 2, bz + 13, W, 2);
        }
        for (int k = 0; k < 9; k++) {
            boolean alongX = plan.h(140 + k, cx, cz) < 0.5;
            boolean far = plan.h(150 + k, cx, cz) < 0.5;
            int at = 19 + k * 5 + (int) (plan.h(160 + k, cx, cz) * 3);
            if (at % 16 == 6 || at % 16 == 14 || at == 60 || at == 61) {
                at++;
            }
            int x = bx + (alongX ? at : far ? 14 : 1);
            int z = bz + (alongX ? (far ? 14 : 1) : at);
            if (plan.places && (plan.station(cx, cz) && !alongX && !far && at < 46 || alongX && plan.canal(cz))) {
                continue;                                                      // stairs to the subway, canal railings
            }
            Direction f = alongX ? (far ? N : S) : (far ? W : E);              // towards the road
            Direction b = f.getOpposite();
            double u = plan.h(170 + k, cx, cz);
            if (dens < 0.6 && plan.h(200 + k, cx, cz) < 0.45) {                // a street tree in its iron grate
                c.set(x, G, z, st("city_tree_grate"));
                tree(x, z, plan.rng(210 + k, cx, cz));
            } else if (plan.h(220 + k, cx, cz) < 0.4) {
                double q = plan.h(230 + k, cx, cz);
                if (q < 0.15) {
                    c.set(x, G + 1, z, st("city_phone_booth", b));
                    c.set(x, G + 2, z, st("city_phone_booth", b, "upper=true"));
                } else {
                    c.set(x, G + 1, z, st(q < 0.35 ? "city_letter_box" : q < 0.6 ? "city_news_box" : q < 0.8 ? "city_bike_rack" : "city_flower_tub", b));
                }
            } else if (u < 0.16) {
                c.set(x, G + 1, z, st("city_hydrant", f));
            } else if (u < 0.38) {
                c.set(x, G + 1, z, st("city_trash_can", f));
            } else if (u < 0.55) {
                c.set(x, G + 1, z, st("city_bench", b));
            } else if (u < 0.62) {
                c.set(x, G + 1, z, st("city_bus_stop", f));
                c.set(x, G + 2, z, st("city_bus_stop", f, "upper=true"));
            } else if (u < 0.78 && dens > 0.3) {
                c.set(x, G + 1, z, st("city_parking_meter", f));
            } else if (u < 0.86 && dens > 0.3) {
                c.set(x, G + 1, z, st("city_vending_machine", f));
                c.set(x, G + 2, z, st("city_vending_machine", f, "upper=true"));
            }
        }
    }

    BlockState surface(int lx, int lz) {
        boolean inX = lx < 16;
        boolean inZ = lz < 16;
        if (!CityPlan.road(lx, lz)) {
            for (Direction d : DIRS) {
                if (CityPlan.road(lx + d.getStepX(), lz + d.getStepZ())) {
                    return st("city_curb", d);
                }
            }
            return st("city_sidewalk");
        }
        double u = plan.h(180, bx + lx, bz + lz);
        if (inX != inZ) {
            int along = inX ? lz : lx;
            int across = inX ? lx : lz;
            if (along >= 17 && along <= 19 || along >= 60 && along <= 62) {
                return across % 2 == 1 ? st("city_crosswalk") : st("city_asphalt");
            }
            if (across == 7) {
                return st("city_road_line", inX ? E : S);
            }
            if (across == 8) {
                return st("city_road_line", inX ? W : N);
            }
            if (u < 0.004) {
                return st("city_manhole");
            }
        }
        return u < 0.05 ? st("city_asphalt_worn") : st("city_asphalt");
    }

    void lamp(int x, int z, Direction toRoad, int salt) {
        for (int y = 1; y <= 5; y++) {
            c.set(x, G + y, z, st("city_lamp_pole", toRoad));
        }
        c.set(x, G + 6, z, st(plan.h(salt, cx, cz) < 0.4 ? "city_lamp_head_lit" : "city_lamp_head", toRoad));
    }

    void light(int x, int z, Direction f, int lamp) {
        for (int y = 1; y <= 3; y++) {
            c.set(x, G + y, z, st("city_lamp_pole", f));
        }
        c.set(x, G + 4, z, st("city_traffic_light", f, "lamp=" + lamp));
    }

    // --- facades ----------------------------------------------------------------------------------------------------

    /** Look of a building: pattern 0 grid, 1 ribbon windows, 2 curtain wall, 3 brick with single windows, 4 vertical piers. */
    record Style(String wall, String accent, String base, int pattern) {
    }

    static final Style[] LOW = {
            new Style("city_brick_red", "city_limestone", "city_limestone", 3), new Style("city_brick_brown", "city_cornice", "city_concrete_brown", 3),
            new Style("city_concrete_light", "city_concrete_grey", "city_concrete_grey", 0), new Style("city_limestone", "city_cornice", "city_limestone", 0),
            new Style("city_brick_red", "city_brick_brown", "city_concrete_grey", 4), new Style("city_concrete_grey", "city_spandrel", "city_concrete_grey", 1),
            new Style("city_concrete_brown", "city_concrete_light", "city_concrete_brown", 1)};
    static final Style[] TALL = {
            new Style("city_steel", "city_spandrel", "city_limestone", 2), new Style("city_panel_white", "city_spandrel", "city_concrete_grey", 2),
            new Style("city_limestone", "city_spandrel", "city_limestone", 4), new Style("city_concrete_light", "city_concrete_grey", "city_concrete_grey", 0),
            new Style("city_panel_white", "city_panel_white", "city_steel", 1), new Style("city_concrete_brown", "city_spandrel", "city_concrete_brown", 4),
            new Style("city_concrete_grey", "city_spandrel", "city_concrete_grey", 1)};

    static Style pick(Style[] a, Hashing.Rng r) {
        return a[r.nextInt(a.length)];
    }

    /** Wall block at u along the wall (0..len-1), v above the ground slab (1 = first block you see). */
    BlockState wall(Style s, int u, int len, int v, int floors, boolean open) {
        BlockState glass = st(open ? "city_window" : "city_mirror");
        BlockState wall = st(s.wall);
        int row = Math.floorMod(v, FH);
        if (v > floors * FH) {
            return st(v == floors * FH + 1 ? s.accent : s.wall);                // parapet
        }
        if (u == 0 || u == len - 1) {
            return st(v < FH ? s.base : s.wall);
        }
        if (v < FH) {                                                         // ground floor: a base, shop windows, a sign band
            int m = Math.floorMod(u - len / 2, 5);
            return row == 1 || row == 4 || m == 0 ? st(s.base) : glass;
        }
        int off = u - (len - 1) / 2;
        switch (s.pattern) {
            case 0:
                return row >= 2 && row <= 3 && Math.floorMod(off, 3) != 0 ? glass : row == 0 ? st(s.accent) : wall;
            case 1:
                return row >= 2 && row <= 3 ? glass : row == 0 ? st(s.accent) : wall;
            case 2:
                return Math.floorMod(off, 6) == 0 ? wall : row == 0 ? st(s.accent) : glass;
            case 3:
                return row >= 2 && row <= 3 && (Math.floorMod(off, 4) == 1 || Math.floorMod(off, 4) == 2) ? glass
                        : row == 1 && (Math.floorMod(off, 4) == 1 || Math.floorMod(off, 4) == 2) ? st(s.accent) : wall;
            default:
                return Math.floorMod(off, 4) == 0 ? wall : row <= 1 ? st(s.accent) : glass;
        }
    }

    /** Some of the dead shop windows have their shutters down. */
    BlockState shut(BlockState b, int x, int z, int v, boolean open) {
        return !open && v < FH && b.is(CityBlocks.MIRROR.get()) && plan.h(191, Math.floorDiv(x, 7), Math.floorDiv(z, 7)) < 0.3 ? st("city_shutter") : b;
    }

    /** Walls, roof and roof clutter of a box building; y0 = its ground slab. */
    void shell(int x0, int z0, int x1, int z1, int y0, int floors, Style s, boolean open, Hashing.Rng r) {
        int top = floors * FH;
        if (c.touches(x0, z0, x1, z1)) {
            for (int v = 1; v <= top + 1; v++) {
                for (int x = x0; x <= x1; x++) {
                    if (c.touches(x, z0, x, z1)) {
                        BlockState b = wall(s, x - x0, x1 - x0 + 1, v, floors, open);
                        c.set(x, y0 + v, z0, shut(b, x, z0, v, open));
                        c.set(x, y0 + v, z1, shut(b, x, z1, v, open));
                    }
                }
                for (int z = z0 + 1; z < z1; z++) {
                    if (c.touches(x0, z, x1, z)) {
                        BlockState b = wall(s, z - z0, z1 - z0 + 1, v, floors, open);
                        c.set(x0, y0 + v, z, shut(b, x0, z, v, open));
                        c.set(x1, y0 + v, z, shut(b, x1, z, v, open));
                    }
                }
            }
            c.fill(x0 + 1, y0 + top, z0 + 1, x1 - 1, y0 + top, z1 - 1, st("city_roof"));
        }
        int n = 1 + r.nextInt(4);
        for (int k = 0; k < n; k++) {
            int x = x0 + 2 + r.nextInt(Math.max(1, x1 - x0 - 4));
            int z = z0 + 2 + r.nextInt(Math.max(1, z1 - z0 - 4));
            c.set(x, y0 + top + 1, z, st("city_ac_unit", DIRS[r.nextInt(4)]));
        }
        int hx = x0 + 3 + r.nextInt(Math.max(1, x1 - x0 - 8));
        int hz = z0 + 3 + r.nextInt(Math.max(1, z1 - z0 - 8));
        c.fill(hx, y0 + top + 1, hz, hx + 3, y0 + top + 3, hz + 3, st(s.wall));        // stair head
    }

    /** A sealed door (two leaves) in the middle of the wall that faces d. */
    int[] door(int x0, int z0, int x1, int z1, int y0, Direction d, boolean open) {
        int mx = (x0 + x1) / 2;
        int mz = (z0 + z1) / 2;
        for (int k = 0; k < 2; k++) {
            int x = d == E ? x1 : d == W ? x0 : mx + k;
            int z = d == S ? z1 : d == N ? z0 : mz + k;
            for (int y = 1; y <= 2; y++) {
                c.set(x, y0 + y, z, open ? AIR : st("city_sealed_door", d, "upper=" + (y == 2)));
            }
            if (open) {
                c.set(x, y0 + 3, z, st("city_window"));
            }
            c.set(x + d.getStepX(), y0 + 4, z + d.getStepZ(), st("city_awning", d));
        }
        return new int[]{d == E ? x1 : d == W ? x0 : mx, d == S ? z1 : d == N ? z0 : mz};
    }

    /** Street side of a lot at (x, z) inside the block: the nearest block edge. */
    Direction front(int x0, int z0, int x1, int z1, Hashing.Rng r) {
        boolean west = x0 + x1 < 2 * bx + 79;
        boolean north = z0 + z1 < 2 * bz + 79;
        return r.chance(0.5) ? (west ? W : E) : (north ? N : S);
    }

    void building(int x0, int z0, int x1, int z1, int floors, Style s, boolean open, Hashing.Rng r) {
        Direction d = front(x0, z0, x1, z1, r);
        Hashing.Rng in = plan.rng(40, x0, z0);
        shell(x0, z0, x1, z1, G, floors, s, open, r);
        door(x0, z0, x1, z1, G, d, open);
        if (floors < 16 && r.chance(0.75)) {
            storeSign(x0, z0, x1, z1, d, r.nextInt(CityBlocks.StoreSign.NAMES));
        }
        if (s.pattern == 3 && floors >= 3) {
            fireEscape(x0, z0, x1, z1, d.getClockWise(), floors);
        }
        if (plan.places && floors >= 2 && floors < 12 && plan.h(340, x0, z0) < 0.3) {
            billboard(x0, z0, x1, z1, d, G + floors * FH);
        }
        if (floors >= 4 && floors < 20 && r.chance(0.45)) {
            tank(x0 + 4 + r.nextInt(4), z1 - 8, G + floors * FH);
        }
        if (open && c.touches(x0, z0, x1, z1)) {
            new CityInterior(this, in).fill(x0 + 1, z0 + 1, x1 - 1, z1 - 1, G, floors, d);
        }
    }

    /** A lit sign above the awning. */
    void storeSign(int x0, int z0, int x1, int z1, Direction d, int name) {
        int mx = (x0 + x1) / 2;
        int mz = (z0 + z1) / 2;
        Direction right = d.getCounterClockWise();                             // the reader's right hand
        int x = d == E ? x1 + 1 : d == W ? x0 - 1 : mx;
        int z = d == S ? z1 + 1 : d == N ? z0 - 1 : mz;
        for (int k = 0; k < 3; k++) {
            c.set(x + right.getStepX() * (k - 1), G + 5, z + right.getStepZ() * (k - 1), st("city_store_sign", d, "name=" + name + ",part=" + k));
        }
    }

    /** Iron balconies with ladders up one side of a brick house; the lowest ladder hangs out of reach. */
    void fireEscape(int x0, int z0, int x1, int z1, Direction d, int floors) {
        int mx = (x0 + x1) / 2;
        int mz = (z0 + z1) / 2;
        int x = d == E ? x1 + 1 : d == W ? x0 - 1 : mx;
        int z = d == S ? z1 + 1 : d == N ? z0 - 1 : mz;
        for (int f = 1; f < floors; f++) {
            for (int k = 0; k < 4; k++) {
                int px = x + (d.getStepX() == 0 ? k : 0);
                int pz = z + (d.getStepX() == 0 ? 0 : k);
                boolean ladder = k == ((f & 1) == 0 ? 0 : 3);
                c.set(px, G + f * FH + 1, pz, st("city_fire_escape", d, "part=" + (ladder ? 1 : 0)));
                for (int v = 2; ladder && f < floors - 1 && v <= FH; v++) {
                    c.set(px, G + f * FH + v, pz, st("city_fire_escape", d, "part=2"));
                }
            }
        }
    }

    /** A wooden water tank on iron legs. */
    void tank(int x, int z, int roof) {
        for (int dx = 0; dx <= 3; dx += 3) {
            for (int dz = 0; dz <= 3; dz += 3) {
                c.fill(x + dx, roof + 1, z + dz, x + dx, roof + 2, z + dz, st("city_lamp_pole", N));
            }
        }
        for (int dx = 0; dx <= 3; dx++) {
            for (int dz = 0; dz <= 3; dz++) {
                boolean corner = (dx == 0 || dx == 3) && (dz == 0 || dz == 3);
                c.set(x + dx, roof + 3, z + dz, st("city_steel"));
                if (!corner) {
                    c.fill(x + dx, roof + 4, z + dz, x + dx, roof + 6, z + dz, st("city_water_tank"));
                    c.set(x + dx, roof + 7, z + dz, st("city_water_tank_roof", N));
                }
            }
        }
    }

    /** A billboard on iron legs at the street edge of a roof. What it shows changes when nobody looks (client). */
    void billboard(int x0, int z0, int x1, int z1, Direction d, int roof) {
        int x = d == E ? x1 - 2 : d == W ? x0 + 2 : (x0 + x1) / 2;
        int z = d == S ? z1 - 2 : d == N ? z0 + 2 : (z0 + z1) / 2;
        Direction right = d.getCounterClockWise();
        for (int k = -2; k <= 2; k += 2) {
            for (int y = 1; y <= 5; y++) {
                c.set(x + right.getStepX() * k - d.getStepX(), roof + y, z + right.getStepZ() * k - d.getStepZ(), st("city_lamp_pole", d));
            }
        }
        c.special(x, roof + 3, z, d, "billboard");
    }

    boolean open(Hashing.Rng r) {
        return r.chance(0.34);
    }

    // --- blocks -----------------------------------------------------------------------------------------------------

    void mid(Hashing.Rng r) {
        double d = plan.density(cx, cz);
        if (plan.places && plan.h(320, cx, cz) < 0.16) {                       // a building that stands in the four others
            int f = 3 + (int) (d * 9);
            Hashing.Rng q = plan.rng(321, cx, cz);
            shell(bx + 29, bz + 30, bx + 50, bz + 49, G + 2 * FH + 2, f + q.nextInt(4), pick(TALL, q), false, q);
        }
        for (int i = 0; i < 4; i++) {
            int x0 = bx + 17 + (i & 1) * 24;
            int z0 = bz + 17 + (i >> 1) * 24;
            int floors = 2 + (int) (d * 9) + r.nextInt(3);
            int w = 19 + r.nextInt(3);
            int dd = 19 + r.nextInt(3);
            int sx = (i & 1) == 0 ? x0 : x0 + 21 - w;                          // keep the street front, vary the alley
            int sz = (i >> 1) == 0 ? z0 : z0 + 21 - dd;
            building(sx, sz, sx + w, sz + dd, floors, pick(LOW, r), open(r), r);
        }
        alley(r);
    }

    void alley(Hashing.Rng r) {
        for (int k = 0; k < 4; k++) {
            int at = 18 + r.nextInt(44);
            boolean ax = r.chance(0.5);
            boolean bin = r.chance(0.5);
            Direction f = ax ? N : W;
            Direction right = f.getCounterClockWise();
            for (int q = 0; q < (bin ? 2 : 1); q++) {
                c.set(bx + (ax ? at : 40) + right.getStepX() * q, G + 1, bz + (ax ? 40 : at) + right.getStepZ() * q,
                        bin ? st("city_dumpster", f, "part=" + q) : st("parcel_stack", f));
            }
        }
    }

    void high(Hashing.Rng r) {
        double d = plan.density(cx, cz);
        int form = r.nextInt(3);
        if (form == 0) {                                                       // four towers
            for (int i = 0; i < 4; i++) {
                int x0 = bx + 18 + (i & 1) * 24;
                int z0 = bz + 18 + (i >> 1) * 24;
                building(x0, z0, x0 + 19, z0 + 19, (int) (6 + d * 22) + r.nextInt(12), pick(TALL, r), open(r), r);
            }
        } else if (form == 1) {                                                // one tower with setbacks on a plaza
            Style s = pick(TALL, r);
            boolean open = open(r);
            int f1 = 6 + r.nextInt(5);
            int f2 = (int) (d * 18) + r.nextInt(8);
            int f3 = 4 + r.nextInt(8);
            building(bx + 20, bz + 20, bx + 59, bz + 59, f1, s, open, r);
            shell(bx + 25, bz + 25, bx + 54, bz + 54, G + f1 * FH, f2, s, false, r);
            shell(bx + 31, bz + 31, bx + 48, bz + 48, G + (f1 + f2) * FH, f3, s, false, r);
            int top = G + (f1 + f2 + f3) * FH;
            for (int y = 1; y <= 9; y++) {
                c.set(bx + 40, top + y, bz + 40, st("city_lamp_pole", N));
            }
            c.set(bx + 40, top + 10, bz + 40, st("city_beacon", N));
        } else {                                                               // two slabs with a passage between
            for (int i = 0; i < 2; i++) {
                int z0 = bz + 18 + i * 24;
                building(bx + 18, z0, bx + 61, z0 + 19, (int) (5 + d * 18) + r.nextInt(12), pick(TALL, r), open(r), r);
            }
        }
    }

    void tree(int x, int z, Hashing.Rng r) {
        int h = 5 + r.nextInt(3);
        boolean birch = r.chance(0.3);
        BlockState leaf = st(birch ? "city_ginkgo_leaves" : "city_plane_leaves");
        for (int y = h - 2; y <= h + 1; y++) {
            int q = y <= h - 1 ? 2 : 1;
            for (int dx = -q; dx <= q; dx++) {
                for (int dz = -q; dz <= q; dz++) {
                    boolean corner = Math.abs(dx) == q && Math.abs(dz) == q;
                    if (!corner || y == h - 1 && r.chance(0.5)) {
                        c.set(x + dx, G + y, z + dz, leaf);
                    }
                }
            }
        }
        for (int y = 1; y <= h; y++) {
            c.set(x, G + y, z, st("city_plane_trunk"));
        }
    }

    void park(Hashing.Rng r) {
        c.fill(bx + 17, G, bz + 17, bx + 62, G, bz + 62, st("city_lawn"));
        c.fill(bx + 17, G, bz + 38, bx + 62, G, bz + 41, st("city_paving"));
        c.fill(bx + 38, G, bz + 17, bx + 41, G, bz + 62, st("city_paving"));
        // the fountain in the middle still runs; the water tastes faintly of almonds
        c.fill(bx + 35, G, bz + 35, bx + 44, G, bz + 44, st("city_paving"));
        for (int x = -3; x <= 4; x++) {
            for (int z = -3; z <= 4; z++) {
                double q = Math.hypot(x - 0.5, z - 0.5);
                if (q < 4.3) {
                    c.set(bx + 39 + x, G + 1, bz + 39 + z, q > 3.2 ? st("city_limestone") : st("minecraft:water"));
                }
            }
        }
        c.fill(bx + 39, G + 1, bz + 39, bx + 40, G + 2, bz + 40, st("city_limestone"));
        for (int k = 0; k < 14; k++) {
            int x = 20 + r.nextInt(40);
            int z = 20 + r.nextInt(40);
            if (Math.abs(x - 39.5) > 7 && Math.abs(z - 39.5) > 5 || Math.abs(z - 39.5) > 7 && Math.abs(x - 39.5) > 5) {
                tree(bx + x, bz + z, r);
            }
        }
        for (int k = 0; k < 8; k++) {
            int at = 20 + k * 5 + (k >= 4 ? 3 : 0);
            c.set(bx + at, G + 1, bz + 37, st("city_bench", N));
            c.set(bx + 42, G + 1, bz + at, st(k % 3 == 1 ? "city_trash_can" : "city_bench", E));
        }
        if (plan.places) {
            new CityPlaces(this).nowhere(plan.rng(330, cx, cz));
        }
    }

    // --- suburbs ----------------------------------------------------------------------------------------------------

    static final String[] SIDING = {"home_siding_white", "home_siding_blue", "home_siding_sage", "home_siding_beige"};

    void suburb(Hashing.Rng r) {
        c.fill(bx + 16, G, bz + 16, bx + 63, G, bz + 63, st("city_lawn"));
        boolean shop = r.chance(0.25);
        for (int i = 0; i < 6; i++) {
            int x0 = bx + 16 + (i % 3) * 16;
            boolean north = i < 3;
            if (shop && i < 1) {
                building(bx + 17, bz + 18, bx + 30, bz + 34, 2, pick(LOW, r), true, r);
                continue;
            }
            house(x0, north, r, plan.places && plan.h(300 + i, cx, cz) < 0.07 ? 13 + (int) (plan.h(310 + i, cx, cz) * 12) : 0);
        }
        // hedge between the back gardens
        for (int x = 17; x <= 62; x++) {
            if (r.chance(0.93)) {
                c.set(bx + x, G + 1, bz + 39, st("city_hedge"));
            }
        }
    }

    /** A two-storey house with a gable roof, a front yard, a path and a mailbox. */
    void house(int lotX, boolean north, Hashing.Rng r, int lift) {
        int g = G + lift;
        int w = 10 + r.nextInt(3);
        int x0 = lotX + 2 + r.nextInt(2);
        int x1 = x0 + w - 1;
        int z0 = north ? bz + 22 : bz + 48;
        int z1 = z0 + 9;
        int street = north ? bz + 16 : bz + 63;
        Direction f = north ? N : S;
        String side = SIDING[r.nextInt(4)];
        boolean open = open(r) && lift == 0;
        int dx = x0 + 3 + r.nextInt(w - 6);
        BlockState glass = open ? st("home_window") : st("city_mirror");
        long furn = r.nextLong();
        boolean tree = r.chance(0.7);
        int tx = lotX + 2 + r.nextInt(12);
        long treeSeed = r.nextLong();
        int zf = north ? z0 : z1;
        int o = f.getStepZ();
        if (lift == 0) {
            for (int z = Math.min(street, zf); z <= Math.max(street, zf); z++) {
                c.set(dx, G, z, st("city_paving"));
            }
            c.set(dx + 2, G + 1, street, st("home_mailbox", f, "part=0"));
            c.set(dx + 2, G + 2, street, st("home_mailbox", f, "part=1"));
        } else {                                                               // torn out of the ground, garden and all
            for (int k = 0; k <= 4; k++) {
                c.fill(x0 - 2 + k, g - k, z0 - 2 + k, x1 + 2 - k, g - k, z1 + 2 - k, st(k == 0 ? "city_lawn" : "minecraft:dirt"));
            }
        }
        c.fill(x0, g, z0, x1, g, z1, st("home_floorboards"));
        for (int v = 1; v <= 8; v++) {
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z += z1 - z0) {
                    boolean corner = x == x0 || x == x1;
                    boolean win = (v % 4 == 2 || v % 4 == 3) && (x - x0) % 3 != 0 && !corner && !(z == zf && v < 4 && Math.abs(x - dx) <= 1);
                    c.set(x, g + v, z, corner ? st("home_trim") : win ? glass : st(side));
                }
            }
            for (int z = z0 + 1; z < z1; z++) {
                boolean win = (v % 4 == 2 || v % 4 == 3) && (z - z0 == 3 || z - z0 == 6);
                c.set(x0, g + v, z, win ? glass : st(side));
                c.set(x1, g + v, z, win ? glass : st(side));
            }
        }
        c.fill(x0 + 1, g + 4, z0 + 1, x1 - 1, g + 4, z1 - 1, st("home_floorboards"));
        // roof: ridge along x
        for (int k = 0; k <= 5; k++) {
            BlockState sn = st("city_shingle_stairs", S);
            BlockState ss = st("city_shingle_stairs", N);
            c.fill(x0 - 1, g + 8 + k, z0 - 1 + k, x1 + 1, g + 8 + k, z0 - 1 + k, sn);
            c.fill(x0 - 1, g + 8 + k, z1 + 1 - k, x1 + 1, g + 8 + k, z1 + 1 - k, ss);
            if (k > 0) {
                c.fill(x0, g + 8 + k - 1, z0 + k, x0, g + 8 + k - 1, z1 - k, st(side));
                c.fill(x1, g + 8 + k - 1, z0 + k, x1, g + 8 + k - 1, z1 - k, st(side));
            }
        }
        c.fill(x0 + 1, g + 8, z0 + 1, x1 - 1, g + 8, z1 - 1, st("home_floorboards"));
        c.set(dx, g + 1, zf, open ? AIR : st("city_sealed_door", f));
        c.set(dx, g + 2, zf, open ? AIR : st("city_sealed_door", f, "upper=true"));
        c.set(dx + 1, g + 3, zf + o, st("home_porch_light", f, "part=" + (r.chance(0.2) ? 1 : 0)));
        c.set(dx, g + 1, zf + o, st("doormat", f));
        if (open) {
            new CityInterior(this, new Hashing.Rng(furn)).home(x0 + 1, z0 + 1, x1 - 1, z1 - 1, dx, zf, north);
        }
        if (tree && lift == 0) {
            tree(Math.min(tx, lotX + 13), north ? bz + 35 : bz + 43, new Hashing.Rng(treeSeed));
        }
    }

    // --- ways out ---------------------------------------------------------------------------------------------------

    /** A big building with its name over the entrance; behind the doors it is somewhere else entirely. */
    void exit(Hashing.Rng r, String name, int kind, int floors, int style) {
        Style s = new Style[]{new Style("city_panel_white", "city_steel", "city_limestone", 1), new Style("city_steel", "city_spandrel", "city_limestone", 2),
                new Style("city_concrete_light", "city_spandrel", "city_limestone", 0), new Style("city_limestone", "city_cornice", "city_limestone", 0)}[style];
        int x0 = bx + 19, x1 = bx + 60, z0 = bz + 22, z1 = bz + 60;
        shell(x0, z0, x1, z1, G, floors, s, false, r);
        int mx = bx + 40;
        // the entrance: a deep, unlit portal with the name above it
        c.fill(mx - 4, G + 1, z0, mx + 3, G + 4, z0 + 5, AIR);
        c.fill(mx - 5, G + 1, z0 + 1, mx - 5, G + 5, z0 + 6, st("city_limestone"));
        c.fill(mx + 4, G + 1, z0 + 1, mx + 4, G + 5, z0 + 6, st("city_limestone"));
        c.fill(mx - 4, G + 5, z0, mx + 3, G + 5, z0 + 6, st("city_limestone"));
        c.fill(mx - 4, G, z0 - 1, mx + 3, G, z0 + 6, st("city_terrazzo"));
        c.fill(mx - 4, G + 1, z0 + 6, mx + 3, G + 4, z0 + 6, st("city_passage", null, "kind=" + kind));
        c.fill(mx - 4, G + 1, z0 + 7, mx + 3, G + 5, z0 + 7, st("city_spandrel"));
        c.fill(mx - 5, G + 5, z0 - 3, mx + 4, G + 5, z0 - 1, st("city_steel"));       // canopy
        int n = name.length();
        for (int i = 0; i < n; i++) {
            char ch = name.charAt(i);
            // read from the street (north side): the first letter is on the reader's left, that is at the larger x
            c.set(mx + n / 2 - 1 - i + (n % 2), G + 5, z0 - 4, st("cinema_letter", N, "glyph=" + (ch - 'A')));
        }
        for (int k = 0; k < 2; k++) {
            c.set(mx - 6 + k * 11, G + 1, z0 - 2, st("meg_planter", N));
        }
    }
}
