package de.officerooms.city;

import static de.officerooms.city.Canvas.AIR;
import static de.officerooms.city.Canvas.st;
import static de.officerooms.city.CityPlan.FH;
import static de.officerooms.city.CityPlan.G;
import static de.officerooms.city.CityPainter.DIRS;
import static de.officerooms.city.CityPainter.E;
import static de.officerooms.city.CityPainter.N;
import static de.officerooms.city.CityPainter.S;
import static de.officerooms.city.CityPainter.W;

import de.officerooms.core.Hashing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 0.52.0: insides of the open buildings. A stairwell along the west wall, the rest of every floor is split at random
 * into rooms joined by open doorways; some rooms are furnished, many are empty.
 */
final class CityInterior {

    /** At most this many floors of an open building can be reached. */
    static final int REACH = 8;

    private final CityPainter p;
    private final Canvas c;
    private final Hashing.Rng r;
    private final List<int[]> doors = new ArrayList<>();

    CityInterior(CityPainter p, Hashing.Rng r) {
        this.p = p;
        this.c = p.c;
        this.r = r;
    }

    /** Inner box, ground slab y0, number of floors, side of the street door. */
    void fill(int x0, int z0, int x1, int z1, int y0, int floors, Direction front) {
        int n = Math.min(floors, REACH);
        int theme = r.nextInt(4);                                              // 0 flats, 1 offices, 2 abandoned, 3 shop below, flats above
        BlockState floor = st(theme == 1 ? "city_carpet" : theme == 2 ? "city_linoleum" : "home_floorboards");
        BlockState wall = st(theme == 2 ? "city_inner_wall_green" : "city_inner_wall");
        c.fill(x0, y0, z0, x1, y0, z1, st("city_terrazzo"));
        for (int f = 0; f < n; f++) {
            int y = y0 + f * FH;
            if (f > 0) {
                c.fill(x0, y, z0, x1, y, z1, floor);
            }
            doors.clear();
            stairwell(x0, z0, y, f, n, wall, z1);
            if (f == 0) {
                lobby(x0 + 3, z0, x1, z1, y, front, theme, wall);
            } else {
                List<int[]> rooms = new ArrayList<>();
                split(x0 + 3, z0, x1, z1, y, wall, rooms, 0);
                for (int[] q : rooms) {
                    furnish(q, y, theme);
                }
            }
        }
        if (n < floors) {
            c.fill(x0, y0 + n * FH, z0, x1, y0 + n * FH, z1, st("city_spandrel"));
        }
    }

    /** Two lanes (x0, x0 + 1) of straight flights that alternate direction, a wall with one doorway per floor. */
    private void stairwell(int x0, int z0, int y, int f, int n, BlockState wall, int z1) {
        boolean even = (f & 1) == 0;
        c.fill(x0 + 2, y + 1, z0, x0 + 2, y + 4, z1, wall);
        int dz = even ? z0 : z0 + 6;
        c.fill(x0 + 2, y + 1, dz, x0 + 2, y + 2, dz, AIR);
        doors.add(new int[]{x0 + 2, dz});
        c.fill(x0 + 2, y + 1, z1 - 2, x0 + 2, y + 2, z1 - 2, AIR);              // the narrow store room behind the stairs
        doors.add(new int[]{x0 + 2, z1 - 2});
        if (z1 - z0 > 12) {
            c.set(x0, y + 1, z0 + 10, st("city_filing_cabinet", E));
            c.set(x0, y + 1, z0 + 12, st("parcel_stack", E));
        }
        c.fill(x0, y + 1, z0 + 8, x0 + 1, y + 4, z0 + 8, wall);
        if (f > 0) {                                                           // opening above the flight below
            int lane = even ? x0 + 1 : x0;
            int a = even ? z0 + 1 : z0 + 3;
            c.fill(lane, y, a, lane, y, a + 2, AIR);
            c.set(lane, y, even ? z0 + 1 : z0 + 5, st("city_stairs", even ? N : S));
        }
        if (f < n - 1) {
            int lane = even ? x0 : x0 + 1;
            for (int i = 1; i <= FH; i++) {
                int z = even ? z0 + i : z0 + 6 - i;
                c.set(lane, y + i, z, st("city_stairs", even ? S : N));
                if (i > 1) {
                    c.fill(lane, y + 1, z, lane, y + i - 1, z, st("city_concrete_grey"));
                }
            }
        }
        c.set(x0 + (even ? 1 : 0), y + 4, z0 + 7, st("city_ceiling_lamp", N));
    }

