package de.officerooms.city;

import static de.officerooms.city.Canvas.AIR;
import static de.officerooms.city.Canvas.st;
import static de.officerooms.city.CityPlan.FH;
import static de.officerooms.city.CityPlan.T0;
import static de.officerooms.city.CityPlan.T1;
import static de.officerooms.city.CityPlan.T_FLOORS;
import static de.officerooms.city.CityPlan.T_LIFT;
import static de.officerooms.city.CityPlan.T_VAULT;
import static de.officerooms.city.CityPlan.floorY;
import static de.officerooms.city.CityPainter.DIRS;
import static de.officerooms.city.CityPainter.E;
import static de.officerooms.city.CityPainter.N;
import static de.officerooms.city.CityPainter.S;
import static de.officerooms.city.CityPainter.W;

import de.officerooms.core.Hashing;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 0.52.0: the landmark tower, the tallest building for miles. A lift runs from the lobby to one storey far up; from
 * there eight storeys that do not belong into an office tower lead up to the vault under the roof. The stairs change
 * corners on every storey, so each one has to be crossed.
 */
final class CityTower {

    private final CityPainter p;
    private final Canvas c;
    private final int x0;
    private final int z0;
    private final int x1;
    private final int z1;
    private final Hashing.Rng r;

    CityTower(CityPainter p) {
        this.p = p;
        this.c = p.c;
        this.x0 = p.bx + T0;
        this.z0 = p.bz + T0;
        this.x1 = p.bx + T1;
        this.z1 = p.bz + T1;
        this.r = p.plan.rng(30, p.cx, p.cz);
    }

    void paint() {
        CityPainter.Style s = new CityPainter.Style("city_steel", "city_spandrel", "city_limestone", 2);
        p.shell(x0, z0, x1, z1, CityPlan.G, T_FLOORS, s, false, r);
        // the crown: two setbacks, a mast with a red light
        p.shell(x0 + 6, z0 + 6, x1 - 6, z1 - 6, floorY(T_FLOORS), 2, s, false, r);
        int top = floorY(T_FLOORS + 2);
        for (int y = 1; y <= 14; y++) {
            c.set(x0 + 20, top + y, z0 + 20, st(y < 9 ? "city_steel" : "city_lamp_pole", N));
        }
        c.set(x0 + 20, top + 15, z0 + 20, st("city_beacon", N));
        if (!c.touches(x0, z0, x1, z1)) {
            return;
        }
        // clear windows where people can be: lobby and the upper storeys
        windows(1, 2 * FH - 1);
        windows(T_LIFT * FH + 1, (T_VAULT + 1) * FH - 1);
        lobby();
        for (int f = T_LIFT; f <= T_VAULT + 1; f++) {
            c.fill(x0 + 1, floorY(f), z0 + 1, x1 - 1, floorY(f), z1 - 1, st("city_linoleum"));
        }
        arrival(floorY(T_LIFT));
        doorsFloor(floorY(T_LIFT + 1));
        lawn(floorY(T_LIFT + 2));
        livingRooms(floorY(T_LIFT + 3));
        dark(floorY(T_LIFT + 4));
        rings(floorY(T_LIFT + 5));
        mirrors(floorY(T_LIFT + 6));
        waiting(floorY(T_LIFT + 7));
        vault(floorY(T_VAULT));
        for (int f = T_LIFT; f < T_VAULT; f++) {
            stairs(floorY(f), (f & 1) == 0);
        }
    }

    private void windows(int v0, int v1) {
        for (int v = v0; v <= v1; v++) {
            for (int u = 1; u < T1 - T0; u++) {
                if (v % FH != 0 && (v < FH ? v % FH != 1 && Math.floorMod(u - 20, 5) != 0 : Math.floorMod(u - 19, 6) != 0)) {
                    BlockState w = st("city_window");
                    int y = CityPlan.G + v;
                    c.set(x0 + u, y, z0, w);
                    c.set(x0 + u, y, z1, w);
                    c.set(x0, y, z0 + u, w);
                    c.set(x1, y, z0 + u, w);
                }
            }
        }
    }

