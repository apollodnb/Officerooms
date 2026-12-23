package de.officerooms.megastructure;

import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Dev aid (CINEVIEWS=1): halls of the cinema at region (1, -1) of the dev world -> build/cine_views.txt. */
class GrandCinemaViews {

    @Test
    void dump() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(System.getenv("CINEVIEWS") != null);
        var json = com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/office_rooms/dimension/office_rooms.json")))
                .getAsJsonObject().getAsJsonObject("generator").get("settings");
        GenSettings s = de.officerooms.worldgen.GenSettingsCodec.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
        long seed = new net.minecraft.world.level.levelgen.XoroshiroRandomSource(4711L).forkPositional()
                .fromHashOf(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("office_rooms", "office_layout")).forkPositional().at(0, 0, 0).nextLong();
        OfficePlanner p = new OfficePlanner(seed, s, -64, 608);
        Cinema.Site c = p.cinema.site(1, -1);
        List<String> out = new ArrayList<>();
        out.add("origin " + p.regionBlocks + " " + c.yBase + " " + -p.regionBlocks);
        for (GrandCinema.Hall h : c.grand().halls) {
            out.add(h.toString());
        }
        Files.write(Path.of("build/cine_views.txt"), out);
    }
}
