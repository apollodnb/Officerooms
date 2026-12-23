package de.officerooms.city;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * 0.52.0: draws into one chunk; everything outside is clipped. A building is painted once per chunk it touches, always
 * with the same random draws. In the second pass (decoration) only things with block entities are handed out.
 */
final class Canvas {

    interface Special {
        /** kind: "chest:table", "book:index", "sign:a|b|c|d", "door3". */
        void at(BlockPos pos, Direction dir, String kind);
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private final int x0;
    private final int z0;
    private final int minY;
    private final LevelChunkSection[] sections;
    private final Special special;

    Canvas(ChunkAccess chunk, Special special) {
        this.x0 = chunk.getPos().getMinBlockX();
        this.z0 = chunk.getPos().getMinBlockZ();
        this.minY = chunk.getMinBuildHeight();
        this.sections = special == null ? chunk.getSections() : null;
        this.special = special;
    }

    boolean touches(int ax, int az, int bx, int bz) {
        return bx >= x0 && ax <= x0 + 15 && bz >= z0 && az <= z0 + 15;
    }

    void set(int x, int y, int z, BlockState s) {
        if (sections == null || (x >> 4) != (x0 >> 4) || (z >> 4) != (z0 >> 4)) {
            return;
        }
        sections[(y - minY) >> 4].setBlockState(x & 15, y & 15, z & 15, s, false);
    }

    void fill(int ax, int ay, int az, int bx, int by, int bz, BlockState s) {
        if (sections == null) {
            return;
        }
        int xa = Math.max(ax, x0), xb = Math.min(bx, x0 + 15), za = Math.max(az, z0), zb = Math.min(bz, z0 + 15);
        for (int y = ay; y <= by; y++) {
            for (int z = za; z <= zb; z++) {
                for (int x = xa; x <= xb; x++) {
                    sections[(y - minY) >> 4].setBlockState(x & 15, y & 15, z & 15, s, false);
                }
            }
        }
    }

    void special(int x, int y, int z, Direction d, String kind) {
        if (special != null && (x >> 4) == (x0 >> 4) && (z >> 4) == (z0 >> 4)) {
            special.at(new BlockPos(x, y, z), d, kind);
        }
    }

    private static final boolean RF = net.minecraftforge.fml.ModList.get() != null && net.minecraftforge.fml.ModList.get().isLoaded("refurbished_furniture");

    /**
     * A Refurbished Furniture piece whose used side looks towards front (placed in the decoration pass, because most of
     * them have block entities), or the stand-in from this mod.
     */
    void furn(int x, int y, int z, String id, Direction front, String extra, BlockState fallback) {
        if (!RF) {
            if (fallback != null) {
                set(x, y, z, fallback);
            }
        } else if (special != null) {
            special(x, y, z, id.endsWith("microwave") ? front : front.getOpposite(), "rf:" + id + (extra == null ? "" : ";" + extra));
        }
    }

    // --- block states by name ---------------------------------------------------------------------------------------

    private static final Map<String, BlockState> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    static BlockState with(BlockState s, String prop, String value) {
        for (Property p : s.getProperties()) {
            if (p.getName().equals(prop)) {
                java.util.Optional v = p.getValue(value);
                if (v.isPresent()) {
                    return s.setValue(p, (Comparable) v.get());
                }
            }
        }
        return s;
    }

    /** "home_sofa" (this mod), "minecraft:oak_log" or "refurbished_furniture:x"; extra: "part=1,lit=true". */
    static BlockState st(String id, Direction d, String extra) {
        return CACHE.computeIfAbsent(id + "|" + d + "|" + extra, k -> {
            Block b = BuiltInRegistries.BLOCK.get(new ResourceLocation(id.contains(":") ? id : "office_rooms:" + id));
            BlockState s = b.defaultBlockState();
            if (d != null) {
                s = with(s, "facing", d.getSerializedName());
            }
            if (extra != null) {
                for (String e : extra.split(",")) {
                    String[] kv = e.split("=");
                    s = with(s, kv[0], kv[1]);
                }
            }
            return s;
        });
    }

    static BlockState st(String id) {
        return st(id, null, null);
    }

    static BlockState st(String id, Direction d) {
        return st(id, d, null);
    }

}
