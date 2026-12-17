package de.officerooms.room;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** 0.46.0: new worlds have about 2.5x as many atria and more high rooms. */
class AtriaCountTest {

    private static GenSettings cfg(int v) {
        GenSettings d = GenSettings.DEFAULT;
        return new GenSettings(d.grid(), d.roomHeights(), d.roomSizes(), d.compositeChance(), d.corridors(), d.stairsPerStorey(),
                d.atria(), d.doors(), d.windows(), d.furnishing(), d.special(), v);
    }

    @Test
    void moreAtriaAndHighRooms() {
        int[] atria = new int[2];
        int[] high = new int[2];
        int[] rooms = new int[2];
        for (int k = 0; k < 2; k++) {
            OfficePlanner p = new OfficePlanner(7657905887809284474L, cfg(k == 0 ? 4 : 5), -64, 608);
            for (int rx = -3; rx <= 3; rx++) {
                for (int rz = -3; rz <= 3; rz++) {
                    RegionLayout l = p.layout(rx, rz);
                    atria[k] += l.atria.size();
                    for (Room r : l.rooms) {
                        if (r.kind == Room.Kind.ROOM) {
                            rooms[k]++;
                            if (r.clear >= 5) {
                                high[k]++;
                            }
                        }
                    }
                }
            }
        }
        System.out.println("[Atria] v4 " + atria[0] + ", v5 " + atria[1] + "; high rooms v4 " + high[0] + "/" + rooms[0] + ", v5 " + high[1] + "/" + rooms[1]);
        assertTrue(atria[1] >= atria[0] * 2.3);
        assertTrue(high[1] > high[0] * 2);
    }
}
