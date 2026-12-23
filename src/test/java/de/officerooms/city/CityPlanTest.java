package de.officerooms.city;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** 0.52.0: layout of the Endless City. */
class CityPlanTest {

    @Test
    void everyWayOutIsCloseAndTheMixIsRight() {
        for (long seed : new long[]{4711, -99, 7657905887809284474L}) {
            CityPlan p = new CityPlan(seed, false);
            Map<CityPlan.Kind, Integer> n = new EnumMap<>(CityPlan.Kind.class);
            for (int x = -60; x < 60; x++) {
                for (int z = -60; z < 60; z++) {
                    n.merge(p.kind(x, z), 1, Integer::sum);
                }
            }
            System.out.println("city " + seed + ": " + n);
            for (CityPlan.Kind k : new CityPlan.Kind[]{CityPlan.Kind.HOTEL, CityPlan.Kind.CINEMA, CityPlan.Kind.MALL, CityPlan.Kind.OFFICES}) {
                assertTrue(n.get(k) > 14400 / 25 * 8 / 10, k + " too rare: " + n);
                for (int q = -3; q <= 3; q++) {
                    assertNotNull(p.find(k, q * 13, -q * 7, 9), k + " not in reach");
                }
            }
            for (CityPlan.Kind k : new CityPlan.Kind[]{CityPlan.Kind.SUBURB, CityPlan.Kind.MID, CityPlan.Kind.HIGH}) {
                assertTrue(n.get(k) > 14400 / 10, k + " too rare: " + n);
            }
            assertTrue(!n.containsKey(CityPlan.Kind.PLANT) && !n.containsKey(CityPlan.Kind.SCHOOL), "0.53.0 places without content version 11");
        }
    }

    @Test
    void specialPlacesExistAndThePlantIsRare() {
        CityPlan p = new CityPlan(4711, true);
        Map<CityPlan.Kind, Integer> n = new EnumMap<>(CityPlan.Kind.class);
        int stations = 0;
        for (int x = -100; x < 100; x++) {
            for (int z = -100; z < 100; z++) {
                n.merge(p.kind(x, z), 1, Integer::sum);
                stations += p.station(x, z) ? 1 : 0;
                assertTrue(!(p.station(x, z) && p.canal(z)), "station under a canal");
            }
        }
        System.out.println("city 0.53.0: " + n + " stations " + stations);
        for (CityPlan.Kind k : new CityPlan.Kind[]{CityPlan.Kind.SHOPS, CityPlan.Kind.SCHOOL, CityPlan.Kind.HOSPITAL, CityPlan.Kind.BASE, CityPlan.Kind.SKY}) {
            assertTrue(n.getOrDefault(k, 0) > 40000 / 25 / 10, k + " too rare: " + n);
        }
        int plants = n.getOrDefault(CityPlan.Kind.PLANT, 0);
        assertTrue(plants > 5 && plants < 120, "power plants: " + plants);
    }

    @Test
    void arrivalIsOnASuburbanRoadAndTowersAreFound() {
        CityPlan p = new CityPlan(4711, false);
        for (int i = -20; i <= 20; i++) {
            int[] a = p.arrival(i * 531, i * -377);
            assertEquals(CityPlan.G + 1, a[1]);
            assertEquals(CityPlan.Kind.SUBURB, p.kind(CityPlan.cell(a[0]), CityPlan.cell(a[2])));
            int[] t = p.nearestTower(i * 3, i * 5);
            assertEquals(CityPlan.Kind.TOWER, p.kind(t[0], t[1]));
        }
        assertTrue(CityPlan.floorY(CityPlan.T_FLOORS + 2) + 15 < CityChunkGenerator.HEIGHT, "tower mast above the build limit");
    }
}