    private void lobby(int x0, int z0, int x1, int z1, int y, Direction front, int theme, BlockState wall) {
        c.fill(x0 - 1, y + 1, z0, x0 - 1, y + 4, z1, AIR);
        int mx = (x0 - 3 + x1) / 2;
        int mz = (z0 + z1) / 2;
        for (int k = 0; k < 2; k++) {                                          // keep the way in clear
            doors.add(front == E ? new int[]{x1, mz + k} : front == W ? new int[]{x0, mz + k} : front == S ? new int[]{mx + k, z1} : new int[]{mx + k, z0});
        }
        lamps(x0, z0, x1, z1, y, 0.8);
        if (theme == 3 || theme == 0 && r.chance(0.5)) {                       // a shop: shelves in rows, a till by the door
            for (int x = x0 + 2; x <= x1 - 3; x += 3) {
                for (int z = z0 + 4; z <= z1 - 4; z++) {
                    if (r.chance(0.85)) {
                        put(x, y + 1, z, st("mall_shelf", E));
                    }
                }
            }
            put(x1 - 1, y + 1, z0 + 2, st("mall_register", W));
            chest(x1 - 1, y + 1, z1 - 1, W, "city_shop");
        } else {
            put(x0 + 4, y + 1, z0 + 4, st("reception_desk", front));
            put(x0 + 5, y + 1, z0 + 4, st("reception_desk", front));
            for (int k = 0; k < 4; k++) {
                put(x1 - 2 - k * 2, y + 1, z1 - 1, st("office_plant", N));
                if (k < 3) {
                    rf(x1 - 3 - k * 2, y + 1, z1 - 1, "brown_sofa", N, null, st("home_armchair", N));
                }
            }
        }
    }

    private void lamps(int x0, int z0, int x1, int z1, int y, double chance) {
        for (int x = x0 + 2; x <= x1; x += 6) {
            for (int z = z0 + 2; z <= z1; z += 6) {
                if (r.chance(chance)) {
                    c.set(x, y + 4, z, st("city_ceiling_lamp", N));
                }
            }
        }
    }

    private void split(int x0, int z0, int x1, int z1, int y, BlockState wall, List<int[]> out, int depth) {
        int w = x1 - x0 + 1;
        int d = z1 - z0 + 1;
        boolean cx = w >= 11;
        boolean cz = d >= 11;
        if (!cx && !cz || depth > 1 && r.chance(0.25)) {
            out.add(new int[]{x0, z0, x1, z1});
            return;
        }
        if (cx && (!cz || w >= d)) {
            int at = x0 + 5 + r.nextInt(w - 10);
            for (int k = 0; k < 4 && (doorAt(at, z0 - 1) || doorAt(at, z1 + 1)); k++) {
                at++;                                                          // never build a wall into a doorway
            }
            c.fill(at, y + 1, z0, at, y + 4, z1, wall);
            int g = freeDoor(z0, z1, at, true);
            c.fill(at, y + 1, g, at, y + 2, g, AIR);
            doors.add(new int[]{at, g});
            split(x0, z0, at - 1, z1, y, wall, out, depth + 1);
            split(at + 1, z0, x1, z1, y, wall, out, depth + 1);
        } else {
            int at = z0 + 5 + r.nextInt(d - 10);
            for (int k = 0; k < 4 && (doorAt(x0 - 1, at) || doorAt(x1 + 1, at)); k++) {
                at++;
            }
            c.fill(x0, y + 1, at, x1, y + 4, at, wall);
            int g = freeDoor(x0, x1, at, false);
            c.fill(g, y + 1, at, g, y + 2, at, AIR);
            doors.add(new int[]{g, at});
            split(x0, z0, x1, at - 1, y, wall, out, depth + 1);
            split(x0, at + 1, x1, z1, y, wall, out, depth + 1);
        }
    }

    private int freeDoor(int a, int b, int at, boolean alongZ) {
        return a + 1 + r.nextInt(Math.max(1, b - a - 1));
    }

    private boolean doorAt(int x, int z) {
        for (int[] q : doors) {
            if (q[0] == x && q[1] == z) {
                return true;
            }
        }
        return false;
    }

    private boolean nearDoor(int x, int z) {
        for (int[] q : doors) {
            if (Math.abs(q[0] - x) + Math.abs(q[1] - z) <= 2) {
                return true;
            }
        }
        return false;
    }

    private void put(int x, int y, int z, BlockState s) {
        if (!nearDoor(x, z)) {
            c.set(x, y, z, s);
        }
    }

    private void tall(int x, int y, int z, String id, Direction d) {
        put(x, y, z, st(id, d, "part=0"));
        put(x, y + 1, z, st(id, d, "part=1"));
    }

