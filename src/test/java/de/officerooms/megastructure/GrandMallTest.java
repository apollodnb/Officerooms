package de.officerooms.megastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.officerooms.megastructure.GrandMall.P;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** 0.56.0: walks through whole malls: bridges, galleries, shops, service corridors, every floor of the department stores. */
class GrandMallTest {

    static final int W = GrandMall.W, H = GrandMall.H;

    static boolean free(GrandMall g, int x, int y, int z) {
        return y < H && x > 2 && z > 2 && x < W - 2 && z < W - 2 && GrandMall.passable(GrandMall.part(g.at(x, y, z)));
    }

    static boolean[] walk(GrandMall g) {
        boolean[] seen = new boolean[W * W * H];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{80, 1, 100});
        seen[(W + 100) * W + 80] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int d = 0; d < 4; d++) {
                int x = c[0] + GrandMall.DX[d], z = c[2] + GrandMall.DZ[d];
                for (int y = c[1] + 1; y >= Math.max(1, c[1] - 1); y--) {
                    P below = x > 2 && z > 2 && x < W - 2 && z < W - 2 ? GrandMall.part(g.at(x, y - 1, z)) : P.WALL;
                    if (free(g, x, y, z) && free(g, x, y + 1, z) && !free(g, x, y - 1, z) && below != P.RAIL && below != P.THING && below != P.VITRINE
                            && (y <= c[1] || free(g, c[0], c[1] + 2, c[2])) && (y >= c[1] || free(g, x, y + 2, z)) && !seen[(y * W + z) * W + x]) {
                        seen[(y * W + z) * W + x] = true;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        return seen;
    }

    @Test
    void everythingCanBeReached() {
        Map<String, Integer> bad = new TreeMap<>();
        for (int seed = 1; seed <= 16; seed++) {
            long t0 = System.nanoTime();
            Mall.Site s = new Mall.Site(2, seed - 5, 10, 64, seed * 7919L, true);
            GrandMall g = new GrandMall(s);
            long ms = (System.nanoTime() - t0) / 1000000;
            boolean[] seen = walk(g);
            for (int f = 0; f < 3; f++) {
                int y = f * 12 + 1;
                for (int q = 0; q < 4; q++) {
                    for (int strip = 0; strip < 2; strip++) {
                        for (int idx = 0; idx < (strip == 0 ? 5 : 3); idx++) {
                            int kind = s.unitKind(f, q, strip, idx);
                            int along = strip == 0 ? idx * 12 + 6 : 21 + idx * 13 + 6;
                            int x = strip == 0 ? MallPlan.ux(q, along) : MallPlan.ux(q, 7), z = strip == 0 ? MallPlan.uz(q, 7) : MallPlan.uz(q, along);
                            check(bad, seen, x, y, z, "unit kind " + kind);
                        }
                    }
                    int store = g.store[q];
                    for (int[] c : new int[][]{{8, 26}, {18, 11}, {30, 20}, {7, 20}, {18, 26}, {33, 11}, {4, 26}, {20, 36}}) {
                        check(bad, seen, MallPlan.ux(q, 22 + c[0]), y, MallPlan.uz(q, 22 + c[1]), "store " + store + " f" + f + " at " + c[0] + "/" + c[1]);
                    }
                    check(bad, seen, MallPlan.ux(q, 40), y, MallPlan.uz(q, 19), "service");
                    check(bad, seen, MallPlan.ux(q, 19), y, MallPlan.uz(q, 40), "service");
                }
                for (int[] c : new int[][]{{6, 67}, {154, 67}, {6, 93}, {154, 93}, {67, 10}, {93, 10}, {67, 150}, {93, 150}, {30, 68}, {130, 92}}) {
                    check(bad, seen, c[0], y, c[1], "gallery f" + f);
                }
            }
            for (int[] c : new int[][]{{39, 13, 80}, {121, 13, 80}, {20, 25, 80}, {140, 25, 80}, {80, 13, 127}, {80, 13, 38}, {80, 25, 38}, {80, 1, 126}, {80, 1, 120}, {80, 2, 145}, {104, 1, 125}, {28, 1, 82}, {130, 1, 82}}) {
                check(bad, seen, c[0], c[1], c[2], "place " + c[0] + "/" + c[1] + "/" + c[2]);
            }
            int stairs = 0, floating = 0, unused = 0;
            for (int y = 1; y < H - 2; y++) {
                for (int z = 3; z < W - 2; z++) {
                    for (int x = 3; x < W - 2; x++) {
                        P p = GrandMall.part(g.at(x, y, z));
                        if (p == P.ESCALATOR || p == P.STEP) {
                            stairs++;
                            floating += free(g, x, y - 1, z) ? 1 : 0;
                            if (!seen[((y + 1) * W + z) * W + x]) {
                                unused++;
                                bad.merge("stair unused " + p + " " + x + "/" + y + "/" + z, 1, Integer::sum);
                            }
                        }
                    }
                }
            }
            if (floating > 0) {
                bad.merge("floating", floating, Integer::sum);
            }
            if (seed <= 4) {
                System.out.println("mall " + seed + " ms " + ms + " stairs " + stairs + " floating " + floating + " unused " + unused + " things " + g.extras.size() + " mannequins " + g.mannequins.size());
            }
            if (seed == 1 && System.getenv("MALLDUMP") != null) {
                dump(g);
            }
        }
        System.out.println("problems " + bad.size());
        bad.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(50).forEach(e -> System.out.println("  BAD " + e.getKey() + " = " + e.getValue()));
        assertEquals(0, bad.size(), bad.toString());
    }

    private static void check(Map<String, Integer> bad, boolean[] seen, int x, int y, int z, String what) {
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                if (seen[(y * W + z + b) * W + x + a]) {
                    return;
                }
            }
        }
        bad.merge(what, 1, Integer::sum);
    }

    private static void dump(GrandMall g) {
        try {
            java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(W * 5 * 3, W * 5, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int f = 0; f < 3; f++) {
                int y = f * 12 + 1;
                for (int z = 0; z < W * 5; z++) {
                    for (int x = 0; x < W * 5; x++) {
                        P p = GrandMall.part(g.at(x / 5, y, z / 5)), b = GrandMall.part(g.at(x / 5, y - 1, z / 5));
                        int c = p == P.AIR || p == P.GLOW ? b == P.AIR ? 0x101018 : b == P.FL_TEAL ? 0x4a9a96 : b == P.FL_TERRA ? 0xb0704a : 0xa89a84 : p == P.ESCALATOR || p == P.STEP ? 0x40c0ff : p == P.THING ? 0xd05050
                                : p == P.RAIL ? 0xffd040 : p == P.PODIUM || p == P.VITRINE ? 0xc080d0 : p == P.GLASS ? 0x80b0c0 : p.name().startsWith("SHOW") ? 0x70a060 : 0x303030;
                        im.setRGB(f * W * 5 + x, z, c);
                    }
                }
            }
            javax.imageio.ImageIO.write(im, "png", new java.io.File("build/grand_mall.png"));
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }
}
