package de.officerooms.city;

import static de.officerooms.city.Canvas.AIR;
import static de.officerooms.city.Canvas.st;
import static de.officerooms.city.CityPainter.DIRS;
import static de.officerooms.city.CityPainter.E;
import static de.officerooms.city.CityPainter.N;
import static de.officerooms.city.CityPainter.S;
import static de.officerooms.city.CityPainter.W;
import static de.officerooms.city.CityPlan.FH;
import static de.officerooms.city.CityPlan.G;

import de.officerooms.core.Hashing;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** 0.53.0: the places of Level 11: shopping street, school, hospital, M.E.G. Base Beta, power plant, the sidewalk into the sky. */
final class CityPlaces {

    private final CityPainter p;
    private final Canvas c;
    private final int x;
    private final int z;
    private final Hashing.Rng r;

    CityPlaces(CityPainter p) {
        this.p = p;
        this.c = p.c;
        this.x = p.bx;
        this.z = p.bz;
        this.r = p.plan.rng(500, p.cx, p.cz);
    }

    /** One room of a wing: floor f, side 0 north / 1 south, index i of n, inner box, first free y, direction to the corridor. */
    private interface Room {
        void at(int f, int side, int i, int n, int x0, int z0, int x1, int z1, int y, Direction toDoor);
    }

    /** A long building: a corridor along x with rooms on both sides, stairs at alternating ends, entrance in the north. */
    private void wing(int x0, int z0, int x1, int z1, int floors, CityPainter.Style s, String floor, String wall, double lights, Room fn) {
        p.shell(x0, z0, x1, z1, G, floors, s, true, r);
        int c0 = (z0 + z1) / 2 - 1;
        int c1 = c0 + 3;
        BlockState w = st(wall);
        int n = (x1 - x0 - 1) / 9;
        for (int f = 0; f < floors; f++) {
            int g = G + f * FH;
            c.fill(x0 + 1, g, z0 + 1, x1 - 1, g, z1 - 1, st(floor));
            c.fill(x0 + 1, g + 1, c0 - 1, x1 - 1, g + 4, c0 - 1, w);
            c.fill(x0 + 1, g + 1, c1 + 1, x1 - 1, g + 4, c1 + 1, w);
            for (int i = 0; i < n; i++) {
                int a = x0 + 1 + i * 9;
                int b = i == n - 1 ? x1 - 1 : a + 7;
                if (i < n - 1) {
                    c.fill(b + 1, g + 1, z0 + 1, b + 1, g + 4, c0 - 2, w);
                    c.fill(b + 1, g + 1, c1 + 2, b + 1, g + 4, z1 - 1, w);
                }
                int m = a + 4;
                c.fill(m, g + 1, c0 - 1, m, g + 2, c0 - 1, AIR);
                c.fill(m, g + 1, c1 + 1, m, g + 2, c1 + 1, AIR);
                if (r.chance(lights)) {
                    c.set(m, g + 4, c0 + 2, st("city_ceiling_lamp", N));
                }
                if (r.chance(lights * 0.6)) {
                    c.set(m, g + 4, (z0 + c0) / 2, st("city_ceiling_lamp", N));
                }
                if (r.chance(lights * 0.6)) {
                    c.set(m, g + 4, (z1 + c1) / 2 + 1, st("city_ceiling_lamp", N));
                }
                fn.at(f, 0, i, n, a, z0 + 1, b, c0 - 2, g + 1, S);
                fn.at(f, 1, i, n, a, c1 + 2, b, z1 - 1, g + 1, N);
            }
        }
        for (int f = 0; f + 1 < floors; f++) {
            int g = G + f * FH;
            boolean east = (f & 1) == 0;
            for (int i = 1; i <= FH; i++) {
                int q = east ? x1 - 9 + i : x0 + 14 - i;
                c.fill(q, g + 1, c0, q, g + i - 1, c0 + 1, i > 1 ? st("city_concrete_grey") : AIR);
                c.fill(q, g + i, c0, q, g + i, c0 + 1, st("city_stairs", east ? E : W));
                c.fill(q, g + i + 1, c0, q, g + FH + (i >= 2 ? 3 : -1), c0 + 1, AIR);
            }
        }
        // the entrance hall: the middle room on the north side, open to the corridor
        int a = x0 + 1 + n / 2 * 9;
        c.fill(a, G + 1, c0 - 1, a + 7, G + 4, c0 - 1, AIR);
        for (int k = 3; k <= 4; k++) {
            c.fill(a + k, G + 1, z0, a + k, G + 2, z0, AIR);
            c.set(a + k, G + 3, z0, st("city_window"));
            c.set(a + k, G + 4, z0 - 1, st("city_awning", N));
        }
    }

