package de.officerooms.city;

import static de.officerooms.city.Canvas.AIR;
import static de.officerooms.city.Canvas.st;
import static de.officerooms.city.CityPainter.E;
import static de.officerooms.city.CityPainter.N;
import static de.officerooms.city.CityPainter.S;
import static de.officerooms.city.CityPainter.W;
import static de.officerooms.city.CityPlan.G;

import net.minecraft.world.level.block.state.BlockState;

/** 0.53.0: what lies below the streets of Level 11: subway lines with stations and service tunnels, and the canals. */
final class CitySubway {

    /** Platform slab; the track bed is one block lower. */
    static final int P = G - 16;

    private final CityPainter p;
    private final Canvas c;
    private final int x;
    private final int z;

    CitySubway(CityPainter p) {
        this.p = p;
        this.c = p.c;
        this.x = p.bx;
        this.z = p.bz;
    }

    private double h(int salt, int k) {
        return p.plan.h(salt, p.cx * 71 + k, p.cz);
    }

    void subway() {
        CityPlan plan = p.plan;
        boolean line = plan.line(p.cx);
        boolean station = plan.station(p.cx, p.cz);
        BlockState conc = st("city_concrete_grey");
        if (Math.floorMod(p.cz, 3) == 0) {                                     // service tunnel under the east-west street
            c.fill(x, P - 1, z + 5, x + 63, P + 5, z + 10, conc);
            c.fill(x, P + 1, z + 6, x + 63, P + 4, z + 9, AIR);
            for (int k = 0; k < 64; k++) {
                c.set(x + k, P + 4, z + 6, st("pipe", null, "axis=x"));
                if (k % 3 != 1) {
                    c.set(x + k, P + 3, z + 9, st("pipe", null, "axis=x"));
                }
            }
            for (int k = 0; k < 4; k++) {
                if (h(400, k) < 0.55) {
                    c.set(x + 8 + k * 16, P + 4, z + 8, st("city_ceiling_lamp", N));
                }
                if (h(401, k) < 0.3) {
                    c.set(x + 12 + k * 14, P + 1, z + 6, st("parcel_stack", S));
                }
            }
        }
        if (!line) {
            return;
        }
        // the tunnel: two tracks in a trough, walkways at the walls
        c.fill(x + 2, P - 2, z, x + 13, P + 6, z + 63, conc);
        c.fill(x + 3, P + 1, z, x + 12, P + 5, z + 63, AIR);
        c.fill(x + 5, P, z, x + 10, P, z + 63, AIR);
        for (int k = 0; k < 64; k++) {
            c.set(x + 6, P - 1, z + k, st("city_rail", N));
            c.set(x + 9, P - 1, z + k, st("city_rail", N));
        }
        for (int k = 0; k < 64; k += 8) {
            c.fill(x + 3, P + 5, z + k, x + 12, P + 5, z + k, st("city_steel"));
            if (h(402, k) < 0.5) {
                c.set(x + 3, P + 3, z + k + 4, st("cage_lamp", E));
            }
        }
        if (Math.floorMod(p.cz, 3) == 0) {                                     // openings into the service tunnel
            c.fill(x + 2, P + 1, z + 7, x + 2, P + 3, z + 8, AIR);
            c.fill(x + 13, P + 1, z + 7, x + 13, P + 3, z + 8, AIR);
        }
        if (station) {
            station();
        }
    }

