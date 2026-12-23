package de.officerooms.megastructure;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.officerooms.megastructure.GrandHotel.P;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** 0.54.0: walks through whole hotels: every corridor, staircase and unlocked room must be reachable on foot. */
class GrandHotelTest {

    static final int W = GrandHotel.W, H = GrandHotel.H;

    static boolean[] walk(GrandHotel g) {
        boolean[] seen = new boolean[W * W * H];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{72, 7, 68});
        seen[(7 * W + 68) * W + 72] = true;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int d = 0; d < 4; d++) {
                int x = c[0] + GrandHotel.DX[d], z = c[2] + GrandHotel.DZ[d];
                if (x < 3 || z < 3 || x > W - 3 || z > W - 3) {
                    continue;
                }
                for (int y = c[1] + 1; y >= Math.max(1, c[1] - 3); y--) {
                    boolean stand = free(g, x, y, z) && free(g, x, y + 1, z) && !free(g, x, y - 1, z);
                    boolean head = y <= c[1] || free(g, c[0], c[1] + 2, c[2]);
                    boolean fall = true;
                    for (int k = y; k <= c[1] + 1; k++) {
                        fall &= free(g, x, k, z);
                    }
                    if (stand && head && fall && !seen[(y * W + z) * W + x]) {
                        seen[(y * W + z) * W + x] = true;
                        q.add(new int[]{x, y, z});
                    }
                }
            }
        }
        return seen;
    }

    static boolean free(GrandHotel g, int x, int y, int z) {
        return y < H && GrandHotel.passable(GrandHotel.part(g.at(x, y, z)));
    }

    @Test
    void everythingCanBeReached() {
        long total = 0, lost = 0, badRooms = 0, roomsN = 0;
        Map<String, Integer> kinds = new TreeMap<>();
        for (int seed = 1; seed <= 25; seed++) {
            long t0 = System.nanoTime();
            GrandHotel g = new GrandHotel(seed * 7919L, 3, -2, seed % 2 == 0 ? 12 : W - 12 - 9, seed % 3 == 0 ? 12 : W - 12 - 9);
            long ms = (System.nanoTime() - t0) / 1000000;
            boolean[] seen = walk(g);
            StringBuilder sb = new StringBuilder("hotel " + seed + ":");
            for (int lv = 0; lv < GrandHotel.STOREYS; lv++) {
                int n = 0, miss = 0;
                for (int z = 3; z <= W - 3; z++) {
                    for (int x = 3; x <= W - 3; x++) {
                        if (g.mask[lv][GrandHotel.i(x, z)] != 1 || g.step[lv][GrandHotel.i(x, z)] != 0) {
                            continue;
                        }
                        int y = g.walk(x, z, lv);
                        if (!free(g, x, y, z)) {
                            continue;
                        }
                        n++;
                        miss += seen[(y * W + z) * W + x] ? 0 : 1;
                    }
                }
                total += n;
                lost += miss;
                sb.append(" L").append(lv).append(' ').append(n).append('/').append(miss).append(" st").append(g.stairCount(lv));
            }
            int bad = 0;
            for (GrandHotel.Room q : g.rooms) {
                kinds.merge(q.kind, 1, Integer::sum);
                if (q.kind.equals("locked")) {
                    continue;
                }
                roomsN++;
                boolean any = false;
                for (int u = 0; u < q.w; u++) {
                    for (int d = 0; d < q.d; d++) {
                        any |= seen[((q.lv * 6 + q.h + 1) * W + q.z(u, d)) * W + q.x(u, d)];
                    }
                }
                bad += any ? 0 : 1;
            }
            badRooms += bad;
            System.out.println(sb + " rooms " + g.rooms.size() + " bad " + bad + " ms " + ms);
            for (int lv = 0; lv < GrandHotel.STOREYS - 1; lv++) {
                assertTrue(g.stairCount(lv) >= 2, "too few stairs on level " + lv);
            }
            // the vault door is reachable
            int dx = (seed % 2 == 0 ? 12 : W - 21) + 4, dz = (seed % 3 == 0 ? 12 : W - 21) + 9;
            assertTrue(seen[(W + dz) * W + dx], "vault door");
        }
        System.out.println("total " + total + " lost " + lost + " rooms " + roomsN + " bad " + badRooms + " " + kinds);
        assertTrue(lost < total / 2000, "unreachable corridor cells: " + lost + " of " + total);
        assertTrue(badRooms < roomsN / 200, "unreachable rooms: " + badRooms + " of " + roomsN);
    }

    @Test
    void draw() throws Exception {
        if (System.getenv("HOTELDUMP") == null) {
            return;
        }
        GrandHotel g = new GrandHotel(7919L, 3, -2, 12, 12);
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(W * 3 * 3 + 20, W * 3 * 3 + 20, java.awt.image.BufferedImage.TYPE_INT_RGB);
        for (int lv = 0; lv < 9; lv++) {
            for (int z = 0; z < W; z++) {
                for (int x = 0; x < W; x++) {
                    int m = g.mask[lv][GrandHotel.i(x, z)];
                    int h = g.height[lv][GrandHotel.i(x, z)];
                    int c = m == 1 ? g.step[lv][GrandHotel.i(x, z)] != 0 ? 0xFF4040 : new int[]{0x909090, 0xC0C0C0, 0xFFFFFF}[h] : m == 3 ? 0x806040 : m == 4 ? new int[]{0x204060, 0x305080, 0x4060A0}[h] : m == 5 ? 0xE0C020 : 0x101010;
                    for (int k = 0; k < 9; k++) {
                        im.setRGB((lv % 3) * (W * 3 + 10) + x * 3 + k % 3, (lv / 3) * (W * 3 + 10) + z * 3 + k / 3, c);
                    }
                }
            }
        }
        javax.imageio.ImageIO.write(im, "png", new java.io.File("build/grand_hotel.png"));
    }
}