    void chest(int x, int y, int z, Direction d, String table) {
        if (!nearDoor(x, z)) {
            c.special(x, y, z, d, "chest:" + table);
        }
    }

    /** Refurbished sofa shape for piece k of a sofa three blocks wide. */
    static String sofa(int k) {
        return "shape=" + (k == 0 ? "right" : k == 1 ? "middle" : "left");
    }

    private void rf(int x, int y, int z, String id, Direction front, String extra, BlockState fallback) {
        if (!nearDoor(x, z)) {
            c.furn(x, y, z, id, front, extra, fallback);
        }
    }

    private static final String[] WOOD = {"oak", "spruce", "birch", "dark_oak"};
    private static final String[] SOFA = {"gray", "brown", "green", "red", "blue", "light_gray", "orange"};

    private String wood = "oak";
    private String tint = "gray";

    /** A row of kitchen units along the west wall, from z on: fridge (two tall), units, sink, stove with hood. */
    private void kitchen(int x, int y, int z, int zMax, boolean appliances) {
        String shade = wood.equals("birch") || wood.equals("oak") ? "light" : "dark";
        if (appliances) {
            rf(x, y, z, shade + "_fridge", E, null, st("home_fridge", E, "part=0"));
            rf(x, y + 1, z, shade + "_freezer", E, null, st("home_fridge", E, "part=1"));
        }
        for (int k = 1; k <= 4 && z + k <= zMax; k++) {
            String id = k == 2 ? wood + "_kitchen_sink" : k == 3 && appliances ? shade + "_stove" : wood + "_kitchen_drawer";
            rf(x, y, z + k, id, E, null, st("home_counter", E, "part=" + (k - 1)));
            rf(x, y + 2, z + k, k == 3 && appliances ? shade + "_range_hood" : wood + "_kitchen_storage_cabinet", E, null, st("home_wall_cabinet", E));
            if (k == 1 && r.chance(0.5)) {
                rf(x, y + 1, z + k, shade + "_toaster", E, null, null);
            } else if (k == 4) {
                rf(x, y + 1, z + k, appliances ? shade + "_microwave" : wood + "_cutting_board", E, null, null);
            }
        }
    }

    private void livingRoom(int x0, int x1, int y, int mz, int gap) {
        for (int k = 0; k < 3; k++) {
            rf(x0, y, mz - 1 + k, tint + "_sofa", E, sofa(k), st("home_sofa", E, "part=" + k));
        }
        put(x0 + 2, y, mz, st("home_coffee_table", N));
        rf(x0 + gap, y, mz, wood + "_drawer", W, null, st("home_tv_cabinet", W));
        rf(x0 + gap, y + 1, mz, "television", W, null, st("home_crt_tv", W));
    }

    private void dining(int x, int y, int z) {
        rf(x, y, z, wood + "_table", N, "east=true", st("home_dining_table", N));
        rf(x + 1, y, z, wood + "_table", N, "west=true", st("home_dining_table", N));
        rf(x - 1, y, z, wood + "_chair", E, null, st("home_dining_chair", E));
        rf(x + 2, y, z, wood + "_chair", W, null, st("home_dining_chair", W));
        rf(x, y, z - 1, wood + "_chair", S, "tucked=true", st("home_dining_chair", S));
        if (r.chance(0.5)) {
            rf(x, y + 1, z, "plate", N, null, null);
        }
    }

