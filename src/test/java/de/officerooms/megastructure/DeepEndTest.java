package de.officerooms.megastructure;

import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import java.util.ArrayDeque;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.51.0: every Poolrooms site of a new world has the Deep End beneath; landing, exit, vault and loot connect by water. */
class DeepEndTest {

    static boolean pass(DeepEnd.Site s, int i) {
        byte k = s.kind[i];
        return (k == DeepEnd.K_WATER || k == DeepEnd.K_LEDGE) && s.ceil[i] > DeepEnd.WL + 1;
    }

    @Test
    void deepEndConnects() {
        GenSettings d = GenSettings.DEFAULT;
        GenSettings g = new GenSettings(d.grid(), d.roomHeights(), d.roomSizes(), d.compositeChance(), d.corridors(), d.stairsPerStorey(),
                d.atria(), d.doors(), d.windows(), d.furnishing(), d.special(), 9);
        int sites = 0;
        int deep = 0;
        int[] rooms = new int[4];
        int noV9 = 0, noWell = 0;
        for (long seed : new long[]{4711L, 42L, 123456789L}) {
            OfficePlanner p = new OfficePlanner(seed, g, -64, 608);
            for (int rx = -25; rx <= 25; rx++) {
                for (int rz = -25; rz <= 25; rz++) {
                    Poolrooms.Site ps = p.pools.site(rx, rz);
                    if (ps == null) {
                        continue;
                    }
                    sites++;
                    DeepEnd.Site s = ps.deep;
                    if (s == null) {
                        if (!ps.v9) noV9++; else if (ps.wellX < 0) noWell++;
                        continue;
                    }
                    deep++;
                    assertEquals(ps.yBase - 30, s.yBase, "band right below the slab");
                    int W = DeepEnd.W;
                    int h = DeepEnd.Site.i(s.holeX, s.holeZ);
                    assertEquals(DeepEnd.K_WATER, s.kind[h]);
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
                            int j = DeepEnd.Site.i(nx, nz);
                            if (!reach[j] && pass(s, j)) {
                                reach[j] = true;
                                q.add(j);
                            }
                        }
                    }
                    int ex = DeepEnd.Site.i(s.exitX + 2, s.exitZ);
                    assertTrue(reach[ex], "exit not reachable at " + rx + "," + rz + " seed " + seed);
                    assertNotNull(s.vault, "no vault at " + rx + "," + rz);
                    assertTrue(reach[DeepEnd.Site.i(s.doorX, s.doorZ + 1)], "vault door not reachable at " + rx + "," + rz + " seed " + seed);
                    for (DeepEnd.Spot c : s.crates) {
                        assertTrue(reach[DeepEnd.Site.i(c.lx(), c.lz())] || !pass(s, DeepEnd.Site.i(c.lx(), c.lz())), "crate");
                    }
                    for (int i = 0; i < W * W; i++) {
                        if (pass(s, i) && s.room[i] >= 0 && s.room[i] < 4) {
                            rooms[s.room[i]]++;
                        }
                    }
                    // the spiral's top step reaches the floor of the drained pool above
                    int top = s.stepTop();
                    int found = 0;
                    for (int r = 0; r < 8; r++) {
                        if (s.shaftPart(r, top).name().startsWith("STEP")) {
                            found++;
                        }
                    }
                    assertEquals(1, found, "one step at the top");
                }
            }
        }
        System.out.println("noV9 " + noV9 + " noWell/exit " + noWell);
        System.out.println("Deep End: " + deep + " of " + sites + " Poolrooms sites, room columns pool/channel/unfinished/arcade "
                + rooms[0] + "/" + rooms[1] + "/" + rooms[2] + "/" + rooms[3]);
        assertTrue(sites > 0);
        assertTrue(deep * 10 >= sites * 8, "Deep End missing under too many sites: " + deep + "/" + sites);
    }
}
