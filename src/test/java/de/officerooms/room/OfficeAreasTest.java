package de.officerooms.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.officerooms.atrium.Atrium;
import de.officerooms.furnish.Decor;
import de.officerooms.furnish.FurnishingPlanner;
import de.officerooms.furnish.Item;
import de.officerooms.furnish.Placement;
import de.officerooms.furnish.RoomFurnisher;
import de.officerooms.room.connection.Openings;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** 0.57.0 (content version 15): areas with one wall colour, more offices, windows, deep atriums; every vault holds its artifact. */
class OfficeAreasTest {

    private static OfficePlanner planner(int v) {
        GenSettings d = GenSettings.DEFAULT;
        return new OfficePlanner(7657905887809284474L, new GenSettings(d.grid(), d.roomHeights(), d.roomSizes(), d.compositeChance(), d.corridors(),
                d.stairsPerStorey(), d.atria(), d.doors(), d.windows(), d.furnishing(), d.special(), v), -64, 608);
    }

    @Test
    void neighbouringAreasDifferAndOlderWorldsKeepTheirTables() {
        OfficePlanner p = planner(15);
        for (int x = -200; x < 200; x += 20) {
            for (int z = -200; z < 200; z += 20) {
                for (int s = 0; s < 40; s += 4) {
                    int k = Zones.sector(p, x, z, s);
                    assertTrue(k >= 0 && k < 4);
                    assertNotEquals(k, Zones.sector(p, x + 20, z, s));
                    assertNotEquals(k, Zones.sector(p, x, z + 20, s));
                    assertNotEquals(k, Zones.sector(p, x, z, s + 4));
                    assertEquals(k, Zones.sector(p, x + 19, z + 19, s + 3));
                }
            }
        }
        GenSettings old = planner(14).cfg;
        assertEquals(GenSettings.DEFAULT.roomSizes(), old.roomSizes());
        assertEquals(GenSettings.DEFAULT.atria(), old.atria());
        assertEquals(GenSettings.DEFAULT.furnishing(), old.furnishing());
        assertSame(old, old.tuned());
    }

    @Test
    void moreOfficesWindowsAndDeepAtriums() {
        int[] offices = new int[2], rooms = new int[2], windows = new int[2], atria = new int[2], deep = new int[2], open = new int[2];
        Map<Integer, Integer> decor = new HashMap<>();
        for (int k = 0; k < 2; k++) {
            OfficePlanner p = planner(k == 0 ? 14 : 15);
            FurnishingPlanner fp = new FurnishingPlanner(p);
            for (int rx = 5; rx <= 6; rx++) {
                for (int rz = 5; rz <= 6; rz++) {
                    RegionLayout l = p.layout(rx, rz);
                    windows[k] += p.plan(rx, rz).windows;
                    atria[k] += l.atria.size();
                    for (Atrium a : l.atria) {
                        deep[k] += a.cls.equals("deep") || a.cls.equals("abyss") ? 1 : 0;
                    }
                    for (Room r : l.rooms) {
                        if (r.kind != Room.Kind.ROOM && r.kind != Room.Kind.CORRIDOR || r.sealed || r.cells == 0 || r.bottom < 40 || r.bottom > 60) {
                            continue;
                        }
                        RoomFurnisher.Result q = fp.room(rx, rz, r);
                        if (r.kind == Room.Kind.ROOM) {
                            rooms[k]++;
                            offices[k] += q.type() == de.officerooms.furnish.RoomType.STANDARD_OFFICE ? 1 : 0;
                            open[k] += q.type() == de.officerooms.furnish.RoomType.OPEN_OFFICE ? 1 : 0;
                        }
                        Set<Long> taken = new HashSet<>();
                        for (Placement pl : q.placements()) {
                            if (pl.item() == Item.DECOR) {
                                if (k == 1) {
                                    decor.merge(pl.variant() >= Decor.SIGN ? Decor.SIGN + (pl.variant() & 15) : pl.variant(), 1, Integer::sum);
                                }
                                if (k == 0) {
                                    assertTrue(pl.variant() < Decor.LETTER_TRAY, "0.57 pieces in an older world");
                                }
                                if (pl.variant() >= Decor.COLUMN_BASE && pl.variant() <= Decor.COLUMN_TOP) {
                                    assertTrue(taken.add(((long) pl.x() << 40) ^ ((long) (pl.y() & 0xFFFF) << 24) ^ (pl.z() & 0xFFFFFF)), "column twice");
                                }
                            }
                        }
                    }
                }
            }
        }
        System.out.println("[Offices] v14/v15: offices " + offices[0] + "/" + rooms[0] + " -> " + offices[1] + "/" + rooms[1] + ", open plan " + open[0] + " -> " + open[1]
                + ", windows " + windows[0] + " -> " + windows[1] + ", atriums " + atria[0] + " -> " + atria[1] + " (deep " + deep[0] + " -> " + deep[1] + ") " + decor);
        assertTrue(offices[1] * (double) rooms[0] > offices[0] * 1.4 * rooms[1]);
        assertTrue(open[1] > open[0]);
        assertTrue(windows[1] > windows[0] * 1.3);
        assertTrue(atria[1] > atria[0]);
        assertTrue(deep[1] > deep[0]);
        for (int need : new int[]{Decor.CUPBOARD_LOW, Decor.COLUMN, Decor.SHELF_LOW, Decor.SHELF_END, Decor.COPIER, Decor.WASTE_BIN, Decor.WALL_CABINET, Decor.MOVING_BOX,
                Decor.CHAIR_FALLEN, Decor.FLOOR_PAPERS, Decor.CLOCK_BACKWARDS, Decor.SIGN + 1, Decor.SIGN + 2, Decor.SIGN + 3, Decor.SIGN + 10, Decor.SIGN + 15}) {
            assertTrue(decor.getOrDefault(need, 0) > 0, "never placed: " + need);
        }
    }