    private void station() {
        int z0 = z + 18, z1 = z + 60;
        BlockState tile = st("city_subway_tile");
        c.fill(x, P - 2, z0 - 1, x + 15, P + 7, z1 + 1, tile);
        c.fill(x + 1, P + 1, z0, x + 14, P + 6, z1, AIR);
        c.fill(x + 5, P - 1, z0 - 1, x + 10, P - 1, z1 + 1, st("city_concrete_grey"));
        c.fill(x + 5, P, z0 - 1, x + 10, P, z1 + 1, AIR);
        c.fill(x + 3, P + 1, z0 - 1, x + 12, P + 5, z0 - 1, AIR);
        c.fill(x + 3, P + 1, z1 + 1, x + 12, P + 5, z1 + 1, AIR);
        c.fill(x + 1, P, z0, x + 3, P, z1, st("city_terrazzo"));
        c.fill(x + 12, P, z0, x + 14, P, z1, st("city_terrazzo"));
        c.fill(x + 4, P, z0, x + 4, P, z1, st("city_tactile"));
        c.fill(x + 11, P, z0, x + 11, P, z1, st("city_tactile"));
        c.fill(x, P + 3, z0, x, P + 3, z1, st("city_subway_tile_line"));
        c.fill(x + 15, P + 3, z0, x + 15, P + 3, z1, st("city_subway_tile_line"));
        for (int k = z0 - 1; k <= z1 + 1; k++) {
            c.set(x + 6, P - 1, k, st("city_rail", N));
            c.set(x + 9, P - 1, k, st("city_rail", N));
        }
        for (int k = 0; k < 7; k++) {
            int q = z0 + 3 + k * 6;
            c.set(x + 3, P + 6, q, st(h(403, k) < 0.75 ? "city_ceiling_lamp" : "city_ac_unit", N));
            c.set(x + 12, P + 6, q, st(h(404, k) < 0.75 ? "city_ceiling_lamp" : "city_ac_unit", N));
            c.fill(x + 12, P + 1, q + 3, x + 12, P + 6, q + 3, st("city_subway_tile_line"));
            if (k != 3) {
                c.set(x + 14, P + 1, q + 1, st("city_bench", W));
            }
            if (q > z + 42) {
                c.set(x + 1, P + 1, q + 1, st("city_bench", E));
            }
        }
        c.special(x + 14, P + 3, z0 + 20, W, "sign:LEVEL 11|next station:|LEVEL 11|");
        c.set(x + 1, P + 1, z + 45, st("city_vending_machine", E));
        c.set(x + 1, P + 2, z + 45, st("city_vending_machine", E, "upper=true"));
        c.set(x + 1, P + 2, z + 48, st("area_map", E));
        // a way across: a foot bridge would need headroom, so there is a gap in the trough with steps on both sides
        for (int k = 0; k < 2; k++) {
            c.set(x + 5, P, z0 + 30 + k, st("city_stairs", W));
            c.set(x + 10, P, z0 + 30 + k, st("city_stairs", E));
        }
        if (h(405, 0) < 0.6) {
            train(x + 8, z0 + 2);
        }
        // the stairs down from the west sidewalk
        for (int k = 0; k < 16; k++) {
            int q = z + 25 + k;
            int y = G - k;
            c.fill(x, Math.max(P - 1, y - 1), q, x + 3, G - 1, q, tile);
            c.fill(x + 1, y + 1, q, x + 2, k < 5 ? G + 3 : y + 4, q, AIR);
            c.fill(x + 1, y, q, x + 2, y, q, st("city_stairs", N));
            if (k % 5 == 3) {
                c.set(x + 1, y + 4 > G - 1 ? y + 3 : y + 4, q, k < 5 ? AIR : st("city_ceiling_lamp", N));
            }
        }
        c.fill(x + 1, P + 1, z + 41, x + 3, P + 4, z + 42, AIR);
        c.fill(x + 3, P + 1, z + 41, x + 3, P + 4, z + 42, AIR);
        // open shaft with railings
        for (int k = 25; k <= 31; k++) {
            int y = G - (k - 25);
            c.fill(x + 1, y + 1, z + k, x + 2, G + 3, z + k, AIR);
            c.set(x, G + 1, z + k, st("city_railing", E));
            c.set(x + 3, G + 1, z + k, st("city_railing", W));
        }
        c.set(x + 1, G + 1, z + 32, st("city_railing", N));
        c.set(x + 2, G + 1, z + 32, st("city_railing", N));
        c.fill(x + 1, G, z + 32, x + 2, G, z + 40, st("city_sidewalk"));
        c.set(x, G + 1, z + 24, st("city_subway_sign", N));
        c.set(x, G + 2, z + 24, st("city_subway_sign", N, "upper=true"));
        // walls beside the lower flight, so nobody looks behind the platform wall
        for (int k = 8; k < 16; k++) {
            c.fill(x + 3, G - k + 1, z + 25 + k, x + 3, G - 1, z + 25 + k, tile);
        }
    }