    /** Even storeys: stairs in the north-west corner, odd ones in the south-east corner. */
    private void stairs(int y, boolean nw) {
        int x = nw ? x0 + 2 : x1 - 2;
        for (int k = 0; k < 2; k++) {
            int xx = nw ? x + k : x - k;
            for (int i = 1; i <= FH; i++) {
                int z = nw ? z0 + 2 + i : z1 - 2 - i;
                c.fill(xx, y + 1, z, xx, y + FH, z, AIR);
                if (i > 1) {
                    c.fill(xx, y + 1, z, xx, y + i - 1, z, st("city_concrete_grey"));
                }
                if (i >= 3) {
                    c.set(xx, y + FH, z, AIR);
                }
                c.set(xx, y + i, z, st("city_stairs", nw ? S : N));
            }
            // room to step on and off
            c.fill(xx, y + 1, nw ? z0 + 1 : z1 - 2, xx, y + 3, nw ? z0 + 2 : z1 - 1, AIR);
            c.fill(xx, y + FH + 1, nw ? z0 + 3 : z1 - 10, xx, y + FH + 3, nw ? z0 + 10 : z1 - 3, AIR);
        }
    }

    private void lobby() {
        int y = CityPlan.G;
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("city_terrazzo"));
        c.fill(x0 + 1, y + 2 * FH, z0 + 1, x1 - 1, y + 2 * FH, z1 - 1, st("city_panel_white"));
        p.door(x0, z0, x1, z1, y, N, true);
        p.door(x0, z0, x1, z1, y, S, true);
        c.fill(x0 + 14, y + 1, z0 + 14, x1 - 14, y + 2 * FH - 1, z1 - 14, st("city_limestone"));
        for (int k = 0; k < 3; k++) {                                          // three lifts, one of them works
            int x = x0 + 16 + k * 3;
            for (int q = 0; q < 6; q++) {
                c.set(x + (q & 1), y + 1 + q / 2, z0 + 14, st("meg_elevator_door", N, "part=" + q));
            }
        }
        c.set(x0 + 18, y + 2, z0 + 13, st("city_lift_panel", N));
        for (int x = 5; x <= 34; x += 5) {
            for (int z = 4; z <= 35; z += 5) {
                if (x < 13 || x > 26 || z < 13 || z > 26) {
                    c.set(x0 + x, y + 2 * FH - 1, z0 + z, st("city_ceiling_lamp", N));
                }
            }
        }
        for (int k = 0; k < 5; k++) {
            c.set(x0 + 18 + k, y + 1, z0 + 7, st("meg_reception_counter", N));
        }
        for (int k = 0; k < 4; k++) {
            c.set(x0 + 3, y + 1, z0 + 6 + k * 8, st("office_plant", E));
            c.set(x1 - 3, y + 1, z0 + 6 + k * 8, st("office_plant", W));
            c.set(x0 + 3, y + 1, z0 + 8 + k * 8, st("home_armchair", E));
            c.set(x1 - 3, y + 1, z0 + 8 + k * 8, st("home_armchair", W));
        }
        c.special(x0 + 24, y + 1, z0 + 8, S, "book:2");
    }

    private void lamps(int y, double chance) {
        for (int x = 4; x <= 36; x += 6) {
            for (int z = 4; z <= 36; z += 6) {
                if (r.chance(chance)) {
                    c.set(x0 + x, y + 4, z0 + z, st("city_ceiling_lamp", N));
                }
            }
        }
    }

    /** 0: the lift opens into an ordinary open-plan office. Almost. All screens face the lift. */
    private void arrival(int y) {
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("city_carpet"));
        c.fill(x0 + 16, y + 1, z0 + 14, x0 + 24, y + 4, z0 + 18, st("city_limestone"));
        for (int q = 0; q < 6; q++) {
            c.set(x0 + 19 + (q & 1), y + 1 + q / 2, z0 + 14, st("meg_elevator_door", N, "part=" + q));
        }
        c.set(x0 + 21, y + 2, z0 + 13, st("city_lift_panel", N));
        for (int x = 8; x <= 34; x += 4) {
            for (int z = 22; z <= 34; z += 4) {
                c.set(x0 + x, y + 1, z0 + z, st("office_desk", N));
                c.set(x0 + x, y + 2, z0 + z, st("office_computer", N));
                c.set(x0 + x, y + 1, z0 + z - 1, st("office_chair_black", S));
            }
        }
        lamps(y, 0.6);
    }

    /** 1: a grid of small identical rooms, every wall with a doorway in the middle. */
    private void doorsFloor(int y) {
        for (int k = 5; k <= 35; k += 6) {
            c.fill(x0 + k, y + 1, z0 + 1, x0 + k, y + 4, z1 - 1, st("city_inner_wall"));
            c.fill(x0 + 1, y + 1, z0 + k, x1 - 1, y + 4, z0 + k, st("city_inner_wall"));
        }
        for (int a = 5; a <= 35; a += 6) {
            for (int b = 2; b <= 38; b += 6) {
                c.fill(x0 + a, y + 1, z0 + b, x0 + a, y + 2, z0 + b, AIR);
                c.fill(x0 + b, y + 1, z0 + a, x0 + b, y + 2, z0 + a, AIR);
            }
        }
        for (int a = 8; a <= 32; a += 6) {
            c.set(x0 + a, y + 4, z0 + 8 + 6 * r.nextInt(5), st("city_ceiling_lamp", N));
        }
    }

    /** 2: somebody's front lawn, with street lamps and a bench, two hundred metres up. */
    private void lawn(int y) {
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("city_lawn"));
        c.fill(x0 + 18, y, z0 + 1, x0 + 20, y, z1 - 1, st("city_paving"));
        for (int k = 0; k < 5; k++) {
            for (int v = 1; v <= 2; v++) {
                c.set(x0 + 16, y + v, z0 + 4 + k * 8, st("city_lamp_pole", E));
            }
            c.set(x0 + 16, y + 3, z0 + 4 + k * 8, st("city_lamp_head_lit", E));
            c.set(x0 + 22, y + 1, z0 + 6 + k * 7, st("city_bench", E));
            c.set(x0 + 22, y + 1, z0 + 8 + k * 7, st("home_mailbox", W, "part=0"));
            c.set(x0 + 22, y + 2, z0 + 8 + k * 7, st("home_mailbox", W, "part=1"));
        }
        for (int k = 0; k < 60; k++) {
            int x = 1 + r.nextInt(38);
            int z = 1 + r.nextInt(38);
            if (x < 15 || x > 23) {
                if (r.chance(0.12)) {
                    c.set(x0 + x, y + 1, z0 + z, st("city_flower_tub", N));
                }
            }
        }
    }

    /** 3: the same living corner again and again, all televisions switched to face the stairs. */
    private void livingRooms(int y) {
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("home_floorboards"));
        for (int a = 0; a < 5; a++) {
            for (int b = 0; b < 5; b++) {
                int x = x0 + 4 + a * 7;
                int z = z0 + 4 + b * 7;
                for (int k = 0; k < 3; k++) {
                    c.furn(x, y + 1, z + k, "red_sofa", E, CityInterior.sofa(k), st("home_sofa", E, "part=" + k));
                }
                c.set(x + 2, y + 1, z + 1, st("home_coffee_table", N));
                c.set(x + 4, y + 1, z + 1, st("home_tv_cabinet", W));
                c.set(x + 4, y + 2, z + 1, st("home_crt_tv", W));
                c.set(x, y + 1, z + 3, st("home_floor_lamp", N, "part=0"));
                c.set(x, y + 2, z + 3, st("home_floor_lamp", N, "part=" + (r.chance(0.3) ? 2 : 1)));
            }
        }
    }

    /** 4: no windows, no lamps, only columns. */
    private void dark(int y) {
        BlockState w = st("city_spandrel");
        c.fill(x0 + 1, y + 1, z0 + 1, x1 - 1, y + 4, z0 + 1, w);
        c.fill(x0 + 1, y + 1, z1 - 1, x1 - 1, y + 4, z1 - 1, w);
        c.fill(x0 + 1, y + 1, z0 + 1, x0 + 1, y + 4, z1 - 1, w);
        c.fill(x1 - 1, y + 1, z0 + 1, x1 - 1, y + 4, z1 - 1, w);
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, w);
        for (int x = 5; x <= 35; x += 5) {
            for (int z = 5; z <= 35; z += 5) {
                c.fill(x0 + x, y + 1, z0 + z, x0 + x, y + 4, z0 + z, st("city_concrete_grey"));
            }
        }
    }

    /** 5: hotel corridors in closed squares, one inside the other. */
    private void rings(int y) {
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("hotel_carpet"));
        for (int k = 4; k <= 16; k += 4) {
            BlockState w = st("hotel_wallpaper");
            c.fill(x0 + k, y + 1, z0 + k, x1 - k, y + 4, z0 + k, w);
            c.fill(x0 + k, y + 1, z1 - k, x1 - k, y + 4, z1 - k, w);
            c.fill(x0 + k, y + 1, z0 + k, x0 + k, y + 4, z1 - k, w);
            c.fill(x1 - k, y + 1, z0 + k, x1 - k, y + 4, z1 - k, w);
            for (int d = k + 4; d <= 39 - k - 4; d += 6) {
                c.set(x0 + d, y + 3, z0 + k - 1, st("hotel_sconce", N));
                c.set(x0 + d, y + 3, z1 - k + 1, st("hotel_sconce", S));
            }
            int g = k + 2 + r.nextInt(39 - 2 * k - 4);
            boolean north = (k / 4) % 2 == 0;
            c.fill(x0 + g, y + 1, north ? z0 + k : z1 - k, x0 + g, y + 2, north ? z0 + k : z1 - k, AIR);
        }
    }

    /** 6: black mirrors everywhere. */
    private void mirrors(int y) {
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("city_terrazzo"));
        for (int x = 4; x <= 34; x += 3) {
            for (int z = 4; z <= 34; z += 3) {
                boolean alongX = r.chance(0.5);
                c.fill(x0 + x, y + 1, z0 + z, x0 + x + (alongX ? 2 : 0), y + 4, z0 + z + (alongX ? 0 : 2), st("city_mirror"));
            }
        }
        lamps(y, 0.5);
        // no draw may close the way: two clear lanes from corner to corner
        c.fill(x0 + 2, y + 1, z0 + 1, x0 + 3, y + 4, z1 - 1, AIR);
        c.fill(x0 + 2, y + 1, z1 - 3, x1 - 1, y + 4, z1 - 1, AIR);
    }

    /** 7: rows and rows of chairs that face a single empty one. */
    private void waiting(int y) {
        for (int x = 6; x <= 34; x += 2) {
            for (int z = 6; z <= 28; z += 2) {
                c.furn(x0 + x, y + 1, z0 + z, "spruce_chair", S, null, st("home_dining_chair", S));
            }
        }
        c.furn(x0 + 20, y + 1, z0 + 34, "spruce_chair", N, null, st("home_dining_chair", N));
        c.set(x0 + 20, y + 4, z0 + 34, st("city_ceiling_lamp", N));
    }

    /** 8: the top: a bright empty floor with a concrete strongroom in the middle. */
    private void vault(int y) {
        c.fill(x0 + 1, y, z0 + 1, x1 - 1, y, z1 - 1, st("city_terrazzo"));
        c.fill(x0 + 15, y + 1, z0 + 15, x0 + 24, y + 4, z0 + 24, st("city_concrete_grey"));
        c.fill(x0 + 16, y + 1, z0 + 16, x0 + 23, y + 4, z0 + 23, AIR);
        c.set(x0 + 19, y + 4, z0 + 19, st("city_ceiling_lamp", N));
        c.fill(x0 + 19, y + 1, z0 + 15, x0 + 19, y + 2, z0 + 15, AIR);
        c.special(x0 + 19, y + 1, z0 + 15, N, "door3");
        c.special(x0 + 20, y + 2, z0 + 14, N, "sign:MANAGEMENT|LEVEL 3|Access card|required");
        c.special(x0 + 19, y + 1, z0 + 22, N, "chest:city_vault");
        c.special(x0 + 17, y + 1, z0 + 22, N, "chest:city_home");
        c.special(x0 + 22, y + 1, z0 + 20, W, "book:3");
        c.set(x0 + 26, y + 2, z0 + 15, st("city_lift_panel", E));
        c.fill(x0 + 25, y + 1, z0 + 14, x0 + 25, y + 4, z0 + 16, st("city_limestone"));
        for (int k = 0; k < 6; k++) {
            c.set(x0 + 6 + k * 5, y + 1, z1 - 4, st("meg_slat_bench", N));
        }
        lamps(y, 0.4);
    }
}
