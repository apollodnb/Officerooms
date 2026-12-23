package de.officerooms.special;

import de.officerooms.core.Hashing;
import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import de.officerooms.room.RegionLayout;
import de.officerooms.room.Room;

/**
 * Entscheidet deterministisch, ob ein Büroraum ein Spezialraum ist. Reines Java, ohne Minecraft.
 *
 * <p>Die Wahl hängt nur von Seed, Region und Raumindex ab (eigener Hash-Strom 0x5EC), nicht von der
 * Möbelplanung. Der Rasterer, die Einrichtung, die Dekoration und die Prüfung kommen dadurch immer
 * zum selben Ergebnis.</p>
 */
public final class SpecialRooms {

    private SpecialRooms() {
    }

    public static SpecialType of(OfficePlanner p, int rx, int rz, Room r) {
        if (p.pools.overlaps(rx, rz, r)) {
            return SpecialType.POOLROOMS;
        }
        if (p.hood.overlaps(rx, rz, r)) {
            return SpecialType.NEIGHBOURHOOD;
        }
        if (p.maze.overlaps(rx, rz, r)) {
            return SpecialType.MAZE;
        }
        if (p.hotel.overlaps(rx, rz, r)) {
            return SpecialType.HOTEL;
        }
        if (p.industrial.overlaps(rx, rz, r)) {
            return SpecialType.INDUSTRIAL;
        }
        if (p.fun.overlaps(rx, rz, r)) {
            return SpecialType.LEVEL_FUN;
        }
        if (p.cinema.overlaps(rx, rz, r)) {
            return SpecialType.CINEMA;
        }
        if (p.mall.overlaps(rx, rz, r)) {
            return SpecialType.MALL;
        }
        if (p.lightsOut.overlaps(rx, rz, r)) {
            return SpecialType.LIGHTS_OUT;
        }
        if (r == null || r.kind != Room.Kind.ROOM || r.sealed || r.cells == 0) {
            return SpecialType.NONE;
        }
        GenSettings.Special c = p.cfg.special();
        double u = Hashing.unit(Hashing.hash(p.seed, rx, rz, 0x5EC, r.index));
        // Reihenfolge: seltenster zuerst; die Chancen addieren sich nur bei Räumen, die mehrfach geeignet sind.
        double acc = 0;
        if (r.cells >= c.sculkMinCells()) {
            acc += c.sculkChance();
            if (u < acc) {
                return SpecialType.SCULK_OFFICE;
            }
        }
        if (r.index == oasisIndex(p, rx, rz)) {
            return SpecialType.OASIS;
        }
        if (r.cells >= c.lushMinCells() && r.clear >= c.lushMinClear()) {
            acc += c.lushChance();
            if (u < acc) {
                return SpecialType.LUSH_CAVE;
            }
        }
        if (r.cells >= c.outpostMinCells() && r.storeys == 1) {
            acc += c.outpostChance();
            if (u < acc) {
                return SpecialType.VILLAGER_OUTPOST;
            }
        }
        if (r.cells >= 12 && r.storeys == 1) {
            acc += c.campChance();
            if (u < acc) {
                return SpecialType.ABANDONED_CAMP;
            }
        }
        if (r.cells >= c.waterMinCells() && r.cells <= c.waterMaxCells() && r.storeys == 1) {
            acc += c.waterChance();
            if (u < acc) {
                return SpecialType.WATER_OFFICE;
            }
        }
        // 0.29.0: curiosities, new worlds only (content_version 1), single storey, ordinary entrances
        if (p.cfg.modern() && r.storeys == 1 && r.cells >= 6 && !darkStorey(p, r.bottom)) {
            SpecialType[] t = {SpecialType.ARCADE, SpecialType.RAIN_ROOM, SpecialType.COLD_STORAGE, SpecialType.MAIL_ROOM,
                    SpecialType.CANTEEN, SpecialType.LAST_MEETING};
            int[] minCells = {12, 8, 6, 8, 16, 10};
            for (int k = 0; k < t.length; k++) {
                if (r.cells >= minCells[k]) {
                    acc += CURIO[k];
                    if (u < acc) {
                        return t[k];
                    }
                }
            }
        }
        if (r.bottom == 0 && r.storeys == 1 && r.cells >= 4) {
            acc += c.exitChance();
            if (u < acc) {
                return SpecialType.EXIT_ROOM;
            }
        }
        // 0.42.0: departure gates (content version 2), after everything else so no older pick changes
        if (p.cfg.v2() && r.storeys == 1 && r.cells >= 12 && !darkStorey(p, r.bottom)) {
            acc += GATE_CHANCE;
            if (u < acc) {
                return SpecialType.DEPARTURE_GATE;
            }
        }
        // 0.49.0: safe rooms (content version 8), own hash stream: a warm break room, a survivors' camp
        if (p.cfg.v8() && r.storeys == 1 && r.cells >= 8) {
            double v = Hashing.unit(Hashing.hash(p.seed, rx, rz, 0x5AFE, r.index));
            if (v < SAFE_CHANCE && !darkStorey(p, r.bottom)) {
                return SpecialType.SAFE_ROOM;
            }
            if (v >= SAFE_CHANCE && v < SAFE_CHANCE + CAMP_CHANCE && r.cells >= 12) {
                return SpecialType.SURVIVOR_CAMP;
            }
        }
        // 0.46.0: new room types (content version 5), own hash stream, about a third of the remaining rooms
        if (p.cfg.v5() && !darkStorey(p, r.bottom) && r.cells >= 6) {
            double v = Hashing.unit(Hashing.hash(p.seed, rx, rz, 0x5EE, r.index));
            if (v < NEW_ROOMS * (p.cfg.v15() ? 0.55 : 1)) {              // 0.57.0: more ordinary offices
                return newRoom(r, Hashing.unit(Hashing.hash(p.seed, rx, rz, 0x5EF, r.index)));
            }
        }
        return SpecialType.NONE;
    }

