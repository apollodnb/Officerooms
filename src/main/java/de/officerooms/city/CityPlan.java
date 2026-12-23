package de.officerooms.city;

import de.officerooms.core.Hashing;

/**
 * 0.52.0: the plan of Level 11, "The Endless City": which city block holds what. Pure Java, a function of seed and
 * coordinates only. Our own interpretation of the Backrooms community's descriptions: an endless western city on a grid,
 * stuck in the daytime, low and suburban in some places and nothing but skyscrapers in others, with gradual transitions.
 *
 * <p>A cell is 64 x 64 blocks: a street strip of 16 blocks along its west and north edge and a building block of 48 x 48.
 * Every {@link #TOWERS} cells stands one landmark tower; the closer to it, the denser and higher the city.</p>
 */
public final class CityPlan {

    public static final int CELL = 64;
    public static final int STREET = 16;
    /** Surface blocks of streets and ground floors; you walk on G + 1. */
    public static final int G = 64;
    /** Storey height (one slab layer, four blocks clear). */
    public static final int FH = 5;
    static final int TOWERS = 14;
    static final int EXITS = 5;

    public enum Kind {
        SUBURB, MID, HIGH, PARK, TOWER, HOTEL, CINEMA, MALL, OFFICES,
        /** 0.53.0. */
        SHOPS, SCHOOL, HOSPITAL, BASE, PLANT, SKY
    }

    static final Kind[] EXIT_KINDS = {Kind.HOTEL, Kind.CINEMA, Kind.MALL, Kind.OFFICES};

    public final long seed;
    /** 0.53.0 (content version 11): shops, school, hospital, base, power plant, canals, subway and the anomalies. */
    public final boolean places;

    public CityPlan(long seed, boolean places) {
        this.seed = seed ^ 0x11C17EL;
        this.places = places;
    }

    public double h(int salt, int a, int b) {
        return Hashing.unit(Hashing.hash(seed, a, b, salt));
    }

    public Hashing.Rng rng(int salt, int a, int b) {
        return new Hashing.Rng(Hashing.hash(seed, a, b, salt, 77));
    }

    public static int cell(int blockCoord) {
        return Math.floorDiv(blockCoord, CELL);
    }

    /** Cell of the landmark tower of the period that contains cell (cx, cz). */
    public int[] towerOf(int px, int pz) {
        return new int[]{px * TOWERS + 4 + (int) (h(1, px, pz) * (TOWERS - 8)), pz * TOWERS + 4 + (int) (h(2, px, pz) * (TOWERS - 8))};
    }

