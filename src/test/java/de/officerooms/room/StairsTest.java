package de.officerooms.room;

import de.officerooms.room.structure.BlockKind;
import de.officerooms.room.structure.BlockSampler;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.49.0: about three times as many ways between storeys, all four styles, walkable steps on every one of them. */
class StairsTest {

    static GenSettings with(int version) {
        GenSettings d = GenSettings.DEFAULT;
        return new GenSettings(d.grid(), d.roomHeights(), d.roomSizes(), d.compositeChance(), d.corridors(), d.stairsPerStorey(),
                d.atria(), d.doors(), d.windows(), d.furnishing(), d.special(), version);
    }

    static int[] count(int version) {
        OfficePlanner p = new OfficePlanner(4711L, with(version), -64, 608);
        int[] n = new int[5];
        for (int rx = 0; rx < 3; rx++) {
            for (int rz = 0; rz < 3; rz++) {
                for (Room r : p.layout(rx, rz).rooms) {
                    if (r.kind == Room.Kind.STAIRS) {
                        n[r.stairStyle]++;
                        n[4]++;
                    }
                }
            }
        }
        return n;
    }

    @Test
    void threeTimesAsManyInAllStyles() {
        int[] old = count(7);
        int[] now = count(8);
        System.out.println("stairs v7 " + java.util.Arrays.toString(old) + " v8 " + java.util.Arrays.toString(now));
        assertTrue(now[4] >= old[4] * 2.5, "not enough new stairs");
        for (int st = 0; st < 4; st++) {
            assertTrue(now[st] > 0, "style " + st + " missing");
        }
    }

    /** Walking along every new stair room, the walking surface never rises by more than one block per step and ends a storey higher. */
    @Test
    void walkable() {
        OfficePlanner p = new OfficePlanner(4711L, with(8), -64, 608);
        BlockSampler sm = new BlockSampler(p);
        int checked = 0;
        for (Room r : p.layout(1, 1).rooms) {
            if (r.kind != Room.Kind.STAIRS || r.stairStyle == 0 || checked > 60) {
                continue;
            }
            checked++;
            int[] dx = {1, 0, -1, 0};
            int[] dz = {0, 1, 0, -1};
            int d = r.stairDir;
            int px = dz[d] != 0 ? 1 : 0;
            int pz = dx[d] != 0 ? 1 : 0;
            int base = p.regionBlocks;
            // start in the middle of the first row's first cell, one block in from the wall
            int x = base + r.stairX * p.unit + 2 + (d == 0 ? -1 : d == 2 ? 1 : 0);
            int z = base + r.stairZ * p.unit + 2 + (d == 1 ? -1 : d == 3 ? 1 : 0);
            int y0 = p.slabY(r.bottom);
            int last = Integer.MIN_VALUE;
            int first = Integer.MIN_VALUE;
            StringBuilder seq = new StringBuilder();
            for (int k = 0; k < r.stairLength * p.unit - 1; k++) {
                int cx = x + dx[d] * k;
                int cz = z + dz[d] * k;
                int top = Integer.MIN_VALUE;
                for (int y = y0; y < y0 + 2 * p.phys; y++) {
                    byte kind = sm.kind(cx, y, cz);
                    if (kind != BlockKind.AIR && kind != BlockKind.STAIR_LIGHT && !BlockKind.isAirLike(kind)) {
                        top = y;
                    }
                }
                seq.append(top - y0).append(' ');
                if (first == Integer.MIN_VALUE) {
                    first = top;
                }
                if (last != Integer.MIN_VALUE) {
                    assertTrue(top - last <= 1 && top - last >= 0, "step of " + (top - last) + " seq " + seq + " in " + r + " style " + r.stairStyle + " at " + k);
                }
                last = top;
            }
            assertTrue(last - first == p.phys, "does not reach the next storey: " + r + " style " + r.stairStyle + " dir " + d + " seq " + seq);
        }
        assertTrue(checked > 5);
    }
}