    private void f(int px, int py, int pz, String id, Direction front, String extra, BlockState fallback) {
        c.furn(px, py, pz, id, front, extra, fallback);
    }

    private void letters(String name, int mx, int y, int lz) {
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            if (ch != ' ') {
                c.set(mx + name.length() / 2 - i, y, lz, st("cinema_letter", N, "glyph=" + (ch - 'A')));
            }
        }
    }

    private void yard(String surface) {
        c.fill(x + 17, G, z + 17, x + 62, G, z + 62, st(surface));
    }

    // --- school -----------------------------------------------------------------------------------------------------

    void school() {
        yard("city_asphalt");
        for (int k = 0; k < 5; k++) {                                          // a faded court in the yard
            c.fill(x + 24 + k * 8, G, z + 18, x + 24 + k * 8, G, z + 22, st("city_crosswalk"));
        }
        c.fill(x + 24, G, z + 18, x + 56, G, z + 18, st("city_crosswalk"));
        CityPainter.Style s = new CityPainter.Style("city_brick_red", "city_limestone", "city_brick_brown", 1);
        int x0 = x + 19, z0 = z + 25, x1 = x + 60, z1 = z + 60;
        wing(x0, z0, x1, z1, 2, s, "city_linoleum", "city_inner_wall_green", 0.5, (fl, side, i, n, ax, az, bx, bz, y, door) -> {
            if (fl == 0 && side == 0 && i == n / 2) {
                c.set(ax, y, az + 3, st("notice_board", E));
                c.set(bx, y + 1, az + 3, st("wall_clock", W));
                c.special(bx, y, az + 6, W, "book:4");
                return;
            }
            if (fl == 0 && side == 1 && i == n - 1) {                          // canteen
                for (int q = az + 2; q <= bz - 1; q += 3) {
                    for (int k = ax + 1; k <= ax + 5; k += 4) {
                        c.set(k, y, q, st("mall_food_table", N));
                        c.set(k - 1, y, q, st("mall_food_chair", E));
                        c.set(k + 1, y, q, st("mall_food_chair", W));
                    }
                }
                return;
            }
            if (fl == 1 && side == 1 && i == 0) {                              // the science room
                for (int q = az + 2; q <= bz - 2; q += 3) {
                    for (int k = 0; k < 2; k++) {
                        c.set(ax + 2 + k * 3, y, q, st("lab_bench", N));
                        c.set(ax + 2 + k * 3, y + 1, q, st(r.chance(0.5) ? "microscope" : "specimen_jar", N));
                        f(ax + 2 + k * 3, y, q + 1, "gray_stool", N, null, null);
                    }
                }
                c.set(ax, y, bz, st("lab_cabinet", N));
                c.special(ax + 1, y, bz, N, "chest:city_home");
                return;
            }
            // a classroom: the board on the window side wall, desks in rows, all chairs pulled out
            int mz = (az + bz) / 2;
            for (int k = 0; k < 3; k++) {
                c.set(ax, y + 1, mz + 1 - k, st("city_chalkboard", E, "part=" + k));
            }
            c.set(ax, y + 3, mz, st("wall_clock", E));
            f(ax + 1, y, mz - 2, "oak_desk", E, null, st("home_desk", E));
            for (int k = ax + 3; k <= bx - 1; k += 2) {
                for (int q = az + 1; q <= bz - 1; q += 2) {
                    if (k == ax + 4 || Math.abs(q - (door == S ? bz : az)) < 2 && Math.abs(k - ax - 4) < 2) {
                        continue;
                    }
                    f(k, y, q, "oak_table", W, null, st("home_dining_table", W));
                    f(k + 1, y, q, "oak_chair", W, null, st("home_dining_chair", W));
                }
            }
            if (r.chance(0.3)) {
                c.special(bx, y, door == S ? az : bz, W, "chest:city_home");
            }
        });
        int c0 = (z0 + z1) / 2 - 1;
        for (int fl = 0; fl < 2; fl++) {                                       // lockers along the corridor
            for (int k = x0 + 11; k <= x1 - 11; k++) {
                int m = (k - x0 - 1) % 9;
                boolean hall = fl == 0 && k >= x0 + 18 && k <= x0 + 28;
                if (m != 4 && m != 3 && m != 5) {
                    for (int v = 0; v < 2; v++) {
                        if (!hall) {
                            c.set(k, G + fl * FH + 1 + v, c0, st("city_locker", S, "upper=" + (v == 1)));
                        }
                        c.set(k, G + fl * FH + 1 + v, c0 + 3, st("city_locker", N, "upper=" + (v == 1)));
                    }
                }
            }
        }
        letters("SCHOOL", x + 41, G + 6, z0 - 1);
    }

    // --- hospital ---------------------------------------------------------------------------------------------------

    void hospital() {
        yard("city_paving");
        CityPainter.Style s = new CityPainter.Style("city_panel_white", "city_panel_white", "city_concrete_light", 1);
        int x0 = x + 19, z0 = z + 24, x1 = x + 60, z1 = z + 59;
        wing(x0, z0, x1, z1, 5, s, "city_linoleum", "city_inner_wall_green", 0.35, (fl, side, i, n, ax, az, bx, bz, y, door) -> {
            int far = door == S ? az : bz;
            Direction in = door;
            if (fl == 0) {
                if (side == 0 && i == n / 2) {
                    for (int k = 0; k < 3; k++) {
                        c.set(ax, y, az + 5 + k, st("reception_desk", E));
                    }
                    c.set(bx, y + 1, az + 4, st("wall_clock", W));
                    c.set(ax + 1, y, az + 3, st("city_wheelchair", S));
                } else {                                                       // waiting rooms
                    for (int k = ax; k <= bx; k += 1) {
                        if (Math.abs(k - ax - 4) > 1) {
                            c.set(k, y, far, st("waiting_chair", in));
                        }
                    }
                    for (int q = az + 3; q <= bz - 3; q += 3) {
                        c.set(ax, y, q, st("waiting_chair", E));
                        c.set(bx, y, q, st("waiting_chair", W));
                    }
                    c.set(ax + 3, y, (az + bz) / 2, st("magazine_stack", N));
                }
                return;
            }
            if (fl == 4 && i == n - 1 && side == 1 || fl == 3 && i == 1 && side == 0) { // operating theatre
                int mx = (ax + bx) / 2, mz = (az + bz) / 2;
                c.set(mx, y, mz, st("city_hospital_bed", S, "part=0"));
                c.set(mx, y, mz + 1, st("city_hospital_bed", S, "part=1"));
                c.set(mx, y + 3, mz, st("city_surgery_lamp", N));
                c.set(mx - 1, y, mz - 1, st("city_iv_stand", N));
                c.set(mx + 2, y, mz, st("lab_bench", W));
                c.set(ax, y, mz, st("lab_cabinet", E));
                c.special(ax, y, mz + 1, E, "chest:city_medic");
                if (fl == 4) {
                    c.special(ax, y, mz + 3, E, "book:5");
                }
                return;
            }
            if (side == 1 && r.chance(0.5)) {                                  // a bed left in the corridor
                c.set(ax + 1, y, az - 2, st("city_hospital_bed", E, "part=0"));
                c.set(ax + 2, y, az - 2, st("city_hospital_bed", E, "part=1"));
            }
            for (int k = 0; k < 2; k++) {                                      // wards: beds along both walls, curtains between
                int bw = k == 0 ? ax : bx;
                Direction d = k == 0 ? E : W;
                for (int q = az + 1; q <= bz - 1; q += 4) {
                    c.set(bw, y, q, st("city_hospital_bed", d, "part=0"));
                    c.set(bw + d.getStepX(), y, q, st("city_hospital_bed", d, "part=1"));
                    if (r.chance(0.5)) {
                        c.set(bw, y, q + 1, st("city_iv_stand", d));
                    }
                    if (q + 2 <= bz) {
                        for (int v = 0; v < 2 && r.chance(0.8); v++) {
                            c.set(bw, y + v, q + 2, st("city_curtain", N));
                            c.set(bw + d.getStepX(), y + v, q + 2, st("city_curtain", N));
                        }
                    }
                }
            }
            if (r.chance(0.3)) {
                c.set((ax + bx) / 2, y, (az + bz) / 2, st("city_wheelchair", DIRS[r.nextInt(4)]));
            }
        });
        letters("HOSPITAL", x + 41, G + 6, z0 - 1);
        c.fill(x + 34, G + 5 * FH + 1, z + 38, x + 34, G + 5 * FH + 5, z + 38, st("city_panel_white"));
        // the red cross on the roof edge
        for (int k = -2; k <= 2; k++) {
            c.set(x + 40 + k, G + 5 * FH + 5, z0, st("city_red_panel"));
            c.set(x + 40, G + 5 * FH + 5 + k, z0, st("city_red_panel"));
        }
    }

    // --- M.E.G. Base Beta -------------------------------------------------------------------------------------------

    void base() {
        yard("city_asphalt_worn");
        CityPainter.Style s = new CityPainter.Style("city_concrete_grey", "city_spandrel", "city_concrete_grey", 1);
        int x0 = x + 19, z0 = z + 26, x1 = x + 60, z1 = z + 55;
        for (int k = x + 18; k <= x + 61; k += 2) {                            // a line of bollards and crates towards the street
            if (Math.abs(k - x - 41) > 4) {
                c.set(k, G + 1, z + 19, st(r.chance(0.6) ? "city_bollard" : "parcel_stack", N));
            }
        }
        wing(x0, z0, x1, z1, 2, s, "outpost_floor", "city_inner_wall", 0.3, (fl, side, i, n, ax, az, bx, bz, y, door) -> {
            int mz = (az + bz) / 2;
            int mx = (ax + bx) / 2;
            int far = door == S ? az : bz;
            if (fl == 0 && side == 0 && i == n / 2) {
                c.set(ax, y + 1, mz, st("meg_logo", E));
                c.set(bx, y, mz, st("meg_reception_counter", W));
                c.set(bx, y, mz + 1, st("meg_reception_counter", W));
                c.special(bx - 2, y, mz + 2, W, "book:6");
            } else if (fl == 0 && side == 0) {                                 // dormitories: beds made, all of them
                for (int q = az + 1; q <= bz - 2; q += 3) {
                    f(ax, y, q, "gray_stool", E, null, null);
                    c.set(ax, y, q + 1, st("home_bed", E, "part=0"));
                    c.set(ax + 1, y, q + 1, st("home_bed", E, "part=1"));
                    c.set(bx, y, q + 1, st("home_bed", W, "part=0"));
                    c.set(bx - 1, y, q + 1, st("home_bed", W, "part=1"));
                    c.set(bx, y, q, st("city_filing_cabinet", W));
                }
            } else if (fl == 0 && i == 0) {                                    // the mess: the table is still laid
                for (int k = 0; k < 4; k++) {
                    f(ax + 2 + k, y, mz, "dark_oak_table", N, k == 0 ? "east=true" : k == 3 ? "west=true" : "east=true,west=true", st("home_dining_table", N));
                    f(ax + 2 + k, y + 1, mz, "plate", N, null, st("office_mug", N));
                    f(ax + 2 + k, y, mz - 1, "dark_oak_chair", S, null, st("home_dining_chair", S));
                    f(ax + 2 + k, y, mz + 1, "dark_oak_chair", N, null, st("home_dining_chair", N));
                }
            } else if (fl == 0 && i == n - 1) {                                // stores
                for (int k = ax; k <= bx; k += 2) {
                    c.special(k, y, far, door, k == ax + 2 ? "chest:city_base" : "chest:city_shop");
                    c.set(k + 1 <= bx ? k + 1 : k, y, far - door.getStepZ() * -1, st("parcel_stack", door));
                }
            } else if (fl == 1 && side == 0 && i == n / 2) {                   // the radio room: it still answers
                for (int k = ax + 1; k <= bx - 1; k++) {
                    c.set(k, y, far, st("control_console", door));
                    if (k % 2 == 0) {
                        c.set(k, y + 1, far, st("outpost_monitor", door));
                    }
                }
                c.set(mx, y, mz, st("office_desk", door));
                c.set(mx, y + 1, mz, st("city_radio", door));
                f(mx, y, mz + door.getStepZ(), "gray_stool", door, null, st("office_chair_black", door));
                c.special(mx + 2, y, mz, door, "book:7");
            } else if (fl == 1 && side == 1 && i == n / 2) {                   // the map room
                for (int k = 0; k < 6; k++) {
                    c.set(ax + 1 + k, y + 1, far, st("meg_map_wall", door, "tile=" + (door == N ? 5 - k : k)));
                    c.set(ax + 1 + k, y, far, st("meg_map_wall", door, "tile=" + (6 + (door == N ? 5 - k : k))));
                }
                for (int k = 0; k < 3; k++) {
                    f(mx - 1 + k, y, mz, "dark_oak_table", N, k == 0 ? "east=true" : k == 2 ? "west=true" : "east=true,west=true", st("home_dining_table", N));
                    c.set(mx - 1 + k, y + 1, mz, st("office_papers", DIRS[r.nextInt(4)]));
                }
            } else {                                                           // offices and archive
                for (int q = az; q <= bz; q++) {
                    if (r.chance(0.6)) {
                        c.set(bx, y, q, st("city_filing_cabinet", W));
                    }
                }
                c.set(ax + 1, y, mz, st("office_desk", E));
                c.set(ax + 1, y + 1, mz, st("office_computer", E));
                c.set(ax + 2, y, mz, st("office_chair_black", W));
                c.set(ax, y + 1, mz + 2, st("notice_board", E));
            }
        });
        c.special(x + 38, G + 2, z0 - 1, N, "sign:M.E.G.|BASE BETA|Level 11|");
    }

    // --- shopping street --------------------------------------------------------------------------------------------

    void shops() {
        yard("city_paving");
        for (int side = 0; side < 2; side++) {
            int x0 = x + (side == 0 ? 17 : 45), x1 = x0 + 17;
            Direction d = side == 0 ? E : W;
            CityPainter.Style s = side == 0 ? CityPainter.LOW[0] : CityPainter.LOW[3];
            p.shell(x0, z + 17, x1, z + 62, G, 3, s, false, r);
            int fx = d == E ? x1 : x0;
            for (int i = 0; i < 5; i++) {
                int z0 = z + 18 + i * 9, z1 = z0 + 7;
                int name = (side * 5 + i + (int) (p.plan.h(510, p.cx, p.cz) * 10)) % 10;
                c.fill(x0 + 1, G, z0, x1 - 1, G, z1, st(name == 3 || name == 7 ? "city_linoleum" : name == 2 || name == 6 ? "home_floorboards" : "city_terrazzo"));
                c.fill(x0 + 1, G + 5, z0, x1 - 1, G + 5, z1, st("city_panel_white"));
                if (i < 4) {
                    c.fill(x0 + 1, G + 1, z1 + 1, x1 - 1, G + 5, z1 + 1, st("city_inner_wall"));
                    c.fill(fx, G + 1, z1 + 1, fx, G + 4, z1 + 1, st("city_limestone"));
                }
                for (int q = z0; q <= z1; q++) {
                    boolean door = q == z0 + 3 || q == z0 + 4;
                    c.set(fx, G + 1, q, door ? AIR : st("city_limestone"));
                    c.set(fx, G + 2, q, door ? AIR : st("city_window"));
                    c.set(fx, G + 3, q, st("city_window"));
                    c.set(fx + d.getStepX(), G + 4, q, st("city_awning", d));
                }
                Direction right = d.getCounterClockWise();
                for (int k = 0; k < 3; k++) {
                    c.set(fx + d.getStepX(), G + 5, z0 + 4 + right.getStepZ() * (k - 1), st("city_store_sign", d, "name=" + name + ",part=" + k));
                }
                for (int k = 0; k < 3; k++) {
                    if (r.chance(0.7)) {
                        c.set(x0 + 4 + k * 5, G + 4, z0 + 4, st("city_ceiling_lamp", N));
                    }
                }
                shop(name, x0 + 1, z0, x1 - 1, z1, d);
            }
        }
        for (int k = 0; k < 6; k++) {                                          // benches, tubs and lamps down the middle
            c.set(x + 39, G + 1, z + 20 + k * 8, st(k % 2 == 0 ? "city_flower_tub" : "city_bench", W));
            c.set(x + 40, G + 1, z + 20 + k * 8, st(k % 2 == 0 ? "city_flower_tub" : "city_bench", E));
            if (k < 5) {
                p.lamp(x + 39, z + 24 + k * 8, E, 520 + k);
            }
        }
    }

    /** Back wall is away from d; the till stands near the door. */
    private void shop(int name, int x0, int z0, int x1, int z1, Direction d) {
        int back = d == E ? x0 : x1;
        int s = d.getStepX();
        int y = G + 1;
        c.set(d == E ? x1 - 2 : x0 + 2, y, z0, st("mall_register", S));
        switch (name) {
            case 1 -> {                                                        // coffee
                for (int q = z0 + 1; q <= z1 - 1; q++) {
                    c.set(back + s * 3, y, q, st("mall_food_counter", d));
                }
                c.set(back, y + 1, z0 + 3, st("mall_menu_board", d));
                c.set(back + s * 3, y + 1, z0 + 2, st("meg_coffee_machine", d));
                for (int k = 0; k < 3; k++) {
                    c.set(back + s * (6 + k * 3), y, z1 - 1, st("mall_food_table", N));
                    c.set(back + s * (7 + k * 3), y, z1 - 1, st("mall_food_chair", d.getOpposite()));
                }
            }
            case 2, 6 -> {                                                     // books, records
                for (int k = 0; k <= 12; k += 1) {
                    if (k % 4 != 3) {
                        c.fill(back + s * k, y, z1, back + s * k, y + 1, z1, name == 2 ? st("meg_bookshelf") : st("mall_shelf", N));
                    }
                }
                for (int k = 2; k <= 8; k += 3) {
                    f(back + s * k, y, z0 + 3, "dark_oak_table", N, null, st("mall_counter", N));
                    c.set(back + s * k, y + 1, z0 + 3, st("magazine_stack", N));
                }
                if (name == 6) {
                    c.set(back, y, z0 + 2, st("arcade_cabinet", d));
                }
            }
            case 3 -> {                                                        // laundry
                for (int k = 0; k <= 11; k++) {
                    c.set(back + s * k, y, z1, st("ship_washer", N));
                    if (k % 3 == 1) {
                        c.set(back + s * k, y, z0 + 3, st("city_bench", S));
                    }
                }
            }
            case 7 -> {                                                        // barber
                for (int k = 1; k <= 10; k += 3) {
                    c.set(back + s * k, y, z1 - 2, st("mall_salon_chair", S));
                    c.set(back + s * k, y + 1, z1, st("mall_mirror", N));
                }
                c.set(back, y, z0 + 2, st("waiting_chair", d));
                c.set(back, y, z0 + 3, st("waiting_chair", d));
            }
            case 5, 0 -> {                                                     // bakery, deli
                for (int q = z0 + 1; q <= z1 - 1; q++) {
                    c.set(back + s * 3, y, q, st("cinema_candy_case", d));
                }
                c.set(back, y + 1, z0 + 4, st("mall_menu_board", d));
                rfRow(back, y, z0 + 1, z1 - 1, d);
            }
            case 9 -> {                                                        // the same store, again
                for (int k = 2; k <= 11; k += 3) {
                    c.set(back + s * k, y, z0 + 4, st("mall_register", S));
                }
            }
            default -> {                                                       // pharmacy, store
                for (int k = 2; k <= 10; k += 3) {
                    for (int q = z0 + 1; q <= z1 - 1; q++) {
                        if (q != z0 + 3 && q != z0 + 4) {
                            c.set(back + s * k, y, q, st("mall_shelf", d));
                        }
                    }
                }
            }
        }
        if (r.chance(0.5)) {
            c.special(back, y, z0, d, "chest:" + (name == 4 ? "city_medic" : "city_shop"));
        }
    }

    private void rfRow(int px, int y, int z0, int z1, Direction d) {
        for (int q = z0; q <= z1; q++) {
            f(px, y, q, q == z0 ? "dark_stove" : "birch_kitchen_drawer", d, null, st("home_counter", d));
        }
    }

    // --- power plant ------------------------------------------------------------------------------------------------

    void plant() {
        yard("city_concrete_grey");
        for (int k = 17; k <= 62; k++) {                                       // the fence, open at the gate
            if (Math.abs(k - 39) > 2) {
                c.set(x + k, G + 1, z + 17, st("city_fence", N));
                c.set(x + k, G + 2, z + 17, st("city_fence", N));
            }
        }
        c.set(x + 35, G + 1, z + 18, st("city_radiation_sign", N));
        c.set(x + 43, G + 1, z + 18, st("city_radiation_sign", N));
        tower(x + 28, z + 29);
        tower(x + 51, z + 29);
        CityPainter.Style s = new CityPainter.Style("city_concrete_light", "city_concrete_grey", "city_concrete_grey", 0);
        int x0 = x + 18, z0 = z + 42, x1 = x + 61, z1 = z + 62;
        p.shell(x0, z0, x1, z1, G, 4, s, false, r);
        c.fill(x0 + 1, G, z0 + 1, x1 - 1, G, z1 - 1, st("industrial_floor"));
        c.fill(x + 38, G + 1, z0, x + 40, G + 3, z0, AIR);
        // the reactor: a round pit with the dead core
        int rx = x + 47, rz = z + 52;
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                double q = Math.hypot(dx, dz);
                if (q < 6.3) {
                    c.fill(rx + dx, G - 5, rz + dz, rx + dx, G, rz + dz, q > 5.2 ? st("generator_casing") : AIR);
                    c.set(rx + dx, G - 6, rz + dz, st("generator_casing"));
                    if (q > 5.2) {
                        c.set(rx + dx, G, rz + dz, st("hazard_floor"));
                    } else {
                        c.fill(rx + dx, G - 5, rz + dz, rx + dx, G - 3, rz + dz, st("minecraft:water"));
                    }
                    if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
                        c.fill(rx + dx, G - 5, rz + dz, rx + dx, G - 2 + (dx + dz & 1), rz + dz, st((dx + dz & 1) == 0 ? "generator_core_dead" : "city_control_rod"));
                    }
                }
            }
        }
        for (int k = 0; k < 9; k++) {
            c.fill(rx - 4 + k, G + 12, z0 + 1, rx - 4 + k, G + 12, z0 + 1, st("pipe", null, "axis=z"));
        }
        for (int q = z0 + 1; q < z1; q++) {
            c.set(x0 + 3, G + 14, q, st("pipe", null, "axis=z"));
            c.set(x0 + 5, G + 14, q, st("pipe", null, "axis=z"));
        }
        for (int k = 0; k < 6; k++) {
            c.set(x + 24 + k * 6, G + 3, z1 - 1, st("warning_light"));
        }
        // the control room in the west, behind a level 3 door
        c.fill(x0 + 1, G + 1, z + 54, x0 + 16, G + 5, z + 54, st("industrial_wall"));
        c.fill(x0 + 16, G + 1, z + 54, x0 + 16, G + 5, z1 - 1, st("industrial_wall"));
        c.fill(x0 + 1, G + 5, z + 55, x0 + 15, G + 5, z1 - 1, st("industrial_wall"));
        c.fill(x0 + 5, G + 2, z + 54, x0 + 13, G + 3, z + 54, st("city_window"));
        c.fill(x0 + 3, G + 1, z + 54, x0 + 3, G + 2, z + 54, AIR);
        c.special(x0 + 3, G + 1, z + 54, N, "door3");
        for (int k = 6; k <= 13; k++) {
            c.set(x0 + k, G + 1, z + 56, st("control_console", S));
            c.set(x0 + k, G + 2, z1 - 1, st(k % 2 == 0 ? "control_panel" : "outpost_monitor", N));
        }
        c.set(x0 + 8, G + 1, z + 58, st("office_chair_black", N));
        c.set(x0 + 8, G + 4, z + 58, st("city_ceiling_lamp", N));
        c.special(x0 + 15, G + 1, z + 57, W, "chest:city_plant");
        c.special(x0 + 15, G + 1, z + 59, W, "book:8");
    }

    /** A cooling tower: a shell that narrows and widens again. */
    private void tower(int tx, int tz) {
        for (int y = 1; y <= 46; y++) {
            double t = (y - 32) / 32.0;
            double rad = 7.6 + 3.6 * t * t;
            if (!c.touches(tx - 12, tz - 12, tx + 12, tz + 12)) {
                return;
            }
            for (int dx = -12; dx <= 12; dx++) {
                for (int dz = -12; dz <= 12; dz++) {
                    double q = Math.hypot(dx, dz);
                    if (q <= rad && q > rad - 1.3) {
                        c.set(tx + dx, G + y, tz + dz, y <= 3 && (dx + dz & 3) != 0 ? AIR : st(y > 43 ? "city_brick_red" : "city_concrete_light"));
                    }
                }
            }
        }
    }

    // --- things that should not be there ------------------------------------------------------------------------------

    /** A sidewalk that leaves the street and climbs around the block until it ends in the haze. */
    void sky() {
        yard("city_paving");
        int y = 0;
        BlockState slab = st("city_sidewalk");
        for (int leg = 0; leg < 4; leg++) {
            Direction d = new Direction[]{S, E, N, W}[leg];
            int sx = new int[]{19, 22, 60, 57}[leg], sz = new int[]{18, 60, 57, 19}[leg];
            for (int k = 0; k < 40; k++) {
                int px = x + sx + d.getStepX() * k, pz = z + sz + d.getStepZ() * k;
                boolean step = k % 2 == 1 && k < 37;
                Direction side = d.getClockWise();
                for (int w = -1; w <= 1; w++) {
                    int qx = px + side.getStepX() * w, qz = pz + side.getStepZ() * w;
                    c.set(qx, G + y + (step ? 1 : 0), qz, step ? st("city_sidewalk_stairs", d) : slab);
                    if (step) {
                        c.set(qx, G + y, qz, slab);
                    }
                }
                if (step) {
                    y++;
                }
                if (k % 12 == 6) {
                    int lx = px + side.getStepX() * 2, lz = pz + side.getStepZ() * 2;
                    c.set(lx, G + y, lz, slab);
                    for (int v = 1; v <= 4; v++) {
                        c.set(lx, G + y + v, lz, st("city_lamp_pole", side.getOpposite()));
                    }
                    c.set(lx, G + y + 5, lz, st(leg == 3 ? "city_lamp_head_lit" : "city_lamp_head", side.getOpposite()));
                }
            }
            if (leg < 3) {                                                     // the corner landing
                int[][] land = {{18, 58}, {58, 58}, {58, 18}};
                c.fill(x + land[leg][0], G + y, z + land[leg][1], x + land[leg][0] + 3, G + y, z + land[leg][1] + 3, slab);
            }
        }
        // the end: a bench, a door frame, nothing behind it
        c.set(x + 20, G + y + 1, z + 18, st("city_bench", N));
        c.set(x + 19, G + y + 1, z + 19, st("city_sealed_door", W));
        c.set(x + 19, G + y + 2, z + 19, st("city_sealed_door", W, "upper=true"));
        c.special(x + 21, G + y + 1, z + 20, S, "chest:city_sky");
        for (int k = 0; k < 6; k++) {
            p.tree(x + 28 + k % 3 * 11, z + 30 + k / 3 * 16, r);
        }
        c.set(x + 40, G + 1, z + 40, st("city_bench", N));
    }

    /** Parks: a flight of stairs that leads nowhere, and doors without houses. */
    void nowhere(Hashing.Rng q) {
        if (q.chance(0.55)) {
            int sx = x + 22 + q.nextInt(8), sz = z + 45;
            int n = 9 + q.nextInt(6);
            for (int i = 0; i < n; i++) {
                c.fill(sx, G + 1, sz + i, sx + 1, G + i, sz + i, st("city_concrete_grey"));
                c.fill(sx, G + 1 + i, sz + i, sx + 1, G + 1 + i, sz + i, st("city_stairs", S));
                c.fill(sx, G + 2 + i, sz + i, sx + 1, G + 5 + i, sz + i, AIR);
            }
            c.fill(sx, G + n, sz + n, sx + 1, G + n, sz + n + 1, st("city_concrete_grey"));
            if (q.chance(0.6)) {
                c.set(sx, G + n + 1, sz + n + 1, st("city_sealed_door", N));
                c.set(sx, G + n + 2, sz + n + 1, st("city_sealed_door", N, "upper=true"));
            }
        }
        int m = q.nextInt(4);
        for (int i = 0; i < m; i++) {
            int dx = x + 46 + q.nextInt(14), dz = z + 20 + q.nextInt(14);
            Direction d = DIRS[q.nextInt(4)];
            c.set(dx, G + 1, dz, st("city_sealed_door", d));
            c.set(dx, G + 2, dz, st("city_sealed_door", d, "upper=true"));
        }
    }
}
