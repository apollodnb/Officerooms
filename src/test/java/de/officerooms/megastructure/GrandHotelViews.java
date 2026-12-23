package de.officerooms.megastructure;

import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/** Dev aid (HOTELVIEWS=1): viewpoints "name lx off lz yaw" of the first grand hotel of the dev world -> build/hotel_views.txt. */
class GrandHotelViews {

    static final int[] YAW = {-90, 0, 90, 180};

    @Test
    void dump() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(System.getenv("HOTELVIEWS") != null);
        var json = com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/office_rooms/dimension/office_rooms.json")))
                .getAsJsonObject().getAsJsonObject("generator").get("settings");
        GenSettings s = de.officerooms.worldgen.GenSettingsCodec.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        long seed = new net.minecraft.world.level.levelgen.XoroshiroRandomSource(4711L).forkPositional()
                .fromHashOf(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("office_rooms", "office_layout")).forkPositional().at(0, 0, 0).nextLong();
        OfficePlanner p = new OfficePlanner(seed, s, -64, 608);
        Hotel.Site h = p.hotel.site(0, -3);
        GrandHotel g = h.grand();
        List<String> out = new ArrayList<>();
        out.add("vault " + (h.vx + 4) + " 1 " + (h.vz + 11) + " 180");
        out.add("vaultin " + (h.vx + 4) + " 1 " + (h.vz + 6) + " 180");
        out.add("origin 0 " + h.yBase + " " + -3 * p.regionBlocks);
        Map<String, Integer> n = new TreeMap<>();
        for (GrandHotel.Room q : g.rooms) {
            int k = n.merge(q.kind, 1, Integer::sum);
            if (k == 4 || k == 24 || k == 44) {
                int v = Math.min(q.d - 1, 0);
                out.add(q.kind + k + " " + q.x(q.u0, v) + " " + (q.lv * 6 + q.h + 1) + " " + q.z(q.u0, v) + " " + YAW[q.dir] + " size " + q.w + "x" + q.d);
            }
        }
        for (GrandHotel.Extra e : g.extras()) {
            int k = n.merge("x" + e.kind(), 1, Integer::sum);
            if (k % 40 == 3 && k < 90) {
                out.add("x" + e.kind() + k + " " + (e.x() + GrandHotel.DX[e.dir()]) + " " + (e.y() - 1) + " " + (e.z() + GrandHotel.DZ[e.dir()]) + " " + YAW[(e.dir() + 2) & 3] + " " + e.a() + "/" + e.b());
            }
        }
        for (int lv = 1; lv < 9; lv++) {
            int best = 0;
            String b = "";
            for (int x = 4; x < 156; x += 1) {
                for (int z = 4; z < 156; z += 1) {
                    for (int d = 0; d < 4; d++) {
                        int len = 0;
                        while (len < 60 && g.walk(x + GrandHotel.DX[d] * len, z + GrandHotel.DZ[d] * len, lv) >= 0
                                && (x + GrandHotel.DX[d] * len < 50 || x + GrandHotel.DX[d] * len > 109 || lv > 3)) {
                            len++;
                        }
                        if (len > best) {
                            best = len;
                            b = x + " " + g.walk(x, z, lv) + " " + z + " " + YAW[d];
                        }
                    }
                }
            }
            out.add("corr" + lv + " " + b + " len " + best);
        }
        int st = 0;
        for (int y = 7; y < 50; y++) {
            for (int x = 4; x < 156; x++) {
                for (int z = 4; z < 156; z++) {
                    int c = g.at(x, y, z);
                    if (GrandHotel.part(c) == GrandHotel.P.STAIR && (x < 50 || x > 109 || z < 54) && st++ % 137 == 5 && st < 1400) {
                        int d = c & 3;
                        out.add("stair" + st + " " + (x - 2 * GrandHotel.DX[d]) + " " + y + " " + (z - 2 * GrandHotel.DZ[d]) + " " + YAW[d]);
                    }
                }
            }
        }
        Files.write(Path.of("build/hotel_views.txt"), out);
    }
}
