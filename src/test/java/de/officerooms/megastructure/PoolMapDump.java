package de.officerooms.megastructure;

import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

/** Debug: top-down maps of a few v7 Poolrooms sites (only with -Dpooldump=1). */
class PoolMapDump {
    @Test
    void dump() throws Exception {
        if (System.getenv("POOLDUMP") == null) {
            return;
        }
        var json = com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/data/office_rooms/dimension/office_rooms.json")))
                .getAsJsonObject().getAsJsonObject("generator").get("settings");
        GenSettings g = de.officerooms.worldgen.GenSettingsCodec.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        long seed = new net.minecraft.world.level.levelgen.XoroshiroRandomSource(4711L).forkPositional()
                .fromHashOf(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("office_rooms", "office_layout")).forkPositional().at(0, 0, 0).nextLong();
        OfficePlanner p = new OfficePlanner(seed, g, -64, 608);
        if (System.getenv("POOLDUMP").equals("stairs")) {
            int[] shown = new int[4];
            for (de.officerooms.room.Room r : p.layout(0, 0).rooms) {
                if (r.kind == de.officerooms.room.Room.Kind.STAIRS && shown[r.stairStyle]++ < 2) {
                    System.out.println("stair style " + r.stairStyle + " dir " + r.stairDir + " cell " + r.stairX + "," + r.stairZ
                            + " world " + (r.stairX * p.unit) + " " + p.floorY(r.bottom) + " " + (r.stairZ * p.unit));
                }
            }
            return;
        }
        if (System.getenv("POOLDUMP").equals("scan")) {
            for (int rx = -12; rx <= 12; rx++) {
                for (int rz = -12; rz <= 12; rz++) {
                    Poolrooms.Site s = p.pools.site(rx, rz);
                    if (s == null) {
                        continue;
                    }
                    for (int i = 0; i < Poolrooms.W * Poolrooms.W; i++) {
                        if (s.theme[i] == 7) {
                            System.out.println("box site " + rx + "," + rz + " yBase " + s.yBase + " col " + i % Poolrooms.W + "," + i / Poolrooms.W
                                    + " world " + (rx * 160 + i % Poolrooms.W) + "," + (rz * 160 + i / Poolrooms.W));
                            break;
                        }
                    }
                }
            }
            return;
        }
        String[] want = System.getenv("POOLDUMP").split(",");
        int n = 0;
        for (int rx = Integer.parseInt(want[0]); rx <= Integer.parseInt(want[0]); rx++) {
            for (int rz = Integer.parseInt(want[1]); rz <= Integer.parseInt(want[1]); rz++) {
                Poolrooms.Site s = p.pools.site(rx, rz);
                if (s == null) {
                    continue;
                }
                int W = Poolrooms.W;
                int sc = 5;
                BufferedImage im = new BufferedImage(W * sc, W * sc, BufferedImage.TYPE_INT_RGB);
                for (int lz = 0; lz < W; lz++) {
                    for (int lx = 0; lx < W; lx++) {
                        int i = Poolrooms.Site.i(lx, lz);
                        int c;
                        byte k = s.kind[i];
                        if (k == Poolrooms.K_OFFICE) c = 0x101010;
                        else if (k == Poolrooms.K_RING) c = 0x404040;
                        else if (k == Poolrooms.K_PILLAR) c = 0xffffff;
                        else if (k == Poolrooms.K_WALL) c = s.archTop[i] > 0 ? 0xb09070 : 0x787878;
                        else if (s.stairK[i] > 0) c = 0xe08020;
                        else if (s.sunTop[i] > 0) c = 0xffe060;
                        else if (s.pool[i] > 0) { int dd = Math.min(10, s.pool[i]); c = ((40) << 16) | ((200 - dd * 14) << 8) | (210 - dd * 10); }
                        else c = s.balcony[i] ? 0xb8b4a8 : 0xd8d4c4;
                        if (s.dark[i] && k != Poolrooms.K_WALL) c = (c >> 2) & 0x3f3f3f;
                        if (s.lights[i]) c = 0xff3030;
                        for (int y = 0; y < sc; y++) for (int x = 0; x < sc; x++) im.setRGB(lx * sc + x, lz * sc + y, c);
                    }
                }
                java.awt.Graphics2D gr = im.createGraphics();
                gr.setColor(java.awt.Color.BLACK);
                for (int k = 0; k < W; k += 10) {
                    gr.drawString(String.valueOf(k), k * sc + 1, 10);
                    gr.drawString(String.valueOf(k), 1, k * sc + 10);
                }
                for (int th = 1; th <= 7; th++) {
                    long sx = 0, sz = 0, c = 0;
                    for (int i = 0; i < W * W; i++) {
                        if (s.theme[i] == th) {
                            sx += i % W;
                            sz += i / W;
                            c++;
                        }
                    }
                    if (c > 0) {
                        System.out.println("theme " + th + " cols " + c + " centroid local " + sx / c + "," + sz / c);
                    }
                }
                gr.setColor(java.awt.Color.MAGENTA);
                gr.fillOval(s.hallX * sc - 6, s.hallZ * sc - 6, 12, 12);
                javax.imageio.ImageIO.write(im, "png", new java.io.File("/home/claude/scratch/poolmap_" + n + ".png"));
                System.out.println("map " + n + " region " + rx + "," + rz + " yBase " + s.yBase + " hall " + s.hallX + "," + s.hallZ);
                n++;
            }
        }
    }
}