    /** One empty carriage on the east track, doors open, lights on. */
    private void train(int x0, int z0) {
        BlockState body = st("city_train_panel");
        int y = P;
        int x1 = x0 + 2;
        int z1 = z0 + 25;
        c.fill(x0, y, z0, x1, y, z1, st("city_steel"));
        for (int v = 1; v <= 4; v++) {
            for (int k = 0; k <= z1 - z0; k++) {
                boolean end = k == 0 || k == z1 - z0;
                boolean door = !end && k % 8 >= 4 && k % 8 <= 5;
                BlockState s = v == 4 ? body : v == 2 || v == 3 && !door ? st("city_train_window") : body;
                c.set(x0, y + v, z0 + k, s);
                c.set(x1 + 1, y + v, z0 + k, door && v <= 2 ? AIR : s);
                if (end) {
                    c.fill(x0 + 1, y + v, z0 + k, x1, y + v, z0 + k, s);
                } else {
                    c.fill(x0 + 1, y + v, z0 + k, x1, y + v, z0 + k, v == 4 ? body : AIR);
                }
            }
        }
        c.fill(x0, y + 5, z0, x1 + 1, y + 5, z1, st("city_steel"));
        for (int k = 2; k < z1 - z0 - 1; k++) {
            if (k % 8 != 4 && k % 8 != 5) {
                c.set(x0 + 1, y + 1, z0 + k, st("city_train_seat", E));
            }
            if (k % 6 == 2) {
                c.set(x0 + 1, y + 3, z0 + k, st("city_ceiling_lamp", N));
            }
        }
        c.special(x0 + 1, y + 1, z1 - 4, N, "chest:city_shop");
    }

    void canal() {
        if (!p.plan.canal(p.cz)) {
            return;
        }
        BlockState wall = st("city_canal_wall");
        c.fill(x, G - 7, z + 2, x + 63, G - 7, z + 13, wall);
        c.fill(x, G - 6, z + 2, x + 63, G - 1, z + 2, wall);
        c.fill(x, G - 6, z + 13, x + 63, G - 1, z + 13, wall);
        c.fill(x, G - 6, z + 3, x + 63, G - 3, z + 12, st("minecraft:water"));
        c.fill(x, G - 2, z + 3, x + 63, G - 1, z + 12, AIR);
        c.fill(x + 16, G, z + 3, x + 63, G, z + 12, AIR);                     // the crossing street stays as a bridge
        for (int k = 16; k < 64; k++) {
            boolean dock = k >= 36 && k <= 41;
            c.set(x + k, G, z + 2, st("city_curb", S));
            c.set(x + k, G, z + 13, st("city_curb", N));
            if (!dock) {
                c.set(x + k, G + 1, z + 2, st("city_railing", S));
                c.set(x + k, G + 1, z + 13, st("city_railing", N));
            }
        }
        for (int k = 0; k < 16; k++) {                                         // bridge parapets
            if (k < 3 || k > 12) {
                continue;
            }
            c.set(x + k, G + 1, z + 2, k == 3 || k == 12 ? st("city_bollard", N) : AIR);
            c.set(x + k, G + 1, z + 13, k == 3 || k == 12 ? st("city_bollard", N) : AIR);
        }
        for (int v = 3; v <= 12; v++) {
            c.set(x + 0, G + 1, z + v, st("city_railing", W));
            c.set(x + 15, G + 1, z + v, st("city_railing", E));
        }
        // steps down to the water on both banks
        for (int i = 0; i < 4; i++) {
            c.fill(x + 36, G - 6, z + 3 + i, x + 41, G - 1 - i, z + 3 + i, wall);
            c.fill(x + 36, G - 6, z + 12 - i, x + 41, G - 1 - i, z + 12 - i, wall);
            c.fill(x + 36, G - i, z + 3 + i, x + 41, G - i, z + 3 + i, st("city_sidewalk_stairs", N));
            c.fill(x + 36, G - i, z + 12 - i, x + 41, G - i, z + 12 - i, st("city_sidewalk_stairs", S));
        }
    }
}