    /** One room {x0, z0, x1, z1}: flats and offices are furnished, abandoned floors hold little. */
    private void furnish(int[] q, int y0, int theme) {
        int x0 = q[0], z0 = q[1], x1 = q[2], z1 = q[3], y = y0 + 1;
        int w = x1 - x0 + 1, d = z1 - z0 + 1;
        boolean lit = r.chance(0.35);
        int kind = r.nextInt(6);
        boolean loot = r.chance(0.12);
        int mx = (x0 + x1) / 2, mz = (z0 + z1) / 2;
        wood = WOOD[r.nextInt(WOOD.length)];
        tint = SOFA[r.nextInt(SOFA.length)];
        boolean appliances = y0 < G + 4 * FH;                                  // ticking machines only on the lower floors
        if (lit) {
            c.set(mx, y + 3, mz, st("city_ceiling_lamp", N));
        }
        if (theme == 2 && kind > 1 || kind == 5) {                             // empty: a chair, papers, nothing
            if (r.chance(0.5)) {
                Direction f = DIRS[r.nextInt(4)];
                int x = x0 + r.nextInt(w), z = z0 + r.nextInt(d);
                if (r.chance(0.5)) {
                    rf(x, y, z, wood + "_chair", f, null, st("home_dining_chair", f));
                } else {
                    put(x, y, z, st("office_papers", f));
                }
            }
            return;
        }
        if (theme == 1) {
            for (int x = x0 + 1; x <= x1 - 1; x += 3) {
                for (int z = z0 + 1; z <= z1 - 2; z += 4) {
                    if (kind == 4 && r.chance(0.5)) {
                        continue;
                    }
                    put(x, y, z, st("office_desk", S));
                    put(x, y + 1, z, st("office_computer", S));
                    put(x, y, z + 1, st("office_chair_black", N));
                }
            }
            put(x0, y, z1, st("city_filing_cabinet", E));
            put(x0, y, z1 - 1, st("office_plant", E));
            rf(x1, y, z1, "recycle_bin", W, null, st("city_filing_cabinet", W));
        } else if (kind <= 1) {
            livingRoom(x0, x1, y, mz, Math.min(w - 1, 5));
            tall(x0, y, z0, "home_floor_lamp", N);
            tall(x1, y, z1, "home_bookcase", W);
        } else if (kind == 2) {                                                // bedroom
            put(mx, y, z0, st("home_bed", S, "part=0"));
            put(mx, y, z0 + 1, st("home_bed", S, "part=1"));
            rf(mx + 1, y, z0, wood + "_drawer", S, null, st("home_nightstand", S));
            rf(mx + 1, y + 1, z0, tint + "_lamp", S, null, null);
            tall(x0, y, z1, "home_wardrobe", E);
            rf(x1, y, z1 - 1, wood + "_desk", W, null, st("home_desk", W));
            rf(x1 - 1, y, z1 - 1, wood + "_chair", E, null, st("home_dining_chair", E));
        } else if (kind == 3) {
            kitchen(x0, y, z0, z1, appliances);
            if (w >= 6) {
                dining(mx + 1, y, mz + 1);
            }
        } else {                                                               // bathroom
            rf(x0, y, z0, "white_bath", S, "type=head", st("home_bathtub", N, "part=0"));
            rf(x0, y, z0 + 1, "white_bath", S, "type=bottom", st("home_bathtub", N, "part=1"));
            rf(x1, y, z0, "white_toilet", W, null, st("home_toilet", W));
            rf(x1, y, z0 + 2, "white_basin", W, null, null);
            put(x1, y + 1, z0 + 2, st("bathroom_mirror", W));
        }
        if (loot) {
            chest(x1, y, z0 + Math.min(3, d - 1), W, "city_home");
        }
    }

    /** Inside of a suburban house: living room and kitchen below, stairs, two rooms above. */
    void home(int x0, int z0, int x1, int z1, int dx, int zf, boolean north) {
        doors.clear();
        doors.add(new int[]{dx, zf});
        int y = G + 1;
        // stairs along the east wall, four steps up to the slab at G + 4
        for (int i = 1; i <= 4; i++) {
            int z = north ? z1 - i : z0 + i;
            c.set(x1, G + i, z, st("city_wood_stairs", north ? N : S));
            if (i > 1) {
                c.fill(x1, G + 1, z, x1, G + i - 1, z, st("home_floorboards"));
                c.set(x1, G + 4, z, i == 4 ? st("city_wood_stairs", north ? N : S) : AIR);
            }
        }
        wood = WOOD[r.nextInt(WOOD.length)];
        tint = SOFA[r.nextInt(SOFA.length)];
        livingRoom(x0, x1, y, north ? z1 - 2 : z0 + 2, 5);
        kitchen(x0, y, north ? z0 : z0 + 4, north ? z0 + 3 : z1, true);
        if (r.chance(0.4)) {
            c.set(x0 + 3, y + 2, z0 + 4, st("home_pendant", N));
        }
        int u = G + 5;
        doors.clear();
        int mid = (x0 + x1) / 2;
        c.fill(mid, u, z0, mid, u + 2, z1, st("city_inner_wall"));
        c.fill(mid, u, z0 + 4, mid, u + 1, z0 + 4, AIR);
        doors.add(new int[]{mid, z0 + 4});
        put(x0 + 1, u, z0, st("home_bed", S, "part=0"));
        put(x0 + 1, u, z0 + 1, st("home_bed", S, "part=1"));
        rf(x0, u, z0, wood + "_drawer", S, null, st("home_nightstand", S));
        tall(x0, u, z1, "home_wardrobe", E);
        if (r.chance(0.5)) {
            chest(x0 + 1, u, z1, N, "city_home");
        }
    }
}