    /** The old atriums are all still there, and every atrium is closed: a solid ceiling over every single block of it, walls all around. */
    @Test
    void atriumsAreClosedAndTheOldOnesStay() {
        OfficePlanner a = planner(14), p = planner(15);
        var s = new de.officerooms.room.structure.BlockSampler(p);
        int n = 0, extra = 0;
        for (int rx = -2; rx <= 2; rx++) {
            for (int rz = -2; rz <= 2; rz++) {
                Set<String> now = new HashSet<>();
                for (Atrium t : p.layout(rx, rz).atria) {
                    now.add(t.toString() + t.ux + "," + t.uz);
                }
                for (Atrium t : a.layout(rx, rz).atria) {
                    assertTrue(now.remove(t.toString() + t.ux + "," + t.uz), "an old atrium is missing: " + t);
                }
                extra += now.size();
                for (Atrium t : p.layout(rx, rz).atria) {
                    n++;
                    int top = p.yOf(t.s0, t.clear);
                    int x0 = rx * p.regionBlocks + t.ux * p.unit, z0 = rz * p.regionBlocks + t.uz * p.unit;
                    for (int x = x0; x <= x0 + t.w * p.unit; x++) {
                        for (int z = z0; z <= z0 + t.d * p.unit; z++) {
                            boolean edge = x == x0 || z == z0 || x == x0 + t.w * p.unit || z == z0 + t.d * p.unit;
                            Extras.Region ex = p.extras.of(rx, rz);
                            if (ex != null && ex.inElevator(x - rx * p.regionBlocks, z - rz * p.regionBlocks)) {
                                continue;                                       // a lift shaft with walls of its own passes through
                            }
                            byte k = s.kind(x, top + 1, z);
                            assertTrue(k == de.officerooms.room.structure.BlockKind.CEILING || k == de.officerooms.room.structure.BlockKind.FLOOR
                                    || k == de.officerooms.room.structure.BlockKind.WALL || k == de.officerooms.room.structure.BlockKind.PILLAR
                                    || k == de.officerooms.room.structure.BlockKind.FILL || edge, "hole in the ceiling of " + t + " at " + x + " " + (top + 1) + " " + z + ": " + k);
                        }
                    }
                }
            }
        }
        System.out.println("[Atriums] " + n + " closed, " + extra + " of them new");
        assertTrue(extra >= 25);
    }

    @Test
    void generatedBlocksFollowTheRules() {
        OfficePlanner p = planner(15);
        PlanVerifier v = new PlanVerifier(p);
        var s = new de.officerooms.room.structure.BlockSampler(p);
        var r = v.verify(s::kind, 780, 780, 900, 900, 40, 340, false);
        r.errors.stream().limit(12).forEach(e -> System.out.println("  " + e));
        assertTrue(r.ok());
    }

    @Test
    void everyVaultHoldsItsArtifact() throws Exception {
        String[][] want = {{"hotel_vault", "room_key_000"}, {"hotel_vault_artifact", "room_key_000"}, {"poolrooms_vault", "chlorine_pearl"}, {"poolrooms_vault_artifact", "chlorine_pearl"},
                {"maze_vault", "thread_of_the_maze"}, {"maze_vault_artifact", "thread_of_the_maze"}, {"lights_out_vault", "main_breaker_handle"}, {"deep_end_vault", "rusted_drain_plug"},
                {"city_vault", "stopped_wristwatch"}, {"industrial_generator", "humming_fuse"}, {"industrial_generator_artifact", "humming_fuse"}, {"ship_captain", "captains_compass"},
                {"ship_captain_artifact", "captains_compass"}, {"cinema_box_office", "ticket_stub"}, {"cinema_lost_found", "ticket_stub"}, {"mall_dept_artifact", "you_are_here_pin"},
                {"level_fun_gift_artifact", "party_smile_badge"}, {"neighbourhood_house_artifact", "faded_photograph"}};
        for (String[] q : want) {
            JsonObject t = JsonParser.parseString(new String(OfficeAreasTest.class.getResourceAsStream("/data/office_rooms/loot_tables/chests/" + q[0] + ".json").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            boolean sure = false;
            for (JsonElement e : t.getAsJsonArray("pools")) {
                JsonObject pool = e.getAsJsonObject();
                JsonArray en = pool.getAsJsonArray("entries");
                JsonObject first = en.get(0).getAsJsonObject();
                sure |= en.size() == 1 && !pool.has("conditions") && !first.has("conditions") && first.has("name")
                        && first.get("name").getAsString().equals("office_rooms:" + q[1]) && pool.get("rolls").isJsonPrimitive() && pool.get("rolls").getAsInt() >= 1;
            }
            assertTrue(sure, q[0] + " does not guarantee " + q[1]);
        }
    }
}
