package de.officerooms.megastructure;

import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import java.util.ArrayDeque;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.48.0: the new Poolrooms halls appear, the arrival point is open and every new hall can be reached on foot or swimming. */
class PoolThemesTest {

    static boolean walk(Poolrooms.Site s, int i) {
        byte k = s.kind[i];
        if (k == Poolrooms.K_OPEN) {
            return s.ceil[i] - Poolrooms.FLOOR >= 3;
        }
        return k == Poolrooms.K_WALL && s.archTop[i] >= Poolrooms.FLOOR + 2;
    }

    @Test
    void themedHallsAreReachable() {
        GenSettings d = GenSettings.DEFAULT;
        GenSettings g = new GenSettings(d.grid(), d.roomHeights(), d.roomSizes(), d.compositeChance(), d.corridors(), d.stairsPerStorey(),
                d.atria(), d.doors(), d.windows(), d.furnishing(), d.special(), 7);
        int[] seen = new int[8];
        int sites = 0;
        long themedCols = 0;
        long lost = 0;
        int shafts = 0;
        for (long seed : new long[]{4711L, 42L, 123456789L}) {
            OfficePlanner p = new OfficePlanner(seed, g, -64, 608);
            for (int rx = -25; rx <= 25; rx++) {
                for (int rz = -25; rz <= 25; rz++) {
                    Poolrooms.Site s = p.pools.site(rx, rz);
                    if (s == null) {
                        continue;
                    }
                    sites++;
                    assertTrue(s.v7);
                    int W = Poolrooms.W;
                    int h = Poolrooms.Site.i(s.hallX, s.hallZ);
                    assertEquals(Poolrooms.K_OPEN, s.kind[h], "arrival not open at " + rx + "," + rz);
                    boolean[] reach = new boolean[W * W];
                    ArrayDeque<Integer> q = new ArrayDeque<>();
                    q.add(h);
                    reach[h] = true;
                    while (!q.isEmpty()) {
                        int i = q.poll();
                        int x = i % W;
                        int z = i / W;
                        int[][] nb = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                        for (int[] n : nb) {
                            int nx = x + n[0];
                            int nz = z + n[1];
                            if (nx < 1 || nz < 1 || nx >= W || nz >= W) {
                                continue;
                            }
                            int j = Poolrooms.Site.i(nx, nz);
                            if (!reach[j] && walk(s, j)) {
                                reach[j] = true;
                                q.add(j);
                            }
                        }
                    }
                    for (int i = 0; i < W * W; i++) {
                        seen[s.theme[i]]++;
                        if (s.sunTop[i] > 0) {
                            shafts++;
                        }
                        if (s.theme[i] != 0 && s.kind[i] == Poolrooms.K_OPEN && walk(s, i)) {
                            themedCols++;
                            if (!reach[i]) {
                                lost++;
                            }
                        }
                    }
                }
            }
        }
        System.out.println("v7 sites " + sites + " themes " + java.util.Arrays.toString(seen) + " shafts " + shafts
                + " themed open " + themedCols + " unreachable " + lost);
        assertTrue(sites > 10);
        for (int th = 1; th <= 7; th++) {
            assertTrue(seen[th] > 0, "theme " + th + " never built");
        }
        assertTrue(lost <= themedCols / 200, "unreachable themed columns: " + lost + " of " + themedCols);
    }
}
