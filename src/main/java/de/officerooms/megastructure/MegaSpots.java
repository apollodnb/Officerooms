package de.officerooms.megastructure;

import de.officerooms.room.OfficePlanner;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.57.0: named places inside the rebuilt megastructures (hotel, cinema, mall), for {@code /officerooms goto} and
 * {@code /officerooms locate}. Coordinates are local to the region: x, blocks above the lowest floor, z.
 */
public final class MegaSpots {

    /** Label and fixed local position, or a null position for places that are looked up in the plan of the building. */
    private record Spot(char kind, String label, int[] at) {
    }

    private static final Map<String, Spot> SPOTS = new LinkedHashMap<>();

    static {
        int dx = (GrandHotel.DX0 + GrandHotel.DX1) / 2, dz = (GrandHotel.DZ0 + GrandHotel.DZ1) / 2;
        h("hotel_lobby", "Hotel lobby", 72, 7, 68);
        h("hotel_dining_hall", "Hotel dining hall", dx, 7, dz);
        h("hotel_cellar", "Hotel cellar", dx, 1, dz);
        for (String k : new String[]{"library", "lounge", "salon", "guest", "bath", "linen", "phone"}) {
            SPOTS.put("hotel_" + k, new Spot('h', "Hotel " + k + (k.equals("guest") || k.equals("linen") || k.equals("bath") || k.equals("phone") ? " room" : ""), null));
        }
        c("cinema_lobby", "Cinema lobby", 80, 1, 84);
        c("cinema_box_office", "Cinema box office", 80, 1, 73);
        c("cinema_great_hall", "Cinema: the great hall", 80, 1, GrandCinema.z(true, 12));
        c("cinema_old_palace", "Cinema: the hall of 1931", 40, 1, GrandCinema.z(false, 10));
        c("cinema_tea_room", "Cinema tea room", 16, 25, GrandCinema.z(false, 12));
        SPOTS.put("cinema_projection", new Spot('c', "Cinema projection room", null));
        m("mall_entrance", "Mall: main entrance", 80, 1, 152);
        m("mall_fountain", "Mall: fountain", 80, 1, 88);
        m("mall_carousel", "Mall: carousel", 80, 1, 131);
        m("mall_guard_room", "Mall: guard room with the cameras", GrandMall.CONSOLE[0], 1, GrandMall.CONSOLE[2] + 1);
        m("mall_food_court", "Mall: food court", 80, 1, 36);
        for (int q = 0; q < 4; q++) {
            String n = GrandMall.STORES[q];
            m("mall_" + n.toLowerCase(java.util.Locale.ROOT), "Mall: department store " + n, (q & 1) == 0 ? 63 - 22 - 3 : 97 + 22 + 3, 1, q < 2 ? 63 - 22 - 3 : 97 + 22 + 3);
        }
    }

    private MegaSpots() {
    }

    private static void h(String id, String label, int x, int y, int z) {
        SPOTS.put(id, new Spot('h', label, new int[]{x, y, z}));
    }

    private static void c(String id, String label, int x, int y, int z) {
        SPOTS.put(id, new Spot('c', label, new int[]{x, y, z}));
    }

    private static void m(String id, String label, int x, int y, int z) {
        SPOTS.put(id, new Spot('m', label, new int[]{x, y, z}));
    }

    public static List<String> names() {
        return List.copyOf(SPOTS.keySet());
    }

    public static boolean has(String id) {
        return SPOTS.containsKey(id);
    }

    public static String label(String id) {
        return SPOTS.get(id).label;
    }

    /** World position {x, y, z} of the place in region (rx, rz), or null if that region has no such (rebuilt) building. */
    public static int[] at(OfficePlanner p, String id, int rx, int rz) {
        Spot s = SPOTS.get(id);
        int[] a = s.at;
        int y0;
        if (s.kind == 'h') {
            Hotel.Site h = p.hotel.site(rx, rz);
            if (h == null || !h.isGrand) {
                return null;
            }
            y0 = h.yBase;
            if (a == null) {
                String kind = id.substring(6);
                for (GrandHotel.Room q : h.grand().rooms) {
                    if (q.kind.equals(kind)) {
                        a = new int[]{q.x(q.u0, 0), q.lv * 6 + q.h + 1, q.z(q.u0, 0)};
                        break;
                    }
                }
            }
        } else if (s.kind == 'c') {
            Cinema.Site c = p.cinema.site(rx, rz);
            if (c == null || !c.isGrand) {
                return null;
            }
            y0 = c.yBase;
            if (a == null) {
                for (GrandCinema.Extra e : c.grand().extras) {
                    if (e.kind().equals("beam")) {
                        a = new int[]{e.x() + 1, e.y() - 1, e.z() + (e.dir() == 3 ? 1 : -1)};
                        break;
                    }
                }
            }
        } else {
            Mall.Site m = p.mall.site(rx, rz);
            if (m == null || !m.isGrand) {
                return null;
            }
            y0 = m.yBase;
        }
        return a == null ? null : new int[]{rx * p.regionBlocks + a[0], y0 + a[1], rz * p.regionBlocks + a[2]};
    }
}