    /** The nearest landmark tower {cx, cz}. */
    public int[] nearestTower(int cx, int cz) {
        int px = Math.floorDiv(cx, TOWERS);
        int pz = Math.floorDiv(cz, TOWERS);
        int[] best = null;
        double bd = 1e9;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int[] t = towerOf(px + dx, pz + dz);
                double d = Math.hypot(t[0] - cx, t[1] - cz);
                if (d < bd) {
                    bd = d;
                    best = t;
                }
            }
        }
        return best;
    }

    double noise(int cx, int cz) {
        double fx = cx / 4.0;
        double fz = cz / 4.0;
        int ix = (int) Math.floor(fx);
        int iz = (int) Math.floor(fz);
        double u = fx - ix;
        double v = fz - iz;
        u = u * u * (3 - 2 * u);
        v = v * v * (3 - 2 * v);
        double a = h(3, ix, iz) + (h(3, ix + 1, iz) - h(3, ix, iz)) * u;
        double b = h(3, ix, iz + 1) + (h(3, ix + 1, iz + 1) - h(3, ix, iz + 1)) * u;
        return a + (b - a) * v;
    }

    /** 0 = suburbs, 1 = downtown. */
    public double density(int cx, int cz) {
        int[] t = nearestTower(cx, cz);
        double d = Math.hypot(t[0] - cx, t[1] - cz);
        return Math.max(0, Math.min(1, 1.1 - d / 6.6 + (noise(cx, cz) - 0.5) * 0.4));
    }

    /** One of the 25 slots of an exit group; the first four hold the ways out, the next ones the places of 0.53.0. */
    private int slot(int cx, int cz) {
        int gx = Math.floorDiv(cx, EXITS);
        int gz = Math.floorDiv(cz, EXITS);
        int i = Math.floorMod(cx, EXITS) + EXITS * Math.floorMod(cz, EXITS);
        int base = (int) (h(4, gx, gz) * 25);
        return Math.floorMod((i - base) * 18, 25);                              // inverse of i = base + 7 k (7 * 18 = 1 mod 25)
    }

    public Kind kind(int cx, int cz) {
        int[] t = nearestTower(cx, cz);
        if (t[0] == cx && t[1] == cz) {
            return Kind.TOWER;
        }
        int k = slot(cx, cz);
        if (k < EXIT_KINDS.length) {
            return EXIT_KINDS[k];
        }
        if (places) {
            int gx = Math.floorDiv(cx, EXITS);
            int gz = Math.floorDiv(cz, EXITS);
            if (k == 4 || k == 5) {
                return Kind.SHOPS;
            }
            if (k == 6 && h(6, gx, gz) < 0.5) {
                return Kind.SCHOOL;
            }
            if (k == 7 && h(7, gx, gz) < 0.5) {
                return Kind.HOSPITAL;
            }
            if (k == 8 && h(8, gx, gz) < 0.2) {
                return Kind.BASE;
            }
            if (k == 9 && h(9, gx, gz) < 0.03) {
                return Kind.PLANT;
            }
            if (k == 10 && h(10, gx, gz) < 0.5) {
                return Kind.SKY;
            }
        }
        if (h(5, cx, cz) < 0.08) {
            return Kind.PARK;
        }
        double d = density(cx, cz);
        return d < 0.3 ? Kind.SUBURB : d < 0.64 ? Kind.MID : Kind.HIGH;
    }

    /** Nearest cell of this kind around (cx, cz) within r cells, or null. */
    public int[] find(Kind kind, int cx, int cz, int r) {
        int[] best = null;
        double bd = 1e9;
        for (int q = 0; q <= r; q++) {
            if (best != null && q > bd) {
                break;
            }
            for (int dx = -q; dx <= q; dx++) {
                for (int dz = -q; dz <= q; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == q && kind(cx + dx, cz + dz) == kind) {
                        double d = Math.hypot(dx, dz);
                        if (d < bd) {
                            bd = d;
                            best = new int[]{cx + dx, cz + dz};
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Where you step out of the haze when you arrive from office coordinates (x, z): {x, y, z} on a suburban street. */
    public int[] arrival(int x, int z) {
        int[] c = find(Kind.SUBURB, cell(x), cell(z), 12);
        if (c == null) {
            c = new int[]{cell(x), cell(z)};
        }
        return new int[]{c[0] * CELL + 8, G + 1, c[1] * CELL + 34};
    }

    // --- 0.53.0: below and between the streets -----------------------------------------------------------------------

    /** A subway line runs under the north-south street of every third column of cells. */
    public boolean line(int cx) {
        return places && Math.floorMod(cx, 3) == 1;
    }

    /** Stations: on every line, every third cell. A service tunnel leads east and west from each of them. */
    public boolean station(int cx, int cz) {
        return line(cx) && Math.floorMod(cz, 3) == 0;
    }

    /** Instead of a road, a canal runs along the east-west street of every ninth row of cells. */
    public boolean canal(int cz) {
        return places && Math.floorMod(cz, 9) == 4;
    }

    /** Road, crosswalk or sidewalk at (lx, lz) of a cell; only for the street strips. */
    public static boolean road(int lx, int lz) {
        boolean sx = lx < STREET && lx >= 3 && lx <= 12;
        boolean sz = lz < STREET && lz >= 3 && lz <= 12;
        return sx || sz;
    }

    public static boolean street(int lx, int lz) {
        return lx < STREET || lz < STREET;
    }

    public static boolean sidewalk(int x, int z) {
        int lx = Math.floorMod(x, CELL);
        int lz = Math.floorMod(z, CELL);
        return street(lx, lz) && !road(lx, lz);
    }

    // --- the landmark tower -----------------------------------------------------------------------------------------
    /** Outer walls of the tower, relative to its cell. */
    public static final int T0 = 20;
    public static final int T1 = 59;
    public static final int T_FLOORS = 44;
    /** The lift goes from the lobby to this storey; the vault is eight storeys further up. */
    public static final int T_LIFT = 32;
    public static final int T_VAULT = T_LIFT + 8;

    public static int floorY(int storey) {
        return G + storey * FH;
    }
}
