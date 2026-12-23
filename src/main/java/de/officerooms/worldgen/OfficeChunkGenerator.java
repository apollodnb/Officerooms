package de.officerooms.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.officerooms.OfficeRooms;
import de.officerooms.compat.FurnitureBuilder;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.furnish.FurnishingPlanner;
import de.officerooms.furnish.Placement;
import de.officerooms.room.GenSettings;
import de.officerooms.room.OfficePlanner;
import de.officerooms.room.RegionLayout;
import de.officerooms.room.Room;
import de.officerooms.room.structure.BlockKind;
import de.officerooms.room.structure.BlockSampler;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

/**
 * Chunk-Generator der Office-Rooms-Dimension.
 *
 * <p>Jeder Chunk fragt für seine 16 × 16 Spalten den {@link BlockSampler} und schreibt die
 * Blöcke direkt in die Chunk-Sektionen (ohne Block-Updates). Die gesamte Architektur wird in
 * {@code fillFromNoise} erzeugt; es gibt keine Features, keine Strukturen, keine Carver und keine
 * Mobs. Weil der Sampler eine reine Funktion der Koordinaten ist, ist das Ergebnis unabhängig
 * von Reihenfolge und Thread der Chunk-Erzeugung.</p>
 */
public final class OfficeChunkGenerator extends ChunkGenerator {

