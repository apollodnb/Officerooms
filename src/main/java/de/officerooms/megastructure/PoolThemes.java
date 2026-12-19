package de.officerooms.megastructure;

import static de.officerooms.megastructure.Poolrooms.CEIL;
import static de.officerooms.megastructure.Poolrooms.FLOOR;
import static de.officerooms.megastructure.Poolrooms.H;
import static de.officerooms.megastructure.Poolrooms.K_OPEN;
import static de.officerooms.megastructure.Poolrooms.K_PILLAR;
import static de.officerooms.megastructure.Poolrooms.K_WALL;
import static de.officerooms.megastructure.Poolrooms.M_NONE;
import static de.officerooms.megastructure.Poolrooms.W;

import de.officerooms.core.Hashing;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.48.0 (content version 7): the new Poolrooms halls. Every hall of a site may become one of these building blocks
 * instead of a classic rectangular hall:
 * <ul>
 * <li>{@link #DOME}: a round domed hall with a round pool, a ring of arched niches and an oculus of light; sometimes a
 * ring chamber (a column in the middle, the water around it)</li>
 * <li>{@link #COLUMNS}: a shallow flooded hall of round pillars, curved free-standing walls</li>
 * <li>{@link #OVALS}: dry tiles with oval and kidney-shaped pools, round pillars at their edges</li>
 * <li>{@link #CURVES}: solid tile with curved water passages and round chambers between them</li>
 * <li>{@link #DARK_SEA}: deep water without any light, round pillars rising out of it, a narrow ledge along the walls</li>
 * <li>{@link #ENFILADE}: a row of rooms, one behind the other, the further in the darker</li>
 * </ul>
 * Light shafts (a skylight with a pale beam under it) bring bright patches into the lit halls; tile blocks with a dark
 * doorway stand in some halls. The stairs, the gallery and the labyrinth are never touched.
 */
final class PoolThemes {

    static final byte NONE = 0;
    static final byte DOME = 1;
    static final byte COLUMNS = 2;
    static final byte OVALS = 3;
    static final byte CURVES = 4;
    static final byte DARK_SEA = 5;
    static final byte ENFILADE = 6;
    static final byte BOX = 7;

    private final Poolrooms.Site s;
    private final Hashing.Rng t;
    private final List<int[]> archList;
    private final Map<int[], Byte> theme = new LinkedHashMap<>();          // insertion order: stable generation
    private final Map<int[], List<int[]>> anchors = new LinkedHashMap<>();
    private final boolean[] noLights = new boolean[W * W];
    private final boolean[] carved = new boolean[W * W];
    private final List<int[]> darkSeas = new ArrayList<>();

    PoolThemes(Poolrooms.Site s, Hashing.Rng t, List<int[]> archList) {
        this.s = s;
        this.t = t;
        this.archList = archList;
    }

    boolean themed(int[] l) {
        Byte b = theme.get(l);
        return b != null && b != NONE;
    }

    int maxDepth(int[] l, int md) {
        return switch (theme.getOrDefault(l, NONE)) {
            case DOME -> 7;
            case DARK_SEA -> FLOOR - 1;
            case OVALS -> 4;
            case COLUMNS, CURVES, ENFILADE -> 2;
            default -> md;
        };
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** Picks the building block of every hall: one dome, one dark zone, the rest by weight (a quarter stays classic). */
    void assign(List<int[]> leaves, int[] mazeLeaf) {
        List<int[]> free = new ArrayList<>();
        for (int[] l : leaves) {
            if (l != mazeLeaf) {
                free.add(l);
                anchors.put(l, findAnchors(l));
            }
        }
        int[] dome = null;
        for (int[] l : free) {
            if (minSide(l) >= 30 && (dome == null || minSide(l) > minSide(dome))) {
                dome = l;
            }
        }
        if (dome != null) {
            theme.put(dome, DOME);
        }
        List<int[]> rest = new ArrayList<>();
        for (int[] l : free) {
            if (l != dome) {
                rest.add(l);
            }
        }
        if (!rest.isEmpty()) {
            int[] d = rest.get(t.nextInt(rest.size()));
            boolean enf = maxSide(d) >= 40 && minSide(d) >= 16 && !anchors.get(d).isEmpty() && t.chance(0.5);
            theme.put(d, enf ? ENFILADE : DARK_SEA);
            rest.remove(d);
        }
        for (int[] l : rest) {
            boolean anch = !anchors.get(l).isEmpty();
            int[] w = {24, 22, 20, anch ? 18 : 0, minSide(l) >= 30 ? 8 : 0, 4, anch && maxSide(l) >= 40 ? 5 : 0};
            byte[] th = {NONE, COLUMNS, OVALS, CURVES, DOME, DARK_SEA, ENFILADE};
            int sum = 0;
            for (int x : w) {
                sum += x;
            }
            int r = t.nextInt(sum);
            int k = 0;
            while (r >= w[k]) {
                r -= w[k++];
            }
            theme.put(l, th[k]);
        }
    }

    static int minSide(int[] l) {
        return Math.min(l[2] - l[0], l[3] - l[1]);
    }

    static int maxSide(int[] l) {
        return Math.max(l[2] - l[0], l[3] - l[1]);
    }

    /** Where a hall can be entered: in front of its wall arches and along the gallery walkway. */
    private List<int[]> findAnchors(int[] l) {
        List<int[]> out = new ArrayList<>();
        int x0 = l[0];
        int z0 = l[1];
        int x1 = l[2];
        int z1 = l[3];
        for (int[] ar : archList) {
            boolean vertical = ar[0] == 1;
            int c = ar[1];
            int lo = Math.max(ar[2], vertical ? z0 : x0);
            int hi = Math.min(ar[3], vertical ? z1 : x1);
            if (hi - lo < 2) {
                continue;
            }
            int mid = (lo + hi) / 2;
            if (vertical && (c == x0 - 1 || c == x1)) {
                int ax = c == x0 - 1 ? x0 : x1 - 1;
                if (s.archTop[Poolrooms.Site.i(c, mid)] > 0) {
                    out.add(new int[]{ax, mid});
                }
            } else if (!vertical && (c == z0 - 1 || c == z1)) {
                int az = c == z0 - 1 ? z0 : z1 - 1;
                if (s.archTop[Poolrooms.Site.i(mid, c)] > 0) {
                    out.add(new int[]{mid, az});
                }
            }
        }
        // the gallery walkway (open below the gallery along the outer walls)
        if (x0 == 4) {
            for (int z = z0 + 8; z < z1 - 6; z += 26) {
                out.add(new int[]{7, z});
            }
        }
        if (x1 == W - 3) {
            for (int z = z0 + 8; z < z1 - 6; z += 26) {
                out.add(new int[]{W - 8, z});
            }
        }
        if (z0 == 4) {
            for (int x = x0 + 8; x < x1 - 6; x += 26) {
                out.add(new int[]{x, 7});
            }
        }
        if (z1 == W - 3) {
            for (int x = x0 + 8; x < x1 - 6; x += 26) {
                out.add(new int[]{x, W - 8});
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------------------------------------------------

    /** Builds the halls (after the stairs and the labyrinth, before the light grid and the pool details). */
    void build() {
        for (Map.Entry<int[], Byte> e : theme.entrySet()) {
            int[] l = e.getKey();
            switch (e.getValue()) {
                case DOME -> {
                    if (!dome(l)) {
                        theme.put(l, COLUMNS);
                        columns(l);
                    }
                }
                case COLUMNS -> columns(l);
                case OVALS -> ovals(l);
                case CURVES -> curves(l);
                case DARK_SEA -> darkSea(l);
                case ENFILADE -> {
                    if (!enfilade(l)) {
                        theme.put(l, CURVES);
                        curves(l);
                    }
                }
                default -> {
                }
            }
        }
        // tile blocks with a dark doorway (the bath with the dark door)
        List<int[]> hosts = new ArrayList<>();
        for (Map.Entry<int[], Byte> e : theme.entrySet()) {
            byte b = e.getValue();
            if (b == NONE || b == COLUMNS || b == OVALS) {
                hosts.add(e.getKey());
            }
        }
        hosts.sort((a, b) -> Integer.compare(a[0] * 1000 + a[1], b[0] * 1000 + b[1]));          // HashMap order is not stable
        int boxes = hosts.isEmpty() ? 0 : 1 + t.nextInt(3);
        for (int n = 0; n < boxes; n++) {
            int[] l = hosts.get(t.nextInt(hosts.size()));
            for (int tries = 0; tries < 80 && !darkBox(l); tries++) {
                // try another spot
            }
        }
    }

    /** Last pass after the light grid and the pool details: dark zones, shafts, light in the classic halls. */
    void finish(List<int[]> leaves, int[] mazeLeaf) {
        for (int[] l : leaves) {
            if (l != mazeLeaf && theme.getOrDefault(l, NONE) == NONE) {
                int n = area(l) / 520;
                for (int k = 0; k < n; k++) {
                    shaft(t.range(l[0] + 4, l[2] - 4), t.range(l[1] + 4, l[3] - 4), 2);
                }
            }
        }
        for (int i = 0; i < W * W; i++) {
            if (s.dark[i]) {
                s.sunTop[i] = 0;
                s.lantern[i] = false;
            }
            if (s.sunTop[i] > 0 && (s.slideRole[i] != 0 || s.kind[i] != K_OPEN)) {
                s.sunTop[i] = 0;
            }
            if (s.sunTop[i] > 0) {
                s.lights[i] = false;
                s.deco[i] = 0;
            }
            if (s.dark[i] || noLights[i]) {
                s.lights[i] = false;
            }
        }
        // a few faint lights deep under the dark water, nothing else
        for (int[] l : darkSeas) {
            for (int k = 0, tries = 0; k < 2 && tries < 60; tries++) {
                int lx = t.range(l[0] + 3, l[2] - 3);
                int lz = t.range(l[1] + 3, l[3] - 3);
                int i = Poolrooms.Site.i(lx, lz);
                if (s.kind[i] == K_OPEN && s.pool[i] >= 6) {
                    s.lantern[i] = true;
                    k++;
                }
            }
        }
    }

    /** The open column nearest to (x, z) to arrive on (not in a pillar, a wall or the dark). */
    int[] openNear(int x, int z) {
        for (int r = 0; r < 70; r++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int lx = x + dx;
                    int lz = z + dz;
                    if (lx < 8 || lz < 8 || lx >= W - 8 || lz >= W - 8) {
                        continue;
                    }
                    if (arrival(lx, lz)) {
                        return new int[]{lx, lz};
                    }
                }
            }
        }
        return new int[]{x, z};
    }

    private boolean arrival(int lx, int lz) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int i = Poolrooms.Site.i(lx + dx, lz + dz);
                if (s.kind[i] != K_OPEN || s.ceil[i] < FLOOR + 4 || s.stairK[i] != 0 || s.balcony[i] || s.dark[i] || s.pool[i] > 0
                        || s.maze[i] != M_NONE || s.slideRole[i] != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------------------------

    static int area(int[] l) {
        return (l[2] - l[0]) * (l[3] - l[1]);
    }

    /** Columns the halls must leave alone: gallery walkway, stairs (and next to them), labyrinth. */
    private boolean prot(int lx, int lz) {
        if (lx < 5 || lz < 5 || lx >= W - 4 || lz >= W - 4) {
            return true;
        }
        int i = Poolrooms.Site.i(lx, lz);
        if (s.balcony[i] || s.maze[i] != M_NONE || (s.kind[i] != K_OPEN && !carved[i] && s.theme[i] == NONE)) {
            return true;
        }
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (s.stairK[Poolrooms.Site.i(lx + dx, lz + dz)] != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private void solid(int i) {
        s.kind[i] = K_WALL;
        s.archTop[i] = 0;
        s.pool[i] = 0;
        s.sunTop[i] = 0;
        s.lights[i] = false;
        carved[i] = false;
    }

    private void open(int i, int ceil) {
        s.kind[i] = K_OPEN;
        s.ceil[i] = (byte) Math.min(CEIL, ceil);
    }

    private void pillar(double cx, double cz, double r, int[] l) {
        for (int lz = (int) Math.floor(cz - r); lz <= (int) Math.ceil(cz + r); lz++) {
            for (int lx = (int) Math.floor(cx - r); lx <= (int) Math.ceil(cx + r); lx++) {
                if (lx < l[0] || lz < l[1] || lx >= l[2] || lz >= l[3] || prot(lx, lz)) {
                    continue;
                }
                double dx = lx - cx;
                double dz = lz - cz;
                if (dx * dx + dz * dz <= r * r) {
                    int i = Poolrooms.Site.i(lx, lz);
                    s.kind[i] = K_PILLAR;
                    s.pool[i] = 0;
                    s.sunTop[i] = 0;
                }
            }
        }
    }

    /** A light shaft of size × size columns: a skylight a few blocks above the ceiling, a pale beam down to the floor. */
    private void shaft(int lx, int lz, int size) {
        for (int dz = 0; dz < size; dz++) {
            for (int dx = 0; dx < size; dx++) {
                int x = lx + dx;
                int z = lz + dz;
                if (prot(x, z)) {
                    continue;
                }
                int i = Poolrooms.Site.i(x, z);
                if (s.kind[i] != K_OPEN || s.dark[i]) {
                    continue;
                }
                int c = s.ceil[i];
                int top = Math.min(H - 1, c + (c >= CEIL ? 1 : 3));
                if (top <= c) {
                    continue;
                }
                s.sunTop[i] = (byte) top;
            }
        }
    }

    private void mark(int[] l, byte th) {
        for (int lz = l[1]; lz < l[3]; lz++) {
            for (int lx = l[0]; lx < l[2]; lx++) {
                if (!prot(lx, lz)) {
                    s.theme[Poolrooms.Site.i(lx, lz)] = th;
                }
            }
        }
    }

    // --- dome ------------------------------------------------------------------------------------------------------

    private boolean dome(int[] l) {
        double cx = (l[0] + l[2] - 1) / 2.0;
        double cz = (l[1] + l[3] - 1) / 2.0;
        double rad = Math.min(28, minSide(l) / 2.0 - 6);
        if (rad < 9) {
            return false;
        }
        mark(l, DOME);
        boolean ring = t.chance(0.4);
        boolean dim = t.chance(0.5);
        int wallH = 7;
        int domeH = Math.min(CEIL - FLOOR - wallH - 1, (int) Math.round(rad * 1.05));
        int n = Math.max(6, (int) Math.round(2 * Math.PI * rad / 8));
        double arcLen = 2 * Math.PI * rad / n;
        double hw = 1.9;
        double pr = Math.max(2.6, rad * 0.13);
        for (int lz = l[1]; lz < l[3]; lz++) {
            for (int lx = l[0]; lx < l[2]; lx++) {
                if (prot(lx, lz)) {
                    continue;
                }
                int i = Poolrooms.Site.i(lx, lz);
                double r = Math.hypot(lx - cx, lz - cz);
                s.aged[i] = dim;
                if (r < rad) {
                    open(i, FLOOR + wallH + (int) Math.round(domeH * Math.sqrt(1 - (r / rad) * (r / rad))));
                    noLights[i] = dim;
                    if (ring) {
                        if (r >= rad * 0.24 && r < rad * 0.64) {
                            s.pool[i] = 3;
                        }
                    } else if (r < rad * 0.64) {
                        s.pool[i] = 3;
                    }
                } else if (r < rad + 2) {
                    solid(i);
                    double ang = Math.atan2(lz - cz, lx - cx);
                    double seg = (ang + Math.PI) / (2 * Math.PI) * n;
                    double u = (seg - Math.floor(seg) - 0.5) * arcLen;
                    if (Math.abs(u) < hw) {
                        s.archTop[i] = (byte) (FLOOR + 4 + Math.round(2.2 * Math.sqrt(1 - (u / hw) * (u / hw))));
                    }
                } else {
                    open(i, FLOOR + 8);                                          // the low ambulatory around the dome
                }
            }
        }
        if (ring) {
            pillar(cx, cz, pr, l);
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 4 + k * Math.PI / 2;
                shaft((int) Math.round(cx + Math.cos(a) * rad * 0.43) - 1, (int) Math.round(cz + Math.sin(a) * rad * 0.43) - 1, 2);
            }
        } else {
            shaft((int) Math.round(cx) - 1, (int) Math.round(cz) - 1, 3);         // the oculus
        }
        // light behind every second niche: the arches glow from the ambulatory
        for (int k = 0; k < n; k += 2) {
            double a = (k + 0.5) / n * 2 * Math.PI - Math.PI;
            shaft((int) Math.round(cx + Math.cos(a) * (rad + 3.6)), (int) Math.round(cz + Math.sin(a) * (rad + 3.6)), 1);
        }
        return true;
    }

    // --- round pillars ---------------------------------------------------------------------------------------------

    private void columns(int[] l) {
        mark(l, COLUMNS);
        int c = t.chance(0.5) ? FLOOR + 10 + t.nextInt(5) : CEIL;
        for (int lz = l[1]; lz < l[3]; lz++) {
            for (int lx = l[0]; lx < l[2]; lx++) {
                if (!prot(lx, lz)) {
                    int i = Poolrooms.Site.i(lx, lz);
                    open(i, c);
                    s.pool[i] = 1;
                }
            }
        }
        int sp = t.range(9, 14);
        double[] radii = {2.2, 2.6, 3.2};
        double pr = radii[t.nextInt(radii.length)];
        double ox = t.nextInt(sp) / 2.0;
        double oz = t.nextInt(sp) / 2.0;
        for (double pz = l[1] + 5 + oz; pz < l[3] - 4; pz += sp) {
            for (double px = l[0] + 5 + ox; px < l[2] - 4; px += sp) {
                pillar(px, pz, pr, l);
            }
        }
        // curved free-standing walls, like screens in the water
        int screens = t.range(1, 3);
        for (int k = 0; k < screens; k++) {
            double cx = t.range(l[0] + 8, Math.max(l[0] + 9, l[2] - 8));
            double cz = t.range(l[1] + 8, Math.max(l[1] + 9, l[3] - 8));
            double rad = t.range(6, 10);
            double a0 = t.nextDouble() * 2 * Math.PI;
            double span = Math.toRadians(t.range(100, 160));
            for (int lz = (int) (cz - rad - 2); lz <= cz + rad + 2; lz++) {
                for (int lx = (int) (cx - rad - 2); lx <= cx + rad + 2; lx++) {
                    if (lx < l[0] + 2 || lz < l[1] + 2 || lx >= l[2] - 2 || lz >= l[3] - 2 || prot(lx, lz)) {
                        continue;
                    }
                    double r = Math.hypot(lx - cx, lz - cz);
                    double a = Math.floorMod((long) Math.round(Math.toDegrees(Math.atan2(lz - cz, lx - cx) - a0)), 360L);
                    if (r >= rad && r < rad + 1.3 && Math.toRadians(a) <= span) {
                        int i = Poolrooms.Site.i(lx, lz);
                        if (s.kind[i] == K_OPEN) {
                            solid(i);
                        }
                    }
                }
            }
        }
        int shafts = Math.max(2, area(l) / 220);
        for (int k = 0; k < shafts; k++) {
            shaft(t.range(l[0] + 3, l[2] - 4), t.range(l[1] + 3, l[3] - 4), 2);
        }
    }

    // --- ovals -----------------------------------------------------------------------------------------------------

    private void ovals(int[] l) {
        mark(l, OVALS);
        int c = t.chance(0.5) ? FLOOR + 9 + t.nextInt(4) : CEIL;
        for (int lz = l[1]; lz < l[3]; lz++) {
            for (int lx = l[0]; lx < l[2]; lx++) {
                if (!prot(lx, lz)) {
                    open(Poolrooms.Site.i(lx, lz), c);
                }
            }
        }
        int w = l[2] - l[0];
        int d = l[3] - l[1];
        int k = t.range(2, 5);
        List<double[]> ovals = new ArrayList<>();
        for (int n = 0; n < k; n++) {
            double a = t.range(4, Math.max(5, Math.min(14, (w - 10) / 2)));
            double b = t.range(3, Math.max(4, Math.min(10, (d - 10) / 2)));
            double cx = t.range(l[0] + 5 + (int) Math.min(a, b), Math.max(l[0] + 6 + (int) Math.min(a, b), l[2] - 5 - (int) Math.min(a, b)));
            double cz = t.range(l[1] + 5 + (int) Math.min(a, b), Math.max(l[1] + 6 + (int) Math.min(a, b), l[3] - 5 - (int) Math.min(a, b)));
            double rot = t.nextDouble() * Math.PI;
            ovals.add(new double[]{cx, cz, a, b, rot});
            double co = Math.cos(rot);
            double si = Math.sin(rot);
            for (int lz = (int) (cz - a - 1); lz <= cz + a + 1; lz++) {
                for (int lx = (int) (cx - a - 1); lx <= cx + a + 1; lx++) {
                    if (lx < l[0] + 3 || lz < l[1] + 3 || lx >= l[2] - 3 || lz >= l[3] - 3 || prot(lx, lz)) {
                        continue;
                    }
                    double x = (lx - cx) * co + (lz - cz) * si;
                    double z = -(lx - cx) * si + (lz - cz) * co;
                    if ((x * x) / (a * a) + (z * z) / (b * b) <= 1) {
                        s.pool[Poolrooms.Site.i(lx, lz)] = 2;
                    }
                }
            }
        }
        // round pillars at the water's edge
        for (double[] o : ovals) {
            double per = Math.PI * (o[2] + o[3]);
            int steps = Math.max(3, (int) (per / 9));
            double co = Math.cos(o[4]);
            double si = Math.sin(o[4]);
            for (int n = 0; n < steps; n++) {
                if (!t.chance(0.5)) {
                    continue;
                }
                double ang = 2 * Math.PI * n / steps;
                double x = Math.cos(ang) * o[2];
                double z = Math.sin(ang) * o[3];
                pillar(o[0] + x * co - z * si, o[1] + x * si + z * co, 2.2, l);
            }
        }
        int shafts = Math.max(2, area(l) / 260);
        for (int n = 0; n < shafts; n++) {
            shaft(t.range(l[0] + 3, l[2] - 4), t.range(l[1] + 3, l[3] - 4), 2);
        }
    }

    // --- curved passages -------------------------------------------------------------------------------------------

    private void fill(int[] l, byte th) {
        for (int lz = l[1]; lz < l[3]; lz++) {
            for (int lx = l[0]; lx < l[2]; lx++) {
                if (!prot(lx, lz)) {
                    int i = Poolrooms.Site.i(lx, lz);
                    s.theme[i] = th;
                    solid(i);
                }
            }
        }
    }

    private void carve(int lx, int lz, int ceil, boolean wet, int[] l) {
        if (lx < l[0] || lz < l[1] || lx >= l[2] || lz >= l[3] || prot(lx, lz)) {
            return;
        }
        int i = Poolrooms.Site.i(lx, lz);
        int c = carved[i] ? Math.max(s.ceil[i], ceil) : ceil;
        open(i, c);
        if (!carved[i]) {
            s.pool[i] = 0;
        }
        if (wet) {
            s.pool[i] = 1;
        }
        carved[i] = true;
    }

    private void disc(double cx, double cz, double r, int ceil, boolean wet, int[] l) {
        for (int lz = (int) Math.floor(cz - r); lz <= (int) Math.ceil(cz + r); lz++) {
            for (int lx = (int) Math.floor(cx - r); lx <= (int) Math.ceil(cx + r); lx++) {
                double dx = lx - cx;
                double dz = lz - cz;
                if (dx * dx + dz * dz <= r * r) {
                    carve(lx, lz, ceil, wet, l);
                }
            }
        }
    }

    /** A curved passage from a to b (a quadratic curve bent to one side), its ceiling rising and falling a little. */
    private void path(int[] a, int[] b, boolean wet, double rw, int[] l, boolean slits) {
        double dx = b[0] - a[0];
        double dz = b[1] - a[1];
        double len = Math.max(1, Math.hypot(dx, dz));
        double off = (t.nextDouble() * 2 - 1) * 0.45 * len;
        double mx = (a[0] + b[0]) / 2.0 - dz / len * off;
        double mz = (a[1] + b[1]) / 2.0 + dx / len * off;
        int base = t.range(6, 8);
        double phase = t.nextDouble() * 6;
        int steps = (int) (len * 3) + 2;
        for (int k = 0; k <= steps; k++) {
            double u = k / (double) steps;
            double x = (1 - u) * (1 - u) * a[0] + 2 * (1 - u) * u * mx + u * u * b[0];
            double z = (1 - u) * (1 - u) * a[1] + 2 * (1 - u) * u * mz + u * u * b[1];
            int h = base + (int) Math.round(1.2 * Math.sin(k * 0.05 + phase));
            disc(x, z, rw, FLOOR + h, wet, l);
            if (slits && k % 30 == 15) {
                shaft((int) Math.round(x), (int) Math.round(z), 1);
            }
        }
    }

    /** Joins all points (nearest first, like a spanning tree), plus one loop. */
    private void connect(List<int[]> pts, int[] l, double rw) {
        if (pts.size() < 2) {
            return;
        }
        List<int[]> in = new ArrayList<>();
        List<int[]> out = new ArrayList<>(pts);
        in.add(out.remove(0));
        while (!out.isEmpty()) {
            int[] bi = null;
            int[] bo = null;
            double bd = Double.MAX_VALUE;
            for (int[] p : in) {
                for (int[] q : out) {
                    double d = Math.hypot(p[0] - q[0], p[1] - q[1]);
                    if (d < bd) {
                        bd = d;
                        bi = p;
                        bo = q;
                    }
                }
            }
            path(bi, bo, t.chance(0.65), rw, l, t.chance(0.6));
            in.add(bo);
            out.remove(bo);
        }
        if (pts.size() >= 3) {
            int[] p = pts.get(t.nextInt(pts.size()));
            int[] q = pts.get(t.nextInt(pts.size()));
            if (p != q) {
                path(p, q, t.chance(0.65), rw, l, t.chance(0.6));
            }
        }
    }

    private void curves(int[] l) {
        List<int[]> anch = anchors.get(l);
        if (anch == null || anch.isEmpty()) {
            columns(l);
            return;
        }
        fill(l, CURVES);
        int n = Math.min(6, 2 + area(l) / 900);
        List<int[]> pts = new ArrayList<>(anch);
        List<int[]> rooms = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            int[] p = {t.range(l[0] + 7, Math.max(l[0] + 8, l[2] - 7)), t.range(l[1] + 7, Math.max(l[1] + 8, l[3] - 7))};
            rooms.add(p);
            pts.add(p);
        }
        double rw = 2.2 + t.nextDouble() * 0.8;
        connect(pts, l, rw);
        // round chambers where the passages meet, some with a column in the middle
        for (int[] p : rooms) {
            double r = t.range(4, 7);
            disc(p[0], p[1], r, FLOOR + 9, t.chance(0.5), l);
            if (r >= 5 && t.chance(0.5)) {
                pillar(p[0], p[1], 1.6, l);
            } else {
                shaft(p[0] - 1, p[1] - 1, 2);
            }
        }
    }

    // --- dark sea --------------------------------------------------------------------------------------------------

    private void darkSea(int[] l) {
        mark(l, DARK_SEA);
        darkSeas.add(l);
        int c = t.chance(0.6) ? FLOOR + 8 + t.nextInt(3) : CEIL;
        for (int lz = l[1]; lz < l[3]; lz++) {
            for (int lx = l[0]; lx < l[2]; lx++) {
                if (prot(lx, lz)) {
                    continue;
                }
                int i = Poolrooms.Site.i(lx, lz);
                open(i, c);
                s.dark[i] = true;
                s.aged[i] = true;
                int e = Math.min(Math.min(lx - l[0], l[2] - 1 - lx), Math.min(lz - l[1], l[3] - 1 - lz));
                if (e >= 2) {
                    s.pool[i] = 3;                                               // a narrow ledge along the walls
                }
            }
        }
        int sp = t.range(10, 15);
        double pr = 2.2 + t.nextDouble();
        for (double pz = l[1] + 6 + t.nextInt(4); pz < l[3] - 5; pz += sp) {
            for (double px = l[0] + 6 + t.nextInt(4); px < l[2] - 5; px += sp) {
                pillar(px, pz, pr, l);
            }
        }
        // an island in the middle
        double cx = (l[0] + l[2] - 1) / 2.0;
        double cz = (l[1] + l[3] - 1) / 2.0;
        double ir = Math.min(6, minSide(l) / 6.0);
        if (ir >= 3) {
            for (int lz = (int) (cz - ir); lz <= cz + ir; lz++) {
                for (int lx = (int) (cx - ir); lx <= cx + ir; lx++) {
                    if (!prot(lx, lz) && Math.hypot(lx - cx, lz - cz) <= ir) {
                        int i = Poolrooms.Site.i(lx, lz);
                        s.pool[i] = 0;
                        s.kind[i] = K_OPEN;
                    }
                }
            }
            if (t.chance(0.6)) {
                s.chests.add(new Poolrooms.Chest((int) Math.round(cx), FLOOR + 1, (int) Math.round(cz), "poolrooms", t.nextInt(4)));
            }
        }
    }

    // --- rooms into the dark ---------------------------------------------------------------------------------------

    private boolean enfilade(int[] l) {
        List<int[]> anch = anchors.get(l);
        boolean alongX = l[2] - l[0] >= l[3] - l[1];
        int len = alongX ? l[2] - l[0] : l[3] - l[1];
        int across = alongX ? l[3] - l[1] : l[2] - l[0];
        int rl = t.range(9, 12);
        int n = (len - 4) / (rl + 1);
        int bw = Math.min(t.range(9, 13), across - 6);
        if (anch == null || anch.isEmpty() || n < 3 || bw < 7) {
            return false;
        }
        fill(l, ENFILADE);
        int cm = alongX ? (l[1] + l[3]) / 2 : (l[0] + l[2]) / 2;
        int start = (alongX ? l[0] : l[1]) + 2;
        List<int[]> centres = new ArrayList<>();
        for (int k = 0; k < n; k++) {
            int a0 = start + k * (rl + 1);
            boolean darkRoom = k >= n / 2;
            boolean wet = k % 3 == 1;
            for (int a = a0; a < a0 + rl; a++) {
                for (int b = cm - bw / 2; b < cm - bw / 2 + bw; b++) {
                    int lx = alongX ? a : b;
                    int lz = alongX ? b : a;
                    carve(lx, lz, FLOOR + 7, false, l);
                    if (prot(lx, lz)) {
                        continue;
                    }
                    int i = Poolrooms.Site.i(lx, lz);
                    boolean inner = a >= a0 + 2 && a < a0 + rl - 2 && b >= cm - bw / 2 + 2 && b < cm - bw / 2 + bw - 2;
                    if (wet && inner) {
                        s.pool[i] = 1;
                    }
                    if (darkRoom) {
                        s.dark[i] = true;
                        s.aged[i] = true;
                    }
                }
            }
            // the doorway to the next room: three wide, square, dark behind
            int wa = a0 + rl;
            if (k < n - 1) {
                for (int b = cm - 1; b <= cm + 1; b++) {
                    int lx = alongX ? wa : b;
                    int lz = alongX ? b : wa;
                    if (!prot(lx, lz)) {
                        int i = Poolrooms.Site.i(lx, lz);
                        s.kind[i] = K_WALL;
                        s.archTop[i] = (byte) (FLOOR + 4);
                        s.aged[i] = k + 1 >= n / 2;
                    }
                }
            }
            int ca = a0 + rl / 2;
            centres.add(alongX ? new int[]{ca, cm} : new int[]{cm, ca});
            if (k == 0) {
                int[] c0 = centres.get(0);
                shaft(c0[0] - 1, c0[1] - 1, 2);
            }
        }
        // the last room: something left behind
        int[] last = centres.get(centres.size() - 1);
        if (t.chance(0.6)) {
            s.chests.add(new Poolrooms.Chest(last[0], FLOOR + 1, last[1] + (alongX ? 2 : 0), "poolrooms", t.nextInt(4)));
        }
        if (t.chance(0.5)) {
            s.lecterns.add(new Poolrooms.Lectern(last[0] + (alongX ? 0 : 2), last[1], t.nextInt(16), t.nextInt(4)));
        }
        // passages from every entrance to the nearest room
        for (int[] a : anch) {
            int[] best = centres.get(0);
            for (int[] c : centres) {
                if (Math.hypot(c[0] - a[0], c[1] - a[1]) < Math.hypot(best[0] - a[0], best[1] - a[1])) {
                    best = c;
                }
            }
            path(a, best, false, 2.2, l, false);
        }
        return true;
    }

    // --- tile block with a dark doorway ----------------------------------------------------------------------------

    private boolean darkBox(int[] l) {
        int bw = t.range(7, 10);
        int bd = t.range(7, 10);
        if (l[2] - l[0] < bw + 8 || l[3] - l[1] < bd + 8) {
            return false;
        }
        int x = t.range(l[0] + 4, l[2] - 4 - bw);
        int z = t.range(l[1] + 4, l[3] - 4 - bd);
        for (int lz = z - 1; lz <= z + bd; lz++) {
            for (int lx = x - 1; lx <= x + bw; lx++) {
                int i = Poolrooms.Site.i(lx, lz);
                if (prot(lx, lz) || s.kind[i] != K_OPEN || s.pool[i] > 1 || s.ceil[i] < FLOOR + 7 || s.dark[i]) {
                    return false;
                }
            }
        }
        int side = t.nextInt(4);
        for (int lz = z; lz < z + bd; lz++) {
            for (int lx = x; lx < x + bw; lx++) {
                int i = Poolrooms.Site.i(lx, lz);
                boolean edge = lx == x || lz == z || lx == x + bw - 1 || lz == z + bd - 1;
                s.sunTop[i] = 0;
                if (edge) {
                    solid(i);
                    boolean door = switch (side) {
                        case 0 -> lx == x && Math.abs(lz - (z + bd / 2)) <= 1;
                        case 1 -> lz == z && Math.abs(lx - (x + bw / 2)) <= 1;
                        case 2 -> lx == x + bw - 1 && Math.abs(lz - (z + bd / 2)) <= 1;
                        default -> lz == z + bd - 1 && Math.abs(lx - (x + bw / 2)) <= 1;
                    };
                    if (door) {
                        s.archTop[i] = (byte) (FLOOR + 4);
                    }
                } else {
                    open(i, FLOOR + 5);
                    s.pool[i] = 0;
                    s.dark[i] = true;
                }
                s.theme[i] = BOX;
            }
        }
        // in front of the door: dry
        for (int lz = z - 1; lz <= z + bd; lz++) {
            for (int lx = x - 1; lx <= x + bw; lx++) {
                int i = Poolrooms.Site.i(lx, lz);
                if (s.kind[i] == K_OPEN && s.theme[i] != BOX) {
                    s.pool[i] = 0;
                }
            }
        }
        if (t.chance(0.45)) {
            int cx = side == 0 ? x + bw - 2 : side == 2 ? x + 1 : x + bw / 2;
            int cz = side == 1 ? z + bd - 2 : side == 3 ? z + 1 : z + bd / 2;
            s.chests.add(new Poolrooms.Chest(cx, FLOOR + 1, cz, "poolrooms", side));
        }
        return true;
    }
}
