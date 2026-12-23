package de.officerooms.megastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.officerooms.megastructure.GrandCinema.P;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** 0.55.0: walks through whole cinemas: every hall, balcony, box and projection corridor is reachable, no stair floats. */
class GrandCinemaTest {

    static final int W = GrandCinema.W, H = GrandCinema.H;

    static boolean free(GrandCinema g, int x, int y, int z) {
        return y < H && x > 2 && z > 2 && x < W - 2 && z < W - 2 && GrandCinema.passable(GrandCinema.part(g.at(x, y, z)));
    }

    static boolean[] walk(GrandCinema g) {
        boolean[] seen = new boolean[W * W * H];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{80, 1, 84});
        seen[(W + 84) * W + 80] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int d = 0; d < 4; d++) {
                int x = c[0] + GrandCinema.DX[d], z = c[2] + GrandCinema.DZ[d];
                for (int y = c[1] + 1; y >= Math.max(1, c[1] - 1); y--) {
                    if (free(g, x, y, z) && free(g, x, y + 1, z) && !free(g, x, y - 1, z) && !rail(g, x, y - 1, z)
                            && (y <= c[1] || free(g, c[0], c[1] + 2, c[2])) && (y >= c[1] || free(g, x, y + 2, z)) && !seen[(y * W + z) * W + x]) {
                        seen[(y * W + z) * W + x] = true;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        return seen;
    }

    static boolean rail(GrandCinema g, int x, int y, int z) {
        P p = GrandCinema.part(g.at(x, y, z));
        return p == P.RAIL || p == P.BOX_FRONT || p == P.ROPE || p == P.STANCHION;
    }

    @Test
    void everythingCanBeReached() {
        Map<String, Integer> bad = new TreeMap<>();
        int halls = 0;
        for (int seed = 1; seed <= 25; seed++) {
            long t0 = System.nanoTime();
            GrandCinema g = new GrandCinema(seed * 7919L, 3, -2);
            long ms = (System.nanoTime() - t0) / 1000000;
            boolean[] seen = walk(g);
            StringBuilder sb = new StringBuilder();
            for (GrandCinema.Hall h : g.halls) {
                halls++;
                int y = h.floor() * 12, seats = 0, lost = 0;
                int top = h.x1() - h.x0() >= 38 && h.floor() == 0 ? 35 : 11;
                for (int v = 0; v < h.depth(); v++) {
                    int z = GrandCinema.z(h.north(), v);
                    for (int x = h.x0(); x <= h.x1(); x++) {
                        for (int k = 1; k < top; k++) {
                            String n = GrandCinema.part(g.at(x, y + k, z)).name();
                            if (n.startsWith("SEAT_") || n.startsWith("FOLDED") || n.startsWith("BROKEN") || n.startsWith("SHEET")) {
                                seats++;
                                boolean near = false;
                                for (int a = -2; a <= 2 && !near; a++) {
                                    for (int dy = -1; dy <= 1; dy++) {
                                        near |= seen[((y + k + dy) * W + z + a) * W + x];
                                    }
                                }
                                if (!near) {
                                    lost++;
                                }
                            }
                        }
                    }
                }
                sb.append(' ').append(h.number()).append(':').append(h.x1() - h.x0() + 1).append('x').append(h.depth()).append('/').append(seats).append(lost > 0 ? "!" + lost : "");
                if (lost > 0) {
                    bad.merge("hall style " + h.style() + " w" + (h.x1() - h.x0() + 1) + " f" + h.floor(), lost, Integer::sum);
                }
                assertTrue(seats >= 20, "hall without seats: " + h);
            }
            // projection corridors, boxes, service corridors, staff stairs
            for (int f = 0; f < 3; f++) {
                for (boolean n : new boolean[]{true, false}) {
                    check(bad, seen, 20, f * 12 + 7, GrandCinema.z(n, -4), "projection");
                    check(bad, seen, 140, f * 12 + 7, GrandCinema.z(n, -4), "projection");
                    check(bad, seen, 80, f * 12 + 1, GrandCinema.z(n, 52), "service");
                    check(bad, seen, 60, f * 12 + 1, GrandCinema.z(n, -4), "corridor");
                    check(bad, seen, 4, f * 12 + 1, GrandCinema.z(n, 30), "side passage");
                }
                check(bad, seen, 5, f * 12 + 1, 80, "west landing");
                check(bad, seen, 155, f * 12 + 1, 80, "east landing");
                check(bad, seen, 58, f * 12 + 1, 65, "gallery");
            }
            for (int f = 1; f <= 2; f++) {
                for (int b = 0; b < 3; b++) {
                    check(bad, seen, 58, f * 12 + 1, GrandCinema.z(true, 26 + b * 6), "box");
                    check(bad, seen, 102, f * 12 + 1, GrandCinema.z(true, 26 + b * 6), "box");
                }
            }
            check(bad, seen, 80, 3, GrandCinema.z(true, 45), "stage");
            check(bad, seen, 15, 1, 75, "restroom");
            check(bad, seen, 15, 1, 84, "restroom");
            check(bad, seen, 143, 1, 79, "arcade");
            check(bad, seen, 12, 25, GrandCinema.z(false, 1), "tea room");
            // no stair without something under it, and none that nobody can use
            int floating = 0, unused = 0, stairs = 0;
            for (int y = 1; y < H - 2; y++) {
                for (int z = 3; z < W - 2; z++) {
                    for (int x = 3; x < W - 2; x++) {
                        String n = GrandCinema.part(g.at(x, y, z)).name();
                        if (n.startsWith("STAIR_") && !n.equals("STAIR_BODY") || n.endsWith("_STAIR")) {
                            stairs++;
                            floating += free(g, x, y - 1, z) ? 1 : 0;
                            if (!seen[((y + 1) * W + z) * W + x]) {
                                unused++;
                                bad.merge("stair unused " + n + " y" + y + (z < 57 ? " north" : z > 103 ? " south" : " lobby") + " x" + x + " v" + (z < 80 ? 56 - z : z - 104), 1, Integer::sum);
                            }
                        }
                    }
                }
            }
            if (floating > 0) {
                bad.merge("floating", floating, Integer::sum);
            }
            if (seed <= 6) {
                System.out.println("cinema " + seed + " ms " + ms + " halls " + g.halls.size() + " stairs " + stairs + " floating " + floating + " unused " + unused + sb);
            }
            if (seed == 1 && System.getenv("CINEDUMP") != null) {
                dump(g);
            }
        }
        System.out.println("halls " + halls + " problems " + bad.size());
        bad.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(60).forEach(e -> System.out.println("  BAD " + e.getKey() + " = " + e.getValue()));
        assertEquals(0, bad.size(), bad.toString());
    }

    private static void check(Map<String, Integer> bad, boolean[] seen, int x, int y, int z, String what) {
        boolean ok = false;
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                ok |= seen[(y * W + z + b) * W + x + a];
            }
        }
        if (!ok) {
            bad.merge(what + " " + x + "/" + y + "/" + z, 1, Integer::sum);
        }
    }

    private static void dump(GrandCinema g) {
        try {
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(W * 5 * 3, W * 5 * 2, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int f = 0; f < 6; f++) {
                int y = f < 3 ? f * 12 + 1 : (f - 3) * 12 + 7;
                for (int z = 0; z < W * 5; z++) {
                    for (int x = 0; x < W * 5; x++) {
                        P p = GrandCinema.part(g.at(x / 5, y, z / 5));
                        P b = GrandCinema.part(g.at(x / 5, y - 1, z / 5));
                        String n = p.name();
                        int c = p == P.AIR || p == P.GLOW ? (b == P.AIR ? 0x101018 : 0x8a7f70) : n.contains("STAIR") ? 0x40c0ff : n.startsWith("CARPET") ? 0x5a2a4a : n.contains("SEAT") || n.startsWith("FOLD") || n.startsWith("SHEET") || n.startsWith("BROK") ? 0xd03030
                                : n.startsWith("SCREEN") ? 0xffffff : p == P.RAIL || p == P.BOX_FRONT ? 0xffd040 : n.startsWith("DOOR") ? 0x40ff60 : n.startsWith("MACH") || p == P.PORT ? 0xff60ff : 0x303030;
                        im.setRGB(f % 3 * W * 5 + x, f / 3 * W * 5 + z, c);
                    }
                }
            }
            javax.imageio.ImageIO.write(im, "png", new java.io.File("build/grand_cinema.png"));
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }
}