    public static final com.mojang.serialization.MapCodec<OfficeChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource),
            GenSettingsCodec.CODEC.optionalFieldOf("settings", GenSettings.DEFAULT).forGetter(g -> g.settings)
    ).apply(i, i.stable(OfficeChunkGenerator::new)));

    private static final ResourceLocation SEED_KEY = ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "office_layout");

    private static BlockState[] states;

    private final GenSettings settings;
    private final Map<Long, BlockSampler> samplers = new ConcurrentHashMap<>();
    private final Map<OfficePlanner, FurnishingPlanner> furnishers = new ConcurrentHashMap<>();
    private final Map<OfficePlanner, de.officerooms.special.SpecialDecorator> decorators = new ConcurrentHashMap<>();
    private volatile BlockSampler last;

    public OfficeChunkGenerator(BiomeSource biomeSource, GenSettings settings) {
        super(biomeSource);
        this.settings = settings;
    }

    public GenSettings settings() {
        return settings;
    }

    /** Blockzuordnung der abstrakten Blockarten. */
    public static BlockState[] states() {
        BlockState[] s = states;
        if (s == null) {
            s = new BlockState[BlockKind.COUNT];
            s[BlockKind.AIR] = Blocks.AIR.defaultBlockState();
            s[BlockKind.BEDROCK] = Blocks.BEDROCK.defaultBlockState();
            s[BlockKind.FLOOR] = Blocks.SMOOTH_QUARTZ.defaultBlockState();
            s[BlockKind.WALL] = Blocks.QUARTZ_BLOCK.defaultBlockState();
            s[BlockKind.PILLAR] = Blocks.QUARTZ_PILLAR.defaultBlockState();
            s[BlockKind.FILL] = Blocks.WHITE_CONCRETE.defaultBlockState();
            s[BlockKind.CEILING] = Blocks.SMOOTH_QUARTZ.defaultBlockState();
            s[BlockKind.CARPET] = Blocks.GRAY_CARPET.defaultBlockState();
            s[BlockKind.FLOOR_WOOL] = Blocks.GRAY_WOOL.defaultBlockState();
            s[BlockKind.GLASS] = Blocks.GLASS.defaultBlockState();
            s[BlockKind.PARAPET] = Blocks.QUARTZ_BLOCK.defaultBlockState();
            s[BlockKind.PARAPET_TOP] = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
            Direction[] dirs = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
            for (int d = 0; d < 4; d++) {
                s[BlockKind.STAIR_E + d] = Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            }
            s[BlockKind.ELEVATOR] = de.officerooms.block.ModBlocks.ELEVATOR_FLOOR.get().defaultBlockState();   // 0.26.0
            s[BlockKind.ELEV_WALL] = de.officerooms.block.ModBlocks.ELEVATOR_WALL.get().defaultBlockState();
            s[BlockKind.ELEV_LIGHT] = de.officerooms.block.ModBlocks.CEILING_PANEL.get().defaultBlockState();
            Direction[] facing = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
            for (int d = 0; d < 4; d++) {
                s[BlockKind.ELEV_PANEL_E + d] = de.officerooms.block.ModBlocks.ELEVATOR_PANEL.get().defaultBlockState()
                        .setValue(de.officerooms.block.ElevatorPanelBlock.FACING, facing[d]);
            }
            s[BlockKind.SECURITY] = de.officerooms.block.ModBlocks.SECURITY_WALL.get().defaultBlockState();
            for (int d = 0; d < 4; d++) {                                      // 0.49.0: escalators, ramps
                s[BlockKind.ESC_E + d] = de.officerooms.block.Vertical.ESC_STEP.get().defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
            }
            s[BlockKind.RAMP_SLAB] = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
            s[BlockKind.BALUSTRADE_X] = de.officerooms.block.Vertical.BALUSTRADE.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X);
            s[BlockKind.BALUSTRADE_Z] = de.officerooms.block.Vertical.BALUSTRADE.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z);
            s[BlockKind.STAIR_LIGHT] = de.officerooms.block.ModBlocks.CEILING_PANEL.get().defaultBlockState();
            states = s;
        }
        return s;
    }

    /** Rückwärtszuordnung Blockzustand → Blockart (für die Verifikation im Spiel). */
    public static Map<BlockState, Integer> reverseStates() {
        Map<BlockState, Integer> m = new IdentityHashMap<>();
        BlockState[] s = states();
        for (int k = s.length - 1; k >= 0; k--) {
            m.put(s[k], k);
        }
        // FLOOR und CEILING sind derselbe Block, PARAPET und WALL ebenfalls.
        // Grauer Beton liegt als Bodenbelag unter Möbeln an Stelle des Quarzbodens.
        m.put(Blocks.GRAY_CONCRETE.defaultBlockState(), (int) BlockKind.FLOOR);
        return m;
    }

    /** Sampler für den Weltseed (aus dem RandomState abgeleitet) und die Dimensionshöhe. */
    public BlockSampler sampler(RandomState randomState, LevelHeightAccessor level) {
        long seed = randomState.getOrCreateRandomFactory(SEED_KEY).at(0, 0, 0).nextLong();
        int minY = level.getMinBuildHeight();
        int height = level.getHeight();
        int cap = ContentVersion.cap();                              // 0.43.0: the version stored with the world
        long key = seed ^ ((long) minY << 48) ^ ((long) height << 32) ^ ((long) Math.min(cap, 1000) << 20);
        BlockSampler s = samplers.computeIfAbsent(key, k -> new BlockSampler(new OfficePlanner(seed, ContentVersion.apply(settings), minY, height)));
        last = s;
        return s;
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("office_rooms_fill", () -> fill(randomState, chunk)), Util.backgroundExecutor());
    }

    private static final java.util.concurrent.atomic.AtomicLong PROF_LIGHT = new java.util.concurrent.atomic.AtomicLong();
    private static final java.util.concurrent.atomic.AtomicLong PROF_SPECIAL = new java.util.concurrent.atomic.AtomicLong();
    private static final java.util.concurrent.atomic.AtomicLong PROF_FILL = new java.util.concurrent.atomic.AtomicLong();
    private static final java.util.concurrent.atomic.AtomicLong PROF_N = new java.util.concurrent.atomic.AtomicLong();

    private ChunkAccess fill(RandomState randomState, ChunkAccess chunk) {
        long t0 = System.nanoTime();
        try {
            return fill0(randomState, chunk);
        } finally {
            PROF_FILL.addAndGet(System.nanoTime() - t0);
        }
    }

    /**
     * 0.47.0 (content version 6): wall coverings by department zone (wainscot at the bottom, aged spots), ceiling
     * variants (stained tiles that drip, open tiles with ducts and hanging cables, sagging tiles, exposed ceilings over
     * high rooms, coffered ceilings over executive offices), soffits along the walls of some rooms, office glass.
     */
    private static final class Surfaces {
        final BlockSampler sampler;
        final OfficePlanner p;
        final de.officerooms.furnish.FurnishingPlanner fp;
        final java.util.Map<de.officerooms.room.Room, Integer> zone = new java.util.IdentityHashMap<>();
        final java.util.Map<de.officerooms.room.Room, Integer> ceil = new java.util.IdentityHashMap<>();
        boolean cables;

        Surfaces(BlockSampler sampler, de.officerooms.furnish.FurnishingPlanner fp) {
            this.sampler = sampler;
            this.p = sampler.planner();
            this.fp = fp;
        }

        double h(int x, int y, int z, int salt) {
            return de.officerooms.core.Hashing.unit(de.officerooms.core.Hashing.hash(p.seed, x, y, z, salt));
        }

        /** 0.49.0: a wall column has the same zone over its whole storey: look it up once per column and storey. */
        final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap wallZone = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();

        int zoneNear(int x, int y, int z) {
            int s = p.storeyOf(y);
            long key = ((long) (x & 0xFFFFF) << 40) | ((long) (z & 0xFFFFF) << 20) | (s & 0xFFFFF);
            int v = wallZone.getOrDefault(key, Integer.MIN_VALUE);
            if (v == Integer.MIN_VALUE) {
                v = zoneNear0(x, p.floorY(s) + 2, z);
                wallZone.put(key, v);
            }
            return v;
        }

        private int zoneNear0(int x, int y, int z) {
            int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] o : d) {
                de.officerooms.room.Room r = de.officerooms.room.Zones.roomAt(p, x + o[0], y, z + o[1]);
                if (r != null && sampler.kind(x + o[0], y, z + o[1]) != BlockKind.WALL) {
                    final int xx = x + o[0], zz = z + o[1];
                    return zone.computeIfAbsent(r, q -> de.officerooms.room.Zones.colourOf(p, xx, zz, q));
                }
            }
            return 0;
        }

        /** 0.57.0: the column being filled (for looking at the blocks above and below) and the plan of the last region. */
        byte[] column;
        int columnY;
        private int lastRx = Integer.MIN_VALUE;
        private int lastRz;
        private de.officerooms.room.RegionLayout last;

        private de.officerooms.room.Room roomAt(int x, int y, int z) {
            int rx = p.regionOf(x);
            int rz = p.regionOf(z);
            if (rx != lastRx || rz != lastRz) {
                last = p.layout(rx, rz);
                lastRx = rx;
                lastRz = rz;
            }
            int s = p.storeyOf(y);
            return s < 0 || s >= last.storeys ? null : last.room(s, Math.floorMod(x, p.regionBlocks) / p.unit, Math.floorMod(z, p.regionBlocks) / p.unit);
        }

        /** Per column and storey: 1 = the slab edge is wall (see {@link #slabInTallRoom}), 0 = not. */
        private final it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap slabs = new it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap();

        // --- 0.57.0 (content version 15): every room has one wall colour ------------------------------------------------

        private int sectorAt(int x, int y, int z) {
            de.officerooms.room.Room r = roomAt(x, y, z);
            return r == null ? -1 : zone.computeIfAbsent(r, q -> de.officerooms.room.Zones.colourOf(p, x, z, q));
        }

        /** Both sides of the wall column (x, z): a (west or north) + 8 * b (east or south) + 64 if it runs along z (sides west/east). */
        private int sides(int x, int y, int z) {
            int s = p.storeyOf(y);
            long key = ((long) (x & 0xFFFFF) << 40) | ((long) (z & 0xFFFFF) << 20) | (s & 0xFFFFF);
            int v = wallZone.getOrDefault(key, Integer.MIN_VALUE);
            if (v != Integer.MIN_VALUE) {
                return v;
            }
            int yy = p.floorY(s) + 2;
            boolean lx = Math.floorMod(x, p.unit) == 0;
            boolean lz = Math.floorMod(z, p.unit) == 0;
            int a;
            int b;
            boolean ns = lx && !lz;                                              // the wall line runs north-south
            if (lx != lz) {
                a = sectorAt(ns ? x - 1 : x, yy, ns ? z : z - 1);
                b = sectorAt(ns ? x + 1 : x, yy, ns ? z : z + 1);
            } else if (!lx) {
                a = b = sectorAt(x, yy, z);                                      // a wall inside a room (hidden rooms)
            } else {
                int nw = sectorAt(x - 1, yy, z - 1), ne = sectorAt(x + 1, yy, z - 1), sw = sectorAt(x - 1, yy, z + 1), se = sectorAt(x + 1, yy, z + 1);
                // where walls meet: a face is only open where both quarters beside it belong together
                boolean ew = nw == ne || sw == se;
                ns = !ew && (nw == sw || ne == se);
                a = nw != -1 ? nw : ns ? sw : ne;
                b = se != -1 ? se : ns ? ne : sw;
                if (nw == ne && !ns) {
                    a = nw;
                    b = sw == se ? sw : sw != -1 ? sw : se;
                } else if (sw == se && !ns) {
                    b = sw;
                }
                if (!ns && !ew) {
                    b = -2;
                }
            }
            if (b == -2) {                                                       // a corner where different areas meet: a white pillar
                v = -2;
            } else {
                a = a < 0 ? b < 0 ? 0 : b : a;
                b = b < 0 ? a : b;
                v = a + 8 * b + (ns ? 64 : 0);
            }
            wallZone.put(key, v);
            return v;
        }

        private static int surface(int sector, boolean low) {
            return sector == 3 && low ? 4 : sector;
        }

        /** The room at (x, z) has its floor in this storey (the wainscot runs once around a tall room, not on every storey). */
        private boolean ground(int x, int y, int z) {
            de.officerooms.room.Room r = roomAt(x, y, z);
            return r == null || r.bottom == p.storeyOf(y);
        }

        /** The slab edge between two storeys, seen from inside a tall room or an atrium: it is wall there. */
        private boolean slabInTallRoom(int x, int y, int z) {
            if (Math.floorMod(x, p.unit) != 0 && Math.floorMod(z, p.unit) != 0) {
                return false;
            }
            int s = p.storeyOf(y);
            int ai = p.floorY(s) + 1 - columnY;
            byte above = column != null && ai >= 0 && ai < column.length ? column[ai] : BlockKind.AIR;
            if (above != BlockKind.WALL && above != BlockKind.PILLAR) {
                return false;                                                    // a doorway or an open passage
            }
            long key = ((long) (x & 0xFFFFF) << 40) | ((long) (z & 0xFFFFF) << 20) | (s & 0xFFFFF);
            int known = slabs.getOrDefault(key, -1);
            if (known < 0) {
                known = tallBeside(x, y, z, s) ? 1 : 0;
                slabs.put(key, known);
            }
            return known == 1;
        }

        private boolean tallBeside(int x, int y, int z, int s) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx != 0 || dz != 0) {
                        de.officerooms.room.Room r = roomAt(x + dx, y, z + dz);
                        if (r != null && r.bottom < s && r.kind != de.officerooms.room.Room.Kind.STAIRS) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        private BlockState wall15(byte k, int x, int y, int z) {
            int v = sides(x, y, z);
            if (v == -2 || k == BlockKind.PILLAR && (v & 7) == 0) {
                return Blocks.QUARTZ_PILLAR.defaultBlockState();
            }
            int s = p.storeyOf(y);
            boolean low = y == p.floorY(s) + 1;
            int a = v & 7;
            int b = v >> 3 & 7;
            if (a != b) {
                boolean ns = (v & 64) != 0;
                return de.officerooms.block.OfficeDetails.split(ns ? Direction.Axis.X : Direction.Axis.Z,
                        surface(a, low && ground(ns ? x - 1 : x, y, ns ? z : z - 1)), surface(b, low && ground(ns ? x + 1 : x, y, ns ? z : z + 1)));
            }
            double depth = 1.0 - Math.max(0, Math.min(1, s / (double) Math.max(1, p.storeys)));
            if (a == 3 && low) {
                boolean ns = (v & 64) != 0;
                boolean ga = ground(ns ? x - 1 : x, y, ns ? z : z - 1), gb = ground(ns ? x + 1 : x, y, ns ? z : z + 1);
                if (!ga && !gb) {
                    low = false;
                } else if (ga != gb) {
                    return de.officerooms.block.OfficeDetails.split(ns ? Direction.Axis.X : Direction.Axis.Z, surface(3, ga), surface(3, gb));
                }
            }
            return de.officerooms.block.Atmos.wall(a, low, h(x, y, z, 0x4701) < 0.004 + 0.08 * Math.pow(depth, 1.5));
        }

        /** Replacement state for kind k at (x, y, z), or null to keep the default. */
        BlockState state(byte k, int x, int y, int z, byte below) {
            cables = false;
            if (p.cfg.v15()) {
                if (k == BlockKind.WALL || k == BlockKind.PILLAR || k == BlockKind.FLOOR && slabInTallRoom(x, y, z)) {
                    return wall15(k, x, y, z);
                }
                if (k == BlockKind.GLASS) {
                    boolean ns = Math.floorMod(x, p.unit) == 0;
                    de.officerooms.room.Room ra = roomAt(ns ? x - 1 : x, y, ns ? z : z - 1);
                    de.officerooms.room.Room rb = roomAt(ns ? x + 1 : x, y, ns ? z : z + 1);
                    if (ra != null && rb != null && ra.kind != rb.kind && (ra.kind == de.officerooms.room.Room.Kind.CORRIDOR || rb.kind == de.officerooms.room.Room.Kind.CORRIDOR)
                            && (ra.kind == de.officerooms.room.Room.Kind.ROOM || rb.kind == de.officerooms.room.Room.Kind.ROOM)) {
                        de.officerooms.room.Room office = ra.kind == de.officerooms.room.Room.Kind.ROOM ? ra : rb;
                        int id = office.index * 31 + p.regionOf(x) * 7 + p.regionOf(z);
                        if (h(id, office.bottom, 0, 0x5702) < 0.6) {                // open, half of the windows closed, or all closed
                            double q = h(id, office.bottom, 1, 0x5703);
                            boolean open = q < 0.45 || q < 0.8 && h(Math.floorDiv(x, p.unit), office.bottom, Math.floorDiv(z, p.unit), 0x5704) < 0.5;
                            return de.officerooms.block.OfficeDetails.blinds(open);
                        }
                        return de.officerooms.block.Atmos.GLASS.get().defaultBlockState();
                    }
                }
            }
            if (k == BlockKind.WALL) {
                int s = p.storeyOf(y);
                boolean low = y == p.floorY(s) + 1;
                double depth = 1.0 - Math.max(0, Math.min(1, s / (double) Math.max(1, p.storeys)));
                // 0.49.0: decay grows with depth: the top floors are almost clean, the bottom ones badly stained
                boolean stained = p.cfg.v8() ? h(x, y, z, 0x4701) < 0.004 + 0.08 * Math.pow(depth, 1.5) : h(x, y, z, 0x4701) < 0.008 + 0.03 * depth;
                return de.officerooms.block.Atmos.wall(zoneNear(x, y, z), low, stained);
            }
            if (k == BlockKind.CEILING) {
                de.officerooms.room.Room r = de.officerooms.room.Zones.roomAt(p, x, y - 1, z);
                if (r == null) {
                    return null;
                }
                int c = ceil.computeIfAbsent(r, q -> ceilingKind(x, z, q));
                if (c == 1) {
                    return de.officerooms.block.Atmos.CEIL_EXPOSED.get().defaultBlockState();
                }
                if (c == 2) {
                    return de.officerooms.block.Atmos.CEIL_COFFERED.get().defaultBlockState();
                }
                if (r.kind == de.officerooms.room.Room.Kind.ATRIUM || below != BlockKind.AIR) {
                    return null;
                }
                int s = p.storeyOf(y - 1);
                double depth = 1.0 - Math.max(0, Math.min(1, s / (double) Math.max(1, p.storeys)));
                double u = h(x, y, z, 0x4702);
                boolean v8 = p.cfg.v8();
                double d2 = Math.pow(depth, 1.5);
                double k1 = v8 ? 0.002 + 0.022 * d2 : 0.004 + 0.008 * depth;
                if (u < k1) {
                    cables = h(x, y, z, 0x4703) < 0.5;
                    return de.officerooms.block.Atmos.CEIL_OPEN.get().defaultBlockState();
                }
                if (u < k1 + (v8 ? 0.008 + 0.045 * d2 : 0.012 + 0.02 * depth)) {
                    return de.officerooms.block.Atmos.CEIL_STAINED.get().defaultBlockState();
                }
                if (u < k1 + (v8 ? 0.012 + 0.06 * d2 : 0.018 + 0.025 * depth)) {
                    return de.officerooms.block.Atmos.CEIL_SAGGING.get().defaultBlockState();
                }
                return null;
            }
            if (k == BlockKind.GLASS) {
                int s = p.storeyOf(y);
                return h(Math.floorDiv(x, p.unit), s, Math.floorDiv(z, p.unit), 0x4704) < 0.35
                        ? de.officerooms.block.Atmos.GLASS_FROSTED.get().defaultBlockState() : de.officerooms.block.Atmos.GLASS.get().defaultBlockState();
            }
            return null;
        }

        /** 0 normal tiles, 1 exposed (high rooms), 2 coffered (executive offices). */
        int ceilingKind(int x, int z, de.officerooms.room.Room r) {
            if (r.kind != de.officerooms.room.Room.Kind.ROOM) {
                return 0;
            }
            if (r.clear >= 9) {
                return 1;
            }
            int rx = p.regionOf(x);
            int rz = p.regionOf(z);
            if (de.officerooms.special.SpecialRooms.of(p, rx, rz, r) == de.officerooms.special.SpecialType.NONE
                    && de.officerooms.furnish.RoomFurnisher.executive(p, rx, rz, r)) {
                return 2;
            }
            return 0;
        }

        /** A soffit block in the top air layer along the walls of some rooms (y = the layer under the ceiling). */
        BlockState soffit(int x, int y, int z) {
            de.officerooms.room.Room r = de.officerooms.room.Zones.roomAt(p, x, y, z);
            if (r == null || r.kind != de.officerooms.room.Room.Kind.ROOM || r.clear < 5
                    || de.officerooms.core.Hashing.unit(de.officerooms.core.Hashing.hash(p.seed, r.index, r.bottom, 0x4705, p.regionOf(x) * 31 + p.regionOf(z))) >= 0.3) {
                return null;
            }
            if (sampler.kind(x + 1, y, z) == BlockKind.WALL || sampler.kind(x - 1, y, z) == BlockKind.WALL
                    || sampler.kind(x, y, z + 1) == BlockKind.WALL || sampler.kind(x, y, z - 1) == BlockKind.WALL) {
                return de.officerooms.block.Atmos.SOFFIT.get().defaultBlockState();
            }
            return null;
        }
    }

    private ChunkAccess fill0(RandomState randomState, ChunkAccess chunk) {
        BlockSampler sampler = sampler(randomState, chunk);
        BlockState[] st = states();
        int minY = chunk.getMinBuildHeight();
        int height = chunk.getHeight();
        byte[] col = new byte[height];
        int bx = chunk.getPos().getMinBlockX();
        int bz = chunk.getPos().getMinBlockZ();
        LevelChunkSection[] sections = chunk.getSections();
        boolean zones = sampler.planner().cfg.v5();
        Surfaces surfaces = sampler.planner().cfg.v6() ? new Surfaces(sampler, furnishing(sampler)) : null;
        for (LevelChunkSection s : sections) {
            s.acquire();
        }
        try {
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    sampler.column(bx + dx, bz + dz, col);
                    if (surfaces != null) {
                        surfaces.column = col;
                        surfaces.columnY = minY;
                    }
                    for (int i = 0; i < height; i++) {
                        byte k = col[i];
                        if (k == BlockKind.AIR) {
                            continue;
                        }
                        int y = minY + i;
                        BlockState bs = st[k];
                        if (k == BlockKind.CARPET && zones) {               // 0.46.0: department carpet colours
                            bs = de.officerooms.block.RoomKit.carpet(de.officerooms.room.Zones.colour(sampler.planner(), bx + dx, y, bz + dz));
                        } else if (surfaces != null) {                     // 0.47.0: walls, ceilings, glass
                            BlockState alt = surfaces.state(k, bx + dx, y, bz + dz, i > 0 ? col[i - 1] : BlockKind.AIR);
                            if (alt != null) {
                                bs = alt;
                                if (surfaces.cables && i > 0 && col[i - 1] == BlockKind.AIR) {
                                    int yb = y - 1;
                                    sections[chunk.getSectionIndex(yb)].setBlockState(dx, yb & 15, dz,
                                            de.officerooms.block.RoomDecorBlocks.decor(de.officerooms.furnish.Decor.HANGING_CABLES, Direction.NORTH), false);
                                }
                            }
                        }
                        sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, bs, false);
                        if (surfaces != null && k == BlockKind.CEILING && i > 0 && col[i - 1] == BlockKind.AIR) {
                            BlockState sof = surfaces.soffit(bx + dx, y - 1, bz + dz);
                            if (sof != null) {
                                int yb = y - 1;
                                sections[chunk.getSectionIndex(yb)].setBlockState(dx, yb & 15, dz, sof, false);
                            }
                        }
                    }
                }
            }
            poolrooms(sampler, chunk, sections, bx, bz);
            neighbourhood(sampler, chunk, sections, bx, bz);
            maze(sampler, chunk, sections, bx, bz);
            hotel(sampler, chunk, sections, bx, bz);
            industrial(sampler, chunk, sections, bx, bz);
            levelFun(sampler, chunk, sections, bx, bz);
            cinema(sampler, chunk, sections, bx, bz);
            mall(sampler, chunk, sections, bx, bz);
            lightsOut(sampler, chunk, sections, bx, bz);
            deepEnd(sampler, chunk, sections, bx, bz);                  // 0.51.0: after the Poolrooms (well and stairs reach up)
        } finally {
            for (LevelChunkSection s : sections) {
                s.release();
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static BlockState[] poolStates;

    private static BlockState[] poolStates() {
        BlockState[] ps = poolStates;
        if (ps == null) {
            de.officerooms.megastructure.Poolrooms.Part[] parts = de.officerooms.megastructure.Poolrooms.Part.values();
            ps = new BlockState[parts.length];
            BlockState tile = de.officerooms.block.ModBlocks.POOL_TILE.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.AIR.ordinal()] = Blocks.AIR.defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.TILE.ordinal()] = tile;
            ps[de.officerooms.megastructure.Poolrooms.Part.FLOOR_TILE.ordinal()] = de.officerooms.block.ModBlocks.POOL_FLOOR_TILE.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.WATER.ordinal()] = Blocks.WATER.defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.LIGHT_PANEL.ordinal()] = de.officerooms.block.ModBlocks.CEILING_PANEL.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.LIGHT_INVISIBLE.ordinal()] = Blocks.LIGHT.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 15);
            ps[de.officerooms.megastructure.Poolrooms.Part.SEA_LANTERN.ordinal()] = Blocks.SEA_LANTERN.defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.RAILING.ordinal()] = de.officerooms.block.ModBlocks.POOL_TILE_SLAB.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.POST.ordinal()] = Blocks.BIRCH_FENCE.defaultBlockState();
            Direction[] dirs = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
            for (int d = 0; d < 4; d++) {
                ps[de.officerooms.megastructure.Poolrooms.Part.STAIR_E.ordinal() + d] = de.officerooms.block.ModBlocks.POOL_TILE_STAIRS.get()
                        .defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
                ps[de.officerooms.megastructure.Poolrooms.Part.SLIDE_E.ordinal() + d] = de.officerooms.megastructure.PoolBlocks.SLIDE.get()
                        .defaultBlockState().setValue(StairBlock.FACING, dirs[d]);
                ps[de.officerooms.megastructure.Poolrooms.Part.PIPE_E.ordinal() + d] = de.officerooms.megastructure.PoolBlocks.PIPE.get()
                        .defaultBlockState().setValue(de.officerooms.block.DecorBlock.FACING, dirs[d]);
                ps[de.officerooms.megastructure.Poolrooms.Part.PIPE_END_E.ordinal() + d] = de.officerooms.megastructure.PoolBlocks.PIPE_END.get()
                        .defaultBlockState().setValue(de.officerooms.block.DecorBlock.FACING, dirs[d]);
                ps[de.officerooms.megastructure.Poolrooms.Part.LADDER_E.ordinal() + d] = de.officerooms.megastructure.PoolBlocks.LADDER.get()
                        .defaultBlockState().setValue(de.officerooms.block.DecorBlock.FACING, dirs[d]);
            }
            ps[de.officerooms.megastructure.Poolrooms.Part.TUBE.ordinal()] = de.officerooms.megastructure.PoolBlocks.TUBE.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.RAIL_X.ordinal()] = de.officerooms.megastructure.PoolBlocks.RAIL.get().defaultBlockState()
                    .setValue(de.officerooms.block.DecorBlock.FACING, Direction.NORTH);
            ps[de.officerooms.megastructure.Poolrooms.Part.RAIL_Z.ordinal()] = de.officerooms.megastructure.PoolBlocks.RAIL.get().defaultBlockState()
                    .setValue(de.officerooms.block.DecorBlock.FACING, Direction.EAST);
            ps[de.officerooms.megastructure.Poolrooms.Part.SKYLIGHT.ordinal()] = de.officerooms.megastructure.PoolBlocks.SKYLIGHT.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.BEAM.ordinal()] = de.officerooms.megastructure.PoolBlocks.BEAM.get().defaultBlockState();
            ps[de.officerooms.megastructure.Poolrooms.Part.BEAM_GLOW.ordinal()] = de.officerooms.megastructure.PoolBlocks.BEAM.get().defaultBlockState()
                    .setValue(de.officerooms.megastructure.PoolBlocks.GLOW, true);
            ps[de.officerooms.megastructure.Poolrooms.Part.TILE_AGED.ordinal()] = de.officerooms.megastructure.PoolBlocks.AGED_TILE.get().defaultBlockState();
            poolStates = ps;
        }
        return ps;
    }

    /** 0.51.0: Level 37.1 beneath a Poolrooms site, with its well hole and spiral staircase up into the Poolrooms. */
    private void deepEnd(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Poolrooms.Site ps = p.pools.site(rx, rz);
        if (ps == null || ps.deep == null) {
            return;
        }
        de.officerooms.megastructure.DeepEnd.Site s = ps.deep;
        BlockState[] st = de.officerooms.megastructure.DeepBlocks.states();
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                for (int off = 0; off < de.officerooms.megastructure.DeepEnd.H; off++) {
                    de.officerooms.megastructure.DeepEnd.Part part = s.part(lx, off, lz);
                    if (part == de.officerooms.megastructure.DeepEnd.Part.OFFICE) {
                        break;
                    }
                    int y = s.yBase + off;
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, st[part.ordinal()], false);
                }
                if (s.hole(lx, lz) || s.shaft(lx, lz) >= 0) {
                    for (int y = s.yBase + de.officerooms.megastructure.DeepEnd.H; y <= Math.max(s.stepTop(), s.poolBase + 1); y++) {
                        de.officerooms.megastructure.DeepEnd.Part part = s.above(lx, y, lz);
                        if (part != null) {
                            sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, st[part.ordinal()], false);
                        }
                    }
                }
            }
        }
    }

    /** 0.51.0: the Deep End gets its own biome (murky green water, dark fog); everything else keeps the fixed one. */
    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState randomState, Blender blender,
                                                       StructureManager structureManager, ChunkAccess chunk) {
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> deep = de.officerooms.megastructure.DeepEndEvents.biome;
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> pool = de.officerooms.megastructure.DeepEndEvents.poolBiome;
        net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> poolDark = de.officerooms.megastructure.DeepEndEvents.poolDarkBiome;
        if (deep == null || pool == null || poolDark == null) {
            return super.createBiomes(randomState, blender, structureManager, chunk);
        }
        return CompletableFuture.supplyAsync(Util.wrapThreadWithTaskName("office_rooms_biomes", () -> {
            OfficePlanner p = sampler(randomState, chunk).planner();
            de.officerooms.megastructure.Poolrooms.Site ps = p.pools.site(p.regionOf(chunk.getPos().getMinBlockX()), p.regionOf(chunk.getPos().getMinBlockZ()));
            BiomeSource src = getBiomeSource();
            de.officerooms.megastructure.Hotel.Site hs = ps == null ? p.hotel.site(p.regionOf(chunk.getPos().getMinBlockX()), p.regionOf(chunk.getPos().getMinBlockZ())) : null;
            var hotel = de.officerooms.megastructure.DeepEndEvents.hotelBiome;
            if (hs != null && hs.isGrand && hotel != null) {                     // 0.54.0
                chunk.fillBiomesFromNoise((qx, qy, qz, smp) -> (qy << 2) + 2 >= hs.yBase && (qy << 2) + 2 < hs.yBase + hs.h ? hotel : src.getNoiseBiome(qx, qy, qz, smp), randomState.sampler());
                return chunk;
            }
            de.officerooms.megastructure.Cinema.Site cs = ps == null ? p.cinema.site(p.regionOf(chunk.getPos().getMinBlockX()), p.regionOf(chunk.getPos().getMinBlockZ())) : null;
            var cine = de.officerooms.megastructure.DeepEndEvents.cinemaBiome;
            if (cs != null && cs.isGrand && cine != null) {                      // 0.55.0
                chunk.fillBiomesFromNoise((qx, qy, qz, smp) -> cs.inBand((qy << 2) + 2) ? cine : src.getNoiseBiome(qx, qy, qz, smp), randomState.sampler());
                return chunk;
            }
            de.officerooms.megastructure.Mall.Site ms = ps == null ? p.mall.site(p.regionOf(chunk.getPos().getMinBlockX()), p.regionOf(chunk.getPos().getMinBlockZ())) : null;
            var mallB = de.officerooms.megastructure.DeepEndEvents.mallBiome;
            if (ms != null && ms.isGrand && mallB != null) {                      // 0.56.0
                chunk.fillBiomesFromNoise((qx, qy, qz, smp) -> ms.inBand((qy << 2) + 2) ? mallB : src.getNoiseBiome(qx, qy, qz, smp), randomState.sampler());
                return chunk;
            }
            if (ps == null) {
                chunk.fillBiomesFromNoise(src, randomState.sampler());
                return chunk;
            }
            int y0 = ps.deep != null ? ps.deep.yBase - 2 : Integer.MAX_VALUE;
            int y1 = ps.deep != null ? ps.deep.yBase + de.officerooms.megastructure.DeepEnd.H : Integer.MIN_VALUE;
            int p0 = ps.yBase;
            int p1 = ps.yBase + de.officerooms.megastructure.Poolrooms.H;
            chunk.fillBiomesFromNoise((qx, qy, qz, smp) -> {
                int y = qy << 2;
                if (y >= y0 && y < y1) {
                    return deep;
                }
                if (y >= p0 && y < p1) {
                    return ps.isDark((qx << 2) + 2 - ps.rx * p.regionBlocks, (qz << 2) + 2 - ps.rz * p.regionBlocks) ? poolDark : pool;   // 0.52.0
                }
                return src.getNoiseBiome(qx, qy, qz, smp);
            }, randomState.sampler());
            return chunk;
        }), Util.backgroundExecutor());
    }

    /** Überschreibt im Band einer Poolrooms-Fundstelle die Büroarchitektur dieses Chunks. */
    private void poolrooms(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Poolrooms.Site site = p.pools.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = poolStates();
        de.officerooms.megastructure.Poolrooms.Part[] parts = de.officerooms.megastructure.Poolrooms.Part.values();
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < de.officerooms.megastructure.Poolrooms.H; off++) {
                    int y = site.yBase + off;
                    boolean door = false;
                    if (side >= 0) {
                        int wx = switch (side) {
                            case 0 -> baseX;
                            case 2 -> baseX + p.regionBlocks;
                            default -> bx + dx;
                        };
                        int wz = switch (side) {
                            case 1 -> baseZ;
                            case 3 -> baseZ + p.regionBlocks;
                            default -> bz + dz;
                        };
                        door = BlockKind.isAirLike(sampler.kind(wx, y, wz));
                    }
                    de.officerooms.megastructure.Poolrooms.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.Poolrooms.Part.OFFICE) {
                        continue;
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, ps[part.ordinal()], false);
                }
            }
        }
    }

    // --- 0.8.0: Neighbourhood and The Maze ----------------------------------------------------

    private static BlockState[] hoodStates;

    private static BlockState[] hoodStates() {
        BlockState[] ps = hoodStates;
        if (ps == null) {
            ps = new BlockState[de.officerooms.megastructure.Neighbourhood.Part.values().length];
            for (de.officerooms.megastructure.Neighbourhood.Part part : de.officerooms.megastructure.Neighbourhood.Part.values()) {
                ps[part.ordinal()] = switch (part) {
                    case AIR, OFFICE -> Blocks.AIR.defaultBlockState();
                    case HALL_WALL -> Blocks.GRAY_CONCRETE.defaultBlockState();
                    case CEILING -> Blocks.BLACK_CONCRETE.defaultBlockState();
                    case STREET -> Blocks.BLACKSTONE.defaultBlockState();
                    case LINE -> Blocks.WHITE_CONCRETE.defaultBlockState();
                    case SIDEWALK -> Blocks.SMOOTH_STONE.defaultBlockState();
                    case LAWN -> Blocks.GRASS_BLOCK.defaultBlockState();
                    case PATH -> Blocks.GRAVEL.defaultBlockState();
                    case FENCE -> Blocks.SPRUCE_FENCE.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.FenceBlock.NORTH, true)
                            .setValue(net.minecraft.world.level.block.FenceBlock.SOUTH, true);
                    case H_FLOOR -> Blocks.OAK_PLANKS.defaultBlockState();
                    case H_WALL -> Blocks.WHITE_TERRACOTTA.defaultBlockState();
                    case H_CORNER -> Blocks.DARK_OAK_LOG.defaultBlockState();
                    case H_ATTIC -> Blocks.SPRUCE_PLANKS.defaultBlockState();
                    case GLASS -> Blocks.GLASS.defaultBlockState();
                    case ROOF -> Blocks.DEEPSLATE_TILES.defaultBlockState();
                    case ROOF_S -> Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
                    case ROOF_N -> Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
                    case CHIMNEY -> Blocks.BRICKS.defaultBlockState();
                    case DOOR_LO -> Blocks.SPRUCE_DOOR.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
                    case DOOR_HI -> Blocks.SPRUCE_DOOR.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH)
                            .setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                    case SHELF -> Blocks.BOOKSHELF.defaultBlockState();
                    case SOFA -> Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
                    case TABLE_LEG -> Blocks.DARK_OAK_FENCE.defaultBlockState();
                    case TABLE_TOP -> Blocks.DARK_OAK_PRESSURE_PLATE.defaultBlockState();
                    case TV -> Blocks.BLACK_CONCRETE.defaultBlockState();
                    case TV_STAND -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
                    case CARPET -> Blocks.RED_CARPET.defaultBlockState();
                    case BED -> Blocks.WHITE_WOOL.defaultBlockState();
                    case LAMP -> Blocks.POTTED_DEAD_BUSH.defaultBlockState();
                    case BOARD -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
                    case LANTERN -> Blocks.LANTERN.defaultBlockState();
                    case STAIR_E -> Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
                    case RAIL -> Blocks.OAK_FENCE.defaultBlockState();
                    case POST -> Blocks.DARK_OAK_FENCE.defaultBlockState();
                    case STREET_LAMP -> Blocks.REDSTONE_LAMP.defaultBlockState();
                    case STREET_LAMP_LIT -> Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, true);
                    case MAILBOX -> Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.SOUTH);
                    case SAND -> Blocks.SAND.defaultBlockState();
                    case CHAIN -> Blocks.CHAIN.defaultBlockState();
                    case SEAT -> Blocks.SPRUCE_SLAB.defaultBlockState();
                    case TRUNK -> Blocks.OAK_LOG.defaultBlockState();
                    case LEAVES -> Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
                    case DOOR_OPEN_LO -> Blocks.SPRUCE_DOOR.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH)
                            .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true);
                    case DOOR_OPEN_HI -> Blocks.SPRUCE_DOOR.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH)
                            .setValue(net.minecraft.world.level.block.DoorBlock.OPEN, true)
                            .setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                                    net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                    case WARDROBE -> Blocks.SPRUCE_PLANKS.defaultBlockState();
                    default -> Blocks.AIR.defaultBlockState();                 // 0.46.0 parts: natural Neighbourhood only
                };
            }
            hoodStates = ps;
        }
        return ps;
    }

    /** Doorway in the office wall line next to a ring column (same rule as the Poolrooms). */
    private static boolean wallDoor(BlockSampler sampler, OfficePlanner p, int side, int baseX, int baseZ, int x, int y, int z) {
        int wx = switch (side) {
            case 0 -> baseX;
            case 2 -> baseX + p.regionBlocks;
            default -> x;
        };
        int wz = switch (side) {
            case 1 -> baseZ;
            case 3 -> baseZ + p.regionBlocks;
            default -> z;
        };
        return BlockKind.isAirLike(sampler.kind(wx, y, wz));
    }

    private void neighbourhood(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Neighbourhood.Site site = p.hood.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = hoodStates();
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < site.h; off++) {
                    int y = site.yBase + off;
                    boolean door = side >= 0 && off >= 1 && off <= 3 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.Neighbourhood.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.Neighbourhood.Part.OFFICE) {
                        continue;
                    }
                    BlockState st = site.natural ? de.officerooms.megastructure.HomeBlocks.state(part) : ps[part.ordinal()];
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, st, false);
                }
            }
        }
    }

    private static BlockState[] mazeStates;

    private static BlockState outlet(Direction d) {
        return de.officerooms.level0.Level0Blocks.OUTLET.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, d);
    }

    private static BlockState[] mazeStates() {
        BlockState[] ps = mazeStates;
        if (ps == null) {
            ps = new BlockState[de.officerooms.megastructure.Maze.Part.values().length];
            BlockState strip = de.officerooms.block.ModBlocks.CEILING_STRIP.get().defaultBlockState()
                    .setValue(de.officerooms.block.CeilingLightBlock.AXIS, Direction.Axis.X);
            for (de.officerooms.megastructure.Maze.Part part : de.officerooms.megastructure.Maze.Part.values()) {
                ps[part.ordinal()] = switch (part) {
                    case AIR, OFFICE -> Blocks.AIR.defaultBlockState();
                    case WALLPAPER -> de.officerooms.block.ModBlocks.MAZE_WALLPAPER.get().defaultBlockState();
                    case CARPET -> de.officerooms.block.ModBlocks.MAZE_CARPET.get().defaultBlockState();
                    case CEILING -> de.officerooms.block.ModBlocks.MAZE_CEILING.get().defaultBlockState();
                    // 0.33.0: the Maze is built from Level 0's own blocks, lights set into the drop ceiling
                    case LIGHT_ON, LIGHT_SIDE, WALL_LIGHT -> de.officerooms.level0.Level0Blocks.LIGHT.get().defaultBlockState();
                    case LIGHT_OFF -> de.officerooms.level0.Level0Blocks.LIGHT_OFF.get().defaultBlockState();
                    case FLICKER -> de.officerooms.level0.Level0Blocks.FLICKER.get().defaultBlockState();
                    case SECURITY_WALL, VAULT_FLOOR -> de.officerooms.block.ModBlocks.SECURITY_WALL.get().defaultBlockState();
                    case FILL -> de.officerooms.level0.Level0Blocks.WALLPAPER.get().defaultBlockState();
                    case WALL_WORN -> de.officerooms.level0.Level0Blocks.WALLPAPER_WORN.get().defaultBlockState();
                    case WALL_ARROW -> de.officerooms.level0.Level0Blocks.WALLPAPER_ARROW.get().defaultBlockState();
                    case WINDOW -> Blocks.GLASS.defaultBlockState();
                    case CARPET_STAINED -> de.officerooms.level0.Level0Blocks.CARPET_STAINED.get().defaultBlockState();
                    case CARPET_WET -> de.officerooms.level0.Level0Blocks.CARPET_WET.get().defaultBlockState();
                    case CEIL_STAINED -> de.officerooms.level0.Level0Blocks.CEILING_STAINED.get().defaultBlockState();
                    case CEIL_VOID -> de.officerooms.level0.Level0Blocks.CEILING_VOID.get().defaultBlockState();
                    case VENT -> de.officerooms.level0.Level0Blocks.VENT.get().defaultBlockState();
                    case HOLE -> Blocks.AIR.defaultBlockState();
                    case RAMP_E -> de.officerooms.level0.Level0Blocks.RAMP.get().defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.EAST);
                    case RAMP_S -> de.officerooms.level0.Level0Blocks.RAMP.get().defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH);
                    case STEP_S -> Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH);
                    case STEP_E -> Blocks.OAK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.EAST);
                    case DOOR_LOWER -> Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.EAST);
                    case DOOR_UPPER -> Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.EAST)
                            .setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                    case FRAME -> Blocks.STRIPPED_OAK_LOG.defaultBlockState();
                    case OUTLET_E -> outlet(Direction.EAST);
                    case OUTLET_W -> outlet(Direction.WEST);
                    case OUTLET_S -> outlet(Direction.SOUTH);
                    case OUTLET_N -> outlet(Direction.NORTH);
                };
            }
            mazeStates = ps;
        }
        return ps;
    }

    private void maze(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Maze.Site site = p.maze.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = mazeStates();
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                for (int off = 0; off < de.officerooms.megastructure.Maze.H; off++) {
                    de.officerooms.megastructure.Maze.Part part = site.part(lx, off, lz);
                    if (part == de.officerooms.megastructure.Maze.Part.OFFICE) {
                        continue;
                    }
                    int y = site.yBase + off;
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, ps[part.ordinal()], false);
                    if (part == de.officerooms.megastructure.Maze.Part.HOLE) {             // 0.33.0: through the slab, into the offices below
                        sections[chunk.getSectionIndex(y - 1)].setBlockState(dx, (y - 1) & 15, dz, Blocks.AIR.defaultBlockState(), false);
                    }
                }
            }
        }
    }

    // --- 0.14.0: The Abandoned Hotel ---------------------------------------------------------------

    private static BlockState[] hotelStates;

    private static BlockState[] hotelStates() {
        BlockState[] ps = hotelStates;
        if (ps == null) {
            ps = new BlockState[de.officerooms.megastructure.Hotel.Part.values().length];
            for (de.officerooms.megastructure.Hotel.Part part : de.officerooms.megastructure.Hotel.Part.values()) {
                ps[part.ordinal()] = de.officerooms.megastructure.HotelBlocks.state(part);
            }
            hotelStates = ps;
        }
        return ps;
    }

    private void hotel(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Hotel.Site site = p.hotel.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = hotelStates();
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        if (site.isGrand) {                                                    // 0.54.0
            de.officerooms.megastructure.GrandHotel g = site.grand();
            BlockState air = Blocks.AIR.defaultBlockState();
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int lx = bx + dx - baseX;
                    int lz = bz + dz - baseZ;
                    if (lx == 0 || lz == 0) {
                        continue;
                    }
                    int side = site.ringSide(lx, lz);
                    for (int off = 0; off < site.h; off++) {
                        int y = site.yBase + off;
                        boolean door = side >= 0 && off >= 7 && off <= 9 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                        sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, door ? air : de.officerooms.megastructure.GrandBlocks.state(g.at(lx, off, lz)), false);
                    }
                }
            }
            return;
        }
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < site.h; off++) {
                    int y = site.yBase + off;
                    boolean door = side >= 0 && off >= 7 && off <= 9 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.Hotel.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.Hotel.Part.OFFICE) {
                        continue;
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, ps[part.ordinal()], false);
                }
            }
        }
    }

    // --- 0.15.0: The Industrial Complex -------------------------------------------------------------

    private static BlockState[] industrialStates;

    private void industrial(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Industrial.Site site = p.industrial.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = industrialStates;
        if (ps == null) {
            ps = new BlockState[de.officerooms.megastructure.Industrial.Part.values().length];
            for (de.officerooms.megastructure.Industrial.Part part : de.officerooms.megastructure.Industrial.Part.values()) {
                ps[part.ordinal()] = de.officerooms.megastructure.IndustrialBlocks.state(part);
            }
            industrialStates = ps;
        }
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < site.h; off++) {
                    int y = site.yBase + off;
                    int r = off % 6;
                    boolean door = side >= 0 && r >= 1 && r <= 3 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.Industrial.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.Industrial.Part.OFFICE) {
                        continue;
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, ps[part.ordinal()], false);
                }
            }
        }
    }

    // --- 0.16.0: Level Fun ------------------------------------------------------------------------------

    private static BlockState[] funStates;

    private void levelFun(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.LevelFun.Site site = p.fun.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = funStates;
        if (ps == null) {
            ps = new BlockState[de.officerooms.megastructure.LevelFun.Part.values().length];
            for (de.officerooms.megastructure.LevelFun.Part part : de.officerooms.megastructure.LevelFun.Part.values()) {
                ps[part.ordinal()] = de.officerooms.megastructure.LevelFunBlocks.state(part);
            }
            funStates = ps;
        }
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < site.h; off++) {
                    int y = site.yBase + off;
                    boolean door = side >= 0 && off % 6 >= 1 && off % 6 <= 3 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.LevelFun.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.LevelFun.Part.OFFICE) {
                        continue;
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, ps[part.ordinal()], false);
                }
            }
        }
    }

    // --- 0.31.0: the abandoned cinema ----------------------------------------------------------------------------

    private static BlockState[] cinemaStates;

    private void cinema(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Cinema.Site site = p.cinema.site(rx, rz);
        if (site == null) {
            return;
        }
        if (site.isGrand) {                                                    // 0.55.0
            de.officerooms.megastructure.GrandCinema g = site.grand();
            BlockState air = Blocks.AIR.defaultBlockState();
            int ox = rx * p.regionBlocks, oz = rz * p.regionBlocks;
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int lx = bx + dx - ox;
                    int lz = bz + dz - oz;
                    if (lx == 0 || lz == 0) {
                        continue;
                    }
                    int side = site.ringSide(lx, lz);
                    for (int off = 0; off < de.officerooms.megastructure.Cinema.H; off++) {
                        int y = site.yBase + off;
                        int o = off % de.officerooms.megastructure.Cinema.FH;
                        boolean door = side >= 0 && o >= 1 && o <= 3 && wallDoor(sampler, p, side, ox, oz, bx + dx, y, bz + dz);
                        sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, door ? air : de.officerooms.megastructure.CinePalaceBlocks.state(g.at(lx, off, lz)), false);
                    }
                }
            }
            return;
        }
        BlockState[] ps = cinemaStates;
        if (ps == null) {
            ps = new BlockState[de.officerooms.megastructure.Cinema.Part.values().length];
            for (de.officerooms.megastructure.Cinema.Part part : de.officerooms.megastructure.Cinema.Part.values()) {
                ps[part.ordinal()] = de.officerooms.megastructure.CinemaBlocks.state(part);
            }
            cinemaStates = ps;
        }
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < de.officerooms.megastructure.Cinema.H; off++) {
                    int y = site.yBase + off;
                    boolean door = side >= 0 && off % de.officerooms.megastructure.Cinema.FH >= 1 && off % de.officerooms.megastructure.Cinema.FH <= 3 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.Cinema.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.Cinema.Part.OFFICE) {
                        continue;
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, ps[part.ordinal()], false);
                }
            }
        }
    }

    // --- 0.43.0: the Dead Mall ---------------------------------------------------------------------------------------

    private static BlockState[] mallStates;
    private static BlockState[] mallRails;

    private void mall(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.Mall.Site site = p.mall.site(rx, rz);
        if (site == null) {
            return;
        }
        if (site.isGrand) {                                                    // 0.56.0
            de.officerooms.megastructure.GrandMall g = site.grand();
            BlockState air = Blocks.AIR.defaultBlockState();
            int ox = rx * p.regionBlocks, oz = rz * p.regionBlocks;
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int lx = bx + dx - ox;
                    int lz = bz + dz - oz;
                    if (lx == 0 || lz == 0) {
                        continue;
                    }
                    int side = site.ringSide(lx, lz);
                    for (int off = 0; off < de.officerooms.megastructure.Mall.H; off++) {
                        int y = site.yBase + off;
                        int o = off % de.officerooms.megastructure.Mall.FH;
                        boolean door = side >= 0 && o >= 1 && o <= 3 && wallDoor(sampler, p, side, ox, oz, bx + dx, y, bz + dz);
                        sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, door ? air : de.officerooms.megastructure.GalleriaBlocks.state(g.at(lx, off, lz)), false);
                    }
                }
            }
            return;
        }
        BlockState[] ps = mallStates;
        if (ps == null) {
            de.officerooms.megastructure.Mall.Part[] parts = de.officerooms.megastructure.Mall.Part.values();
            ps = new BlockState[parts.length];
            for (de.officerooms.megastructure.Mall.Part part : parts) {
                ps[part.ordinal()] = de.officerooms.megastructure.MallBlocks.state(part);
            }
            BlockState[] rails = new BlockState[16];
            for (int m = 0; m < 16; m++) {
                rails[m] = de.officerooms.megastructure.MallBlocks.rail(m);
            }
            mallRails = rails;
            mallStates = ps;
        }
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        int fh = de.officerooms.megastructure.Mall.FH;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                for (int off = 0; off < de.officerooms.megastructure.Mall.H; off++) {
                    int y = site.yBase + off;
                    boolean door = side >= 0 && off % fh >= 1 && off % fh <= 3 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.Mall.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.Mall.Part.OFFICE) {
                        continue;
                    }
                    BlockState st = ps[part.ordinal()];
                    if (part == de.officerooms.megastructure.Mall.Part.RAIL) {
                        st = mallRails[mallRail(lx, lz)];
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, st, false);
                }
            }
        }
    }

    // --- 0.45.0: Lights Out -------------------------------------------------------------------------------------------

    private static BlockState[] loStates;
    private static BlockState[] loCaveStates;
    private static BlockState loFenceX;
    private static BlockState loFenceZ;

    private void lightsOut(BlockSampler sampler, ChunkAccess chunk, LevelChunkSection[] sections, int bx, int bz) {
        OfficePlanner p = sampler.planner();
        int rx = p.regionOf(bx);
        int rz = p.regionOf(bz);
        de.officerooms.megastructure.LightsOut.Site site = p.lightsOut.site(rx, rz);
        if (site == null) {
            return;
        }
        BlockState[] ps = loStates;
        if (ps == null) {
            de.officerooms.megastructure.LightsOut.Part[] parts = de.officerooms.megastructure.LightsOut.Part.values();
            ps = new BlockState[parts.length];
            for (de.officerooms.megastructure.LightsOut.Part part : parts) {
                ps[part.ordinal()] = de.officerooms.megastructure.LightsOutBlocks.state(part);
            }
            loFenceX = de.officerooms.megastructure.LightsOutBlocks.fence(true);
            loFenceZ = de.officerooms.megastructure.LightsOutBlocks.fence(false);
            loStates = ps;
        }
        if (site.cave) {                                                  // 0.46.0: the cavern
            BlockState[] cs = loCaveStates;
            if (cs == null) {
                de.officerooms.megastructure.LightsOut.Part[] parts = de.officerooms.megastructure.LightsOut.Part.values();
                cs = new BlockState[parts.length];
                for (de.officerooms.megastructure.LightsOut.Part part : parts) {
                    cs[part.ordinal()] = de.officerooms.megastructure.LightsOutBlocks.state(part, true);
                }
                loCaveStates = cs;
            }
            ps = cs;
        }
        int baseX = rx * p.regionBlocks;
        int baseZ = rz * p.regionBlocks;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = bx + dx - baseX;
                int lz = bz + dz - baseZ;
                if (lx == 0 || lz == 0) {
                    continue;
                }
                int side = site.ringSide(lx, lz);
                int mx = lx <= 80 ? lx : 160 - lx;
                int mz = lz <= 80 ? lz : 160 - lz;
                for (int off = 0; off < site.h; off++) {
                    int y = site.yBase + off;
                    boolean door = side >= 0 && off >= 1 && off <= 3 && wallDoor(sampler, p, side, baseX, baseZ, bx + dx, y, bz + dz);
                    de.officerooms.megastructure.LightsOut.Part part = site.part(lx, off, lz, door);
                    if (part == de.officerooms.megastructure.LightsOut.Part.OFFICE) {
                        continue;
                    }
                    BlockState st = ps[part.ordinal()];
                    if (part == de.officerooms.megastructure.LightsOut.Part.FENCE) {
                        st = mx <= mz ? loFenceZ : loFenceX;               // the fence runs along the side it is on
                    }
                    sections[chunk.getSectionIndex(y)].setBlockState(dx, y & 15, dz, st, false);
                }
            }
        }
    }

    private static int mallRail(int lx, int lz) {
        int m = 0;
        if (mallJoins(lx, lz - 1)) {
            m |= 1;
        }
        if (mallJoins(lx, lz + 1)) {
            m |= 2;
        }
        if (mallJoins(lx + 1, lz)) {
            m |= 4;
        }
        if (mallJoins(lx - 1, lz)) {
            m |= 8;
        }
        return m;
    }

    private static boolean mallJoins(int lx, int lz) {
        return de.officerooms.megastructure.Mall.railCell(lx, lz) || de.officerooms.megastructure.Mall.pillar(lx, lz);
    }

    public FurnishingPlanner furnishing(BlockSampler sampler) {
        return furnishers.computeIfAbsent(sampler.planner(), FurnishingPlanner::new);
    }

    public de.officerooms.special.SpecialDecorator specials(BlockSampler sampler) {
        return decorators.computeIfAbsent(sampler.planner(), pl -> new de.officerooms.special.SpecialDecorator(pl, sampler, furnishing(sampler)));
    }

    /**
     * Beleuchtung (Phase 2). Läuft in der FEATURES-Stufe, also nach der vollständigen Architektur und
     * vor der Lichtberechnung. Gesetzt werden nur Lichtquellen (mit OfficeCraft unsichtbare
     * Vanilla-Lichtblöcke, sonst Seelaternen); Möbel und Leuchtenmodelle setzt der
     * {@link FurnishingTicker} erst in Spielernähe.
     */
    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        BlockSampler sampler = sampler(level.getLevel().getChunkSource().randomState(), chunk);
        FurnishingPlanner fp = furnishing(sampler);
        long t0 = System.nanoTime();
        try {
            for (Placement pl : fp.lightsForChunk(chunk.getPos().x, chunk.getPos().z)) {
                if (pl.item().isLight()) {
                    FurnitureBuilder.placeWorldgenLight(level, pl);
                }
            }
        } catch (RuntimeException e) {
            OfficeRooms.LOGGER.error("Furnishing chunk {} failed", chunk.getPos(), e);
        }
        long t1 = System.nanoTime();
        try {
            de.officerooms.megastructure.PoolroomsDecorator.decorate(sampler.planner(), level, chunk);
            de.officerooms.megastructure.DeepEndDecorator.decorate(sampler.planner(), level, chunk);   // 0.51.0
            de.officerooms.megastructure.MegaDecorator.decorate(sampler.planner(), level, chunk);
        } catch (RuntimeException e) {
            OfficeRooms.LOGGER.error("Poolrooms in Chunk {} fehlgeschlagen", chunk.getPos(), e);
        }
        try {
            specials(sampler).decorate(level, chunk);
        } catch (RuntimeException e) {
            OfficeRooms.LOGGER.error("Special rooms in chunk {} failed", chunk.getPos(), e);
        }
        long t2 = System.nanoTime();
        PROF_LIGHT.addAndGet(t1 - t0);
        PROF_SPECIAL.addAndGet(t2 - t1);
        if (PROF_N.incrementAndGet() % 100 == 0) {
            OfficeRooms.LOGGER.debug("[Profile] 100 chunks: light {} ms, special rooms {} ms, fill {} ms",
                    PROF_LIGHT.getAndSet(0) / 1_000_000, PROF_SPECIAL.getAndSet(0) / 1_000_000, PROF_FILL.getAndSet(0) / 1_000_000);
        }
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // keine Höhlen
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
        // keine Oberfläche
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // keine Mobs
    }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState,
                                 StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager templateManager) {
        // No vanilla or foreign structures. 0.41.0: only our own invisible megastructure markers (for /locate).
        net.minecraft.world.level.ChunkPos cp = chunk.getPos();
        net.minecraft.core.SectionPos sp = net.minecraft.core.SectionPos.bottomOf(chunk);
        for (var set : structureState.possibleStructureSets()) {
            if (!set.unwrapKey().map(k -> k.location().getNamespace().equals(OfficeRoomsIds.MOD_ID)).orElse(false)
                    || !set.value().placement().isStructureChunk(structureState, cp.x, cp.z)) {
                continue;
            }
            for (var entry : set.value().structures()) {
                var structure = entry.structure().value();
                var start = structure.generate(registryAccess, this, getBiomeSource(), structureState.randomState(), templateManager,
                        structureState.getLevelSeed(), cp, 0, chunk, structure.biomes()::contains);
                if (start.isValid()) {
                    structureManager.setStartForStructure(sp, structure, start, chunk);
                }
            }
        }
    }

    @Override
    public int getGenDepth() {
        return de.officerooms.dimension.OfficeRoomsDimension.HEIGHT;
    }

    @Override
    public int getSeaLevel() {
        return -64;
    }

    @Override
    public int getMinY() {
        return -64;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        BlockSampler s = sampler(randomState, level);
        byte[] col = new byte[level.getHeight()];
        s.column(x, z, col);
        BlockState[] st = states();
        for (int i = col.length - 1; i >= 0; i--) {
            if (type.isOpaque().test(st[col[i]])) {
                return level.getMinBuildHeight() + i + 1;
            }
        }
        return level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        BlockSampler s = sampler(randomState, level);
        byte[] col = new byte[level.getHeight()];
        s.column(x, z, col);
        BlockState[] st = states();
        BlockState[] out = new BlockState[col.length];
        for (int i = 0; i < col.length; i++) {
            out[i] = st[col[i]];
        }
        return new NoiseColumn(level.getMinBuildHeight(), out);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        BlockSampler s = last;
        if (s == null) {
            return;
        }
        OfficePlanner p = s.planner();
        int rx = p.regionOf(pos.getX());
        int rz = p.regionOf(pos.getZ());
        int st = p.storeyOf(pos.getY());
        info.add("Office Rooms: region " + rx + "," + rz + " storey " + st);
        if (st >= 0 && st < p.storeys) {
            RegionLayout l = p.layout(rx, rz);
            int ux = (pos.getX() - rx * p.regionBlocks) / p.unit;
            int uz = (pos.getZ() - rz * p.regionBlocks) / p.unit;
            Room r = l.rawRoom(st, ux, uz);
            info.add("Room: " + (r == null ? "solid" : r.toString()));
        }
    }
}
