package de.officerooms.megastructure;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.45.0: Lights Out layout: gates open, the shift office reachable, the vault only through its door, lamps present. */
class LightsOutLayoutTest {

    private static final LightsOut.Part AIR = LightsOut.Part.AIR;

    private static boolean walk(LightsOut.Site s, int lx, int lz, boolean door) {
        if (lx < 1 || lz < 1 || lx > 159 || lz > 159) {
            return false;
        }
        if (!door && lx == LightsOut.VAULT_DOOR_X && lz == LightsOut.VAULT_DOOR_Z) {
            return false;
        }
        return s.part(lx, 1, lz, false) == AIR && s.part(lx, 2, lz, false) == AIR && s.part(lx, 0, lz, false) != AIR;
    }

    private static Set<Long> reach(LightsOut.Site s, int sx, int sz, boolean door) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{sx, sz});
        seen.add((long) sx * 1000 + sz);
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0];
                int z = c[1] + d[1];
                if (walk(s, x, z, door) && seen.add((long) x * 1000 + z)) {
                    q.add(new int[]{x, z});
                }
            }
        }
        return seen;
    }

    @Test
    void layoutHolds() {
        for (long seed = 1; seed <= 6; seed++) {
            LightsOut.Site s = new LightsOut.Site(3, -2, 20, 100, seed * 7919, false);
            // gates in all four sides
            for (int a = LightsOut.GATE0; a < LightsOut.GATE1; a++) {
                assertEquals(AIR, s.part(LightsOut.FENCE, 1, a, false));
                assertEquals(AIR, s.part(160 - LightsOut.FENCE, 2, a, false));
                assertEquals(AIR, s.part(a, 1, LightsOut.FENCE, false));
                assertEquals(AIR, s.part(a, 2, 160 - LightsOut.FENCE, false));
            }
            assertEquals(LightsOut.Part.FENCE, s.part(LightsOut.FENCE, 1, 40, false));
            // from the walkway through the north gate to the door of the shift office and (through its door) into the vault
            Set<Long> all = reach(s, 80, 5, true);
            assertTrue(all.contains(80L * 1000 + 70), "shift office reachable (seed " + seed + ")");
            assertTrue(all.contains(91L * 1000 + 91), "vault reachable through its door");
            Set<Long> shut = reach(s, 80, 5, false);
            assertFalse(shut.contains(91L * 1000 + 91), "vault sealed without its door");
            // the yard is under the black ceiling and the walkway is roofed
            assertEquals(LightsOut.Part.VOID_CEIL, s.part(40, LightsOut.H - 1, 40, false));
            assertEquals(LightsOut.Part.PERIM_CEIL == s.part(5, LightsOut.PERIM_ROOF, 40, false)
                    || LightsOut.Part.PERIM_LAMP == s.part(5, LightsOut.PERIM_ROOF, 40, false), true);
            assertTrue(s.lamps(160).size() > 40, "lamps in the yard: " + s.lamps(160).size());
            for (int[] l : s.lamps(160)) {
                assertEquals(LightsOut.Part.LAMP, s.part(l[0] - 3 * 160, l[1] - 100, l[2] + 2 * 160, false));
            }
        }
    }
}