    /** 0.49.0: share of rooms that become a warm break room / a survivors' camp. */
    public static double SAFE_CHANCE = 0.006;
    public static double CAMP_CHANCE = 0.004;

    /** 0.46.0: share of ordinary rooms that become one of the new room types. */
    public static double NEW_ROOMS = 0.33;

    static SpecialType newRoom(Room r, double v) {
        SpecialType[] t = {SpecialType.LECTURE_HALL, SpecialType.PRESENTATION_HALL, SpecialType.LAB, SpecialType.MEETING_SUITE,
                SpecialType.LOBBY, SpecialType.SERVER_HALL};
        int[] w = {r.cells >= 20 && r.clear >= 6 ? 4 : 0, r.cells >= 14 ? 2 : 0, r.cells <= 30 ? 3 : 0, r.cells <= 36 ? 4 : 0,
                r.cells >= 8 ? 3 : 0, r.cells >= 10 ? 2 : 0};
        int total = 0;
        for (int x : w) {
            total += x;
        }
        if (total == 0) {
            return SpecialType.MEETING_SUITE;
        }
        int k = (int) (v * total);
        for (int i = 0; i < t.length; i++) {
            k -= w[i];
            if (k < 0) {
                return t[i];
            }
        }
        return SpecialType.MEETING_SUITE;
    }

    /** 0.42.0: chance per suitable room for a departure gate to the SS Fun =) (config: [ss_fun] gateChance). */
    public static double GATE_CHANCE = 0.0025;

    /**
     * 0.29.0: chance per suitable room for arcade, rain room, cold storage, mail room, canteen and last meeting (in
     * this order). Defaults here; the common config ([curiosities]) overrides them on load. Changing them in a world
     * that is already explored can leave half rooms at the edge of explored areas.
     */
    public static final double[] CURIO = {0.003, 0.006, 0.008, 0.008, 0.008, 0.01};

    private static final java.util.Map<Long, Integer> OASIS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Oase: höchstens eine pro Region (160 × 160 Blöcke, dadurch immer großer Abstand), mit Chance
     * {@code oasisRegionChance}. Gewählt wird ein hoher Raum (lichte Höhe ≥ 9) mit 30–64 Zellen, dessen
     * Grundriss höchstens 8 × 8 Zellen (32 × 32 Blöcke) groß ist. -1 = keine Oase in dieser Region.
     */
    static int oasisIndex(OfficePlanner p, int rx, int rz) {
        long key = p.seed * 31 + (((long) rx) << 32 ^ (rz & 0xFFFFFFFFL));
        if (OASIS.size() > 4096) {
            OASIS.clear();
        }
        return OASIS.computeIfAbsent(key, k -> {
            if (Hashing.unit(Hashing.hash(p.seed, rx, rz, 0x0A515)) >= p.cfg.special().oasisRegionChance()) {
                return -1;
            }
            RegionLayout l = p.layout(rx, rz);
            java.util.List<Room> cand = new java.util.ArrayList<>();
            for (Room r : l.rooms) {
                if (r.kind != Room.Kind.ROOM || r.sealed || r.clear < 9 || r.cells < 30 || r.cells > 64) {
                    continue;
                }
                int[] b = l.bounds(r, r.bottom);
                if (b[2] - b[0] + 1 > 8 || b[3] - b[1] + 1 > 8) {
                    continue;
                }
                cand.add(r);
            }
            if (cand.isEmpty()) {
                return -1;
            }
            return cand.get((int) (Hashing.unit(Hashing.hash(p.seed, rx, rz, 0x0A516)) * cand.size())).index;
        });
    }

    /** Spezialtyp des Raums an einer Rasterzelle (oder NONE). */
    public static SpecialType at(OfficePlanner p, int rx, int rz, int s, int ux, int uz) {
        RegionLayout l = p.layout(rx, rz);
        if (s < 0 || s >= l.storeys || ux < 0 || uz < 0 || ux >= l.ru || uz >= l.ru) {
            return SpecialType.NONE;
        }
        return of(p, rx, rz, l.room(s, ux, uz));
    }

    /** True, wenn das Geschoss zu den vollständig dunklen untersten Ebenen gehört. */
    public static boolean darkStorey(OfficePlanner p, int s) {
        return s < p.cfg.special().darkBottomStoreys();
    }
}
