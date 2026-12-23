package de.officerooms.meg;

import static de.officerooms.meg.MegBase.Y;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * 0.50.0: builds the M.E.G. base once (see {@link MegBase} for the plan). Own blocks for the architecture and the
 * special pieces; Refurbished Furniture (optional) for sofas, stools, tables, desks, the kitchen and the bath, with
 * own blocks standing in when that mod is missing. Never vanilla furniture.
 */
final class MegBuilder {

    private static final Direction N = Direction.NORTH;
    private static final Direction S = Direction.SOUTH;
    private static final Direction E = Direction.EAST;
    private static final Direction W = Direction.WEST;

    private final ServerLevel l;
    private final List<BlockPos> rf = new ArrayList<>();
    private final BlockState air = Blocks.AIR.defaultBlockState();

    MegBuilder(ServerLevel l) {
        this.l = l;
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    /** 0.57.0: only turning the furniture of an existing base, nothing else is touched. */
    private boolean turning;

    private void set(int x, int y, int z, BlockState s) {
        if (turning) {
            return;
        }
        l.setBlock(new BlockPos(x, y, z), s, 2);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    private static BlockState b(Supplier<Block> b) {
        return b.get().defaultBlockState();
    }

    private static BlockState f(Supplier<Block> b, Direction d) {
        return b.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState with(BlockState s, String prop, String value) {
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

    /**
     * A Refurbished Furniture block whose user side looks towards d (or the stand-in when that mod is not installed).
     * 0.57.0: that mod names the side the back points to (only the microwave names its front).
     */
    private BlockState furn(String id, Direction d, BlockState fallback) {
        Block blk = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("refurbished_furniture", id));
        if (blk == null || blk == Blocks.AIR) {
            return fallback;
        }
        BlockState s = blk.defaultBlockState();
        return d == null ? s : with(s, "facing", (id.endsWith("microwave") ? d : d.getOpposite()).getSerializedName());
    }

    private void put(int x, int y, int z, BlockState s) {
        if (turning) {
            turn(new BlockPos(x, y, z), s);
            return;
        }
        set(x, y, z, s);
        if (s.getBlock().builtInRegistryHolder().key().location().getNamespace().equals("refurbished_furniture")) {
            rf.add(new BlockPos(x, y, z));
        }
    }

    /** Turns the piece at p around if it still stands exactly as an older version of the base left it. */
    private void turn(BlockPos p, BlockState want) {
        BlockState now = l.getBlockState(p);
        Property<?> facing = null;
        for (Property<?> q : want.getProperties()) {
            if (q.getName().equals("facing")) {
                facing = q;
            }
        }
        if (facing == null || !now.is(want.getBlock()) || !want.getBlock().builtInRegistryHolder().key().location().getNamespace().equals("refurbished_furniture")
                || !(want.getValue(facing) instanceof Direction w) || now.getValue(facing) != w.getOpposite()) {
            return;
        }
        BlockState s = with(now, "facing", w.getSerializedName());
        for (Property<?> q : want.getProperties()) {
            if (q.getName().equals("type")) {
                s = with(s, "type", want.getValue(q).toString().toLowerCase(java.util.Locale.ROOT));      // the bath
            }
        }
        l.setBlock(p, s, 2 | 16);
        rf.add(p);
    }

    private void join() {
        for (BlockPos p : rf) {                                             // let sofas, tables and counters join up
            BlockState s = l.getBlockState(p);
            BlockState n = Block.updateFromNeighbourShapes(s, l, p);
            if (n != s) {
                l.setBlock(p, n, 2);
            }
        }
    }

    private void room(int[] r, Supplier<Block> floor, Supplier<Block> wall, boolean warm) {
        int x0 = r[0];
        int z0 = r[1];
        int x1 = r[2];
        int z1 = r[3];
        int h = r[4];
        fill(x0 - 1, Y + 1, z0 - 1, x1 + 1, Y + h, z1 + 1, b(wall));
        fill(x0, Y, z0, x1, Y, z1, b(floor));
        fill(x0, Y + 1, z0, x1, Y + h, z1, air);
        fill(x0, Y + h + 1, z0, x1, Y + h + 1, z1, b(MegBlocks.CEILING::get));
        for (int z = z0; z <= z1; z++) {
            for (int x = x0; x <= x1; x++) {
                boolean on = warm ? (x - x0) % 4 == 2 && (z - z0) % 4 == 2 : (z - z0) % 4 == 2 && x > x0 && x < x1;
                if (on) {
                    set(x, Y + h + 1, z, b(warm ? MegBlocks.LIGHT_WARM::get : MegBlocks.LIGHT::get));
                }
            }
        }
    }

    /** Indirect light: a glowing band along the top of the walls (only where the wall is still wall). */
    private void cove(int[] r, Supplier<Block> wall, boolean warm) {
        int y = Y + r[4];
        BlockState w = b(wall);
        BlockState light = b(warm ? MegBlocks.LIGHT_WARM::get : MegBlocks.LIGHT::get);
        for (int x = r[0] - 1; x <= r[2] + 1; x++) {
            for (int z = r[1] - 1; z <= r[3] + 1; z++) {
                boolean edge = x == r[0] - 1 || x == r[2] + 1 || z == r[1] - 1 || z == r[3] + 1;
                BlockPos p = new BlockPos(x, y, z);
                if (edge && l.getBlockState(p) == w) {
                    l.setBlock(p, light, 2);
                }
            }
        }
    }

    private void hole(int x0, int y0, int z0, int x1, int y1, int z1) {
        fill(x0, y0, z0, x1, y1, z1, air);
    }

    private void doors(int x, int z, Direction facing) {
        for (int k = 0; k < 2; k++) {
            boolean left = k == 1;                                          // seen in the direction it faces
            BlockState d = b(MegBlocks.DOOR::get).setValue(DoorBlock.FACING, facing)
                    .setValue(DoorBlock.HINGE, (facing == S) == left ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
            set(x + k, Y + 1, z, d.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            set(x + k, Y + 2, z, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    private void bed(Supplier<Block> bed, int hx, int hz, Direction toHead) {
        BlockState s = b(bed).setValue(BedBlock.FACING, toHead);
        set(hx, Y + 1, hz, s.setValue(BedBlock.PART, BedPart.HEAD));
        set(hx - toHead.getStepX(), Y + 1, hz - toHead.getStepZ(), s.setValue(BedBlock.PART, BedPart.FOOT));
    }

    // --- the floor -----------------------------------------------------------------------------------------------

    /** 0.51.0: bases built by 0.50.0 get the eleventh vitrine (and its spot) without being rebuilt. */
    void upgrade(int from) {
        if (from < 2) {
            set(40, Y + 1, 33, f(MegBlocks.VITRINE::get, E).setValue(MegBlocks.IDX, 10));
            set(40, Y + 7, 33, b(MegBlocks.LIGHT::get));
        }
        if (from < 3) {                                                     // 0.52.0: the twelfth (Level 11)
            set(40, Y + 1, 34, f(MegBlocks.VITRINE::get, E).setValue(MegBlocks.IDX, 11));
            set(40, Y + 7, 34, b(MegBlocks.LIGHT::get));
        }
        if (from < 4) {                                                     // 0.57.0: sofas, chairs, computers the right way round
            turning = true;
            reception();
            lounge();
            kitchen();
            conference();
            restWing();
            corridorAndOffices();
            turning = false;
            join();
        }
    }

    void build() {
        for (int cx = -1; cx <= (MegBase.X1 + 2) >> 4; cx++) {
            for (int cz = -1; cz <= (MegBase.Z1 + 2) >> 4; cz++) {
                l.getChunk(cx, cz);
            }
        }
        fill(0, Y - 1, 0, MegBase.X1, MegBase.TOP, MegBase.Z1, b(MegBlocks.WALL::get));
        room(MegBase.LOUNGE, MegBlocks.FLOOR_WOOD::get, MegBlocks.PANEL_WOOD::get, true);
        room(MegBase.RECEPTION, MegBlocks.FLOOR::get, MegBlocks.PANEL::get, false);
        room(MegBase.VESTIBULE, MegBlocks.FLOOR::get, MegBlocks.WALL::get, false);
        room(MegBase.KITCHEN, MegBlocks.FLOOR_WOOD::get, MegBlocks.PANEL::get, true);
        room(MegBase.CONFERENCE, MegBlocks.FLOOR::get, MegBlocks.PANEL_WOOD::get, false);
        room(new int[]{58, 10, 70, 36, 6}, MegBlocks.FLOOR_WOOD::get, MegBlocks.PANEL::get, true);
        room(MegBase.CORRIDOR, MegBlocks.FLOOR::get, MegBlocks.PANEL::get, false);
        for (int[] o : MegBase.OFFICES) {
            room(o, MegBlocks.FLOOR_WOOD::get, MegBlocks.PANEL_WOOD::get, true);
        }
        cove(MegBase.LOUNGE, MegBlocks.PANEL_WOOD::get, true);
        cove(MegBase.RECEPTION, MegBlocks.PANEL::get, false);
        cove(MegBase.KITCHEN, MegBlocks.PANEL::get, true);
        cove(MegBase.CONFERENCE, MegBlocks.PANEL_WOOD::get, true);
        cove(new int[]{58, 10, 70, 36, 6}, MegBlocks.PANEL::get, true);
        for (int[] o : MegBase.OFFICES) {
            cove(o, MegBlocks.PANEL_WOOD::get, true);
        }
        vestibule();
        reception();
        lounge();
        kitchen();
        conference();
        restWing();
        corridorAndOffices();
        join();
    }

    private void vestibule() {
        // dark security lobby: two elevators, a glowing path in the floor, a scanner arch, cameras, the emblem
        for (int z = 2; z <= 8; z++) {
            set(35, Y, z, b(MegBlocks.LIGHT::get));
            set(36, Y, z, b(MegBlocks.LIGHT::get));
        }
        for (int door : new int[]{30, 40}) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 2; col++) {
                    set(door + col, Y + 1 + row, 1, f(MegBlocks.ELEVATOR_DOOR::get, S).setValue(MegBlocks.PART6, row * 2 + col));
                }
            }
        }
        set(33, Y + 2, 2, f(MegBlocks.ELEVATOR_PANEL::get, S));
        set(38, Y + 2, 2, f(MegBlocks.ELEVATOR_PANEL::get, S));
        set(35, Y + 4, 2, f(MegBlocks.LOGO::get, S));
        for (int y = Y + 1; y <= Y + 3; y++) {
            set(33, y, 6, b(MegBlocks.SCANNER::get));
            set(38, y, 6, b(MegBlocks.SCANNER::get));
        }
        for (int x = 34; x <= 37; x++) {
            set(x, Y + 4, 6, b(MegBlocks.WALL::get));
        }
        set(35, Y + 4, 5, f(MegBlocks.LOGO::get, N));
        set(28, Y + 5, 2, f(MegBlocks.CAMERA::get, S));
        set(43, Y + 5, 2, f(MegBlocks.CAMERA::get, S));
        set(28, Y + 5, 8, f(MegBlocks.CAMERA::get, E));
        set(43, Y + 5, 8, f(MegBlocks.CAMERA::get, W));
        for (int z = 3; z <= 5; z++) {
            set(28, Y + 1, z, f(MegBlocks.BENCH::get, E));
            set(43, Y + 1, z, f(MegBlocks.BENCH::get, W));
        }
        set(28, Y + 1, 7, f(MegBlocks.PLANTER::get, N));
        set(43, Y + 1, 7, f(MegBlocks.PLANTER::get, N));
        // the glass front with the doors into reception
        for (int x = 29; x <= 42; x++) {
            for (int y = Y + 1; y <= Y + 5; y++) {
                set(x, y, 9, b(MegBlocks.GLASS::get));
            }
        }
        doors(35, 9, S);
        set(34, Y + 2, 8, f(MegBlocks.READER::get, N));
        set(37, Y + 2, 10, f(MegBlocks.READER::get, S));
    }

    private void reception() {
        // living wall with a water basin and two spouts
        for (int x = 20; x <= 27; x++) {
            for (int y = Y + 1; y <= Y + 7; y++) {
                set(x, y, 9, b(MegBlocks.LIVING_WALL::get));
            }
        }
        fill(21, Y - 1, 10, 26, Y - 1, 11, b(MegBlocks.FLOOR_TILE::get));
        fill(21, Y, 10, 26, Y, 11, Blocks.WATER.defaultBlockState());
        for (int x = 20; x <= 27; x++) {
            set(x, Y + 1, 12, b(MegBlocks.RIM::get));
        }
        for (int z = 10; z <= 11; z++) {
            set(20, Y + 1, z, b(MegBlocks.RIM::get));
            set(27, Y + 1, z, b(MegBlocks.RIM::get));
        }
        set(22, Y + 4, 10, f(MegBlocks.SPOUT::get, S));
        set(25, Y + 4, 10, f(MegBlocks.SPOUT::get, S));
        // the desk: light wood on white, a return, chair and screen; the emblem on a walnut wall behind
        for (int x = 41; x <= 46; x++) {
            set(x, Y + 1, 15, f(MegBlocks.COUNTER::get, N));
        }
        set(46, Y + 1, 16, f(MegBlocks.COUNTER::get, W));
        set(46, Y + 1, 17, f(MegBlocks.COUNTER::get, W));
        set(43, Y + 1, 17, f(MegBlocks.CHAIR::get, N));
        put(43, Y + 2, 15, furn("computer", S, f(MegBlocks.LOGO::get, S)));
        for (int x = 40; x <= 46; x++) {
            for (int y = Y + 1; y <= Y + 7; y++) {
                set(x, y, 21, b(MegBlocks.PANEL_WOOD::get));
            }
        }
        set(43, Y + 4, 20, f(MegBlocks.LOGO::get, N));
        // waiting area
        fill(29, Y, 14, 34, Y, 19, b(MegBlocks.RUG::get));
        for (int x = 30; x <= 33; x++) {
            put(x, Y + 1, 19, furn("gray_sofa", N, f(MegBlocks.CHAIR::get, N)));
        }
        put(29, Y + 1, 16, furn("gray_sofa", E, f(MegBlocks.CHAIR::get, E)));
        put(29, Y + 1, 17, furn("gray_sofa", E, f(MegBlocks.CHAIR::get, E)));
        put(31, Y + 1, 16, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
        put(32, Y + 1, 16, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
        set(34, Y + 1, 19, f(MegBlocks.FLOOR_LAMP::get, N));
        for (int[] p : new int[][]{{20, 20}, {39, 11}, {32, 11}, {50, 11}, {56, 11}, {56, 20}, {48, 20}}) {
            set(p[0], Y + 1, p[1], f(MegBlocks.PLANTER::get, N));
        }
        for (int z = 13; z <= 17; z++) {
            set(54, Y + 1, z, f(MegBlocks.BENCH::get, W));
        }
        // openings: lounge (west), kitchen and conference (south), rest wing (east)
        hole(19, Y + 1, 12, 19, Y + 6, 18);
        hole(28, Y + 1, 21, 31, Y + 4, 21);
        for (int x = 47; x <= 55; x++) {
            for (int y = Y + 1; y <= Y + 5; y++) {
                set(x, y, 21, b(MegBlocks.GLASS::get));
            }
        }
        hole(50, Y + 1, 21, 52, Y + 3, 21);
        hole(57, Y + 1, 14, 57, Y + 4, 16);
    }

    private void lounge() {
        // panorama windows into the fog, mullions every six blocks
        for (int z = 11; z <= 35; z++) {
            for (int y = Y + 1; y <= Y + 12; y++) {
                set(0, y, z, b(z % 6 == 0 ? MegBlocks.WALL::get : MegBlocks.GLASS::get));
            }
        }
        // chimney breast with a long gas fire, a mantel, the rug, sofas in a U, the dog's bed
        for (int x = 6; x <= 12; x++) {
            for (int y = Y + 1; y <= Y + 12; y++) {
                set(x, y, 10, b(MegBlocks.SURROUND::get));
            }
        }
        for (int k = 0; k < 3; k++) {
            set(8 + k, Y + 2, 10, f(MegBlocks.FIREPLACE::get, S).setValue(MegBlocks.PART3, k));
        }
        for (int x = 7; x <= 11; x++) {
            set(x, Y + 4, 11, b(MegBlocks.RIM::get));
        }
        fill(5, Y, 12, 13, Y, 17, b(MegBlocks.RUG::get));
        for (int x = 6; x <= 12; x++) {
            put(x, Y + 1, 18, furn("light_gray_sofa", N, f(MegBlocks.CHAIR::get, N)));
        }
        for (int z = 13; z <= 16; z++) {
            put(4, Y + 1, z, furn("light_gray_sofa", E, f(MegBlocks.CHAIR::get, E)));
            put(14, Y + 1, z, furn("light_gray_sofa", W, f(MegBlocks.CHAIR::get, W)));
        }
        for (int x = 8; x <= 10; x++) {
            put(x, Y + 1, 15, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
        }
        set(MegBase.DOG_BED.getX(), MegBase.DOG_BED.getY(), MegBase.DOG_BED.getZ(), f(MegBlocks.DOG_BED::get, S));
        set(4, Y + 1, 18, f(MegBlocks.FLOOR_LAMP::get, N));
        set(14, Y + 1, 18, f(MegBlocks.FLOOR_LAMP::get, N));
        set(7, Y + 11, 15, f(MegBlocks.PENDANT::get, N));
        set(11, Y + 11, 15, f(MegBlocks.PENDANT::get, N));
        // a second group looking out of the window, a reading nook, plants
        fill(3, Y, 25, 9, Y, 31, b(MegBlocks.RUG::get));
        for (int z = 26; z <= 30; z++) {
            put(8, Y + 1, z, furn("white_sofa", W, f(MegBlocks.CHAIR::get, W)));
        }
        put(5, Y + 1, 27, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
        put(5, Y + 1, 28, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
        set(2, Y + 1, 26, f(MegBlocks.CHAIR::get, E));
        set(2, Y + 1, 30, f(MegBlocks.CHAIR::get, E));
        set(2, Y + 1, 28, f(MegBlocks.FLOOR_LAMP::get, N));
        for (int[] p : new int[][]{{1, 11}, {17, 11}, {1, 36}, {17, 21}, {17, 36}, {1, 21}, {12, 33}}) {
            set(p[0], Y + 1, p[1], f(MegBlocks.PLANTER::get, N));
        }
        for (int z = 31; z <= 35; z++) {
            for (int y = Y + 1; y <= Y + 4; y++) {
                set(18, y, z, b(MegBlocks.BOOKSHELF::get));
            }
        }
        // a small bar along the south wall
        for (int x = 3; x <= 8; x++) {
            set(x, Y + 1, 35, f(MegBlocks.COUNTER::get, N));
            if (x % 2 == 1) {
                put(x, Y + 1, 34, furn("black_stool", null, f(MegBlocks.CHAIR::get, S)));
            }
        }
        for (int x = 3; x <= 8; x++) {
            set(x, Y + 3, 36, b(MegBlocks.BOOKSHELF::get));
        }
        set(5, Y + 6, 34, f(MegBlocks.PENDANT::get, N));
        set(7, Y + 6, 34, f(MegBlocks.PENDANT::get, N));
        put(12, Y + 4, 36, furn("television", N, air));
        hole(19, Y + 1, 26, 20, Y + 4, 29);                                  // into the kitchen
    }

    private void kitchen() {
        BlockState counterN = f(MegBlocks.COUNTER::get, N);
        for (int x = 22; x <= 34; x++) {
            put(x, Y + 1, 36, furn("white_kitchen_cabinetry", N, counterN));
            if (x <= 25 || x >= 31) {
                put(x, Y + 3, 36, furn("white_kitchen_storage_cabinet", N, counterN));
            }
        }
        put(27, Y + 1, 36, furn("white_kitchen_sink", N, counterN));
        put(30, Y + 1, 36, furn("light_stove", N, counterN));
        put(30, Y + 3, 36, furn("light_range_hood", N, air));
        set(23, Y + 2, 36, f(MegBlocks.COFFEE::get, N));
        put(33, Y + 2, 36, furn("light_microwave", N, air));
        put(25, Y + 2, 36, furn("light_toaster", N, air));
        for (int x = 36; x <= 37; x++) {
            put(x, Y + 1, 36, furn("light_fridge", N, counterN));
            put(x, Y + 2, 36, furn("light_freezer", N, counterN));
        }
        // island with bar stools, pendants above
        for (int x = 25; x <= 32; x++) {
            put(x, Y + 1, 29, furn("white_kitchen_cabinetry", N, counterN));
            put(x, Y + 1, 30, furn("white_kitchen_cabinetry", S, f(MegBlocks.COUNTER::get, S)));
            if (x % 2 == 0) {
                put(x, Y + 1, 28, furn("light_gray_stool", null, f(MegBlocks.CHAIR::get, S)));
            }
        }
        set(27, Y + 6, 29, f(MegBlocks.PENDANT::get, N));
        set(30, Y + 6, 29, f(MegBlocks.PENDANT::get, N));
        // dining table
        for (int x = 22; x <= 24; x++) {
            for (int z = 24; z <= 25; z++) {
                put(x, Y + 1, z, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
            }
            put(x, Y + 1, 23, furn("dark_oak_chair", S, f(MegBlocks.CHAIR::get, S)));
            put(x, Y + 1, 26, furn("dark_oak_chair", N, f(MegBlocks.CHAIR::get, N)));
        }
        set(23, Y + 6, 24, f(MegBlocks.PENDANT::get, N));
        set(38, Y + 1, 22, f(MegBlocks.PLANTER::get, N));
        set(21, Y + 1, 33, f(MegBlocks.PLANTER::get, N));
    }

    private void conference() {
        // ten vitrines along the west wall, the long table, the map wall, the checklist
        for (int i = 0; i < MegEvents.VITRINES.length; i++) {
            set(40, Y + 1, 23 + i, f(MegBlocks.VITRINE::get, E).setValue(MegBlocks.IDX, i));
        }
        for (int x = 44; x <= 52; x++) {
            int part = x == 44 ? 0 : x == 52 ? 2 : 1;
            set(x, Y + 1, 28, f(MegBlocks.CONF_TABLE::get, N).setValue(MegBlocks.PART3, part));
            set(x, Y + 1, 29, f(MegBlocks.CONF_TABLE::get, S).setValue(MegBlocks.PART3, 2 - part));
            if (x > 44 && x < 52 && x % 2 == 1) {
                set(x, Y + 1, 27, f(MegBlocks.CHAIR::get, S));
                set(x, Y + 1, 30, f(MegBlocks.CHAIR::get, N));
            }
        }
        set(43, Y + 1, 28, f(MegBlocks.CHAIR::get, E));
        set(53, Y + 1, 29, f(MegBlocks.CHAIR::get, W));
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 6; col++) {
                set(50 - col, Y + 2 + row, 36, f(MegBlocks.MAP_WALL::get, N).setValue(MegBlocks.TILE, row * 6 + col));
            }
        }
        set(55, Y + 2, 31, f(MegBlocks.CHECKLIST::get, W));
        set(55, Y + 4, 27, f(MegBlocks.LOGO::get, W));
        put(55, Y + 2, 24, furn("television", W, air));
        set(55, Y + 1, 35, f(MegBlocks.PLANTER::get, N));
        set(41, Y + 1, 35, f(MegBlocks.PLANTER::get, N));
        for (int z = 23; z <= 22 + MegEvents.VITRINES.length; z++) {
            set(40, Y + 7, z, b(MegBlocks.LIGHT::get));                     // spots over the vitrines
        }
    }

    private void restWing() {
        // sleep pods behind dividers, slim windows
        for (int z = 11; z <= 19; z += 2) {
            bed(MegBlocks.SLEEP_POD::get, 70, z, E);
            set(71, Y + 3, z, b(MegBlocks.GLASS::get));
            set(71, Y + 4, z, b(MegBlocks.GLASS::get));
        }
        for (int z = 12; z <= 18; z += 2) {
            fill(68, Y + 1, z, 70, Y + 3, z, b(MegBlocks.PANEL::get));
        }
        set(60, Y + 1, 10, f(MegBlocks.PLANTER::get, N));
        set(60, Y + 1, 20, f(MegBlocks.PLANTER::get, N));
        // library: walls of books, a window, two reading chairs
        fill(60, Y + 1, 21, 70, Y + 6, 21, b(MegBlocks.PANEL_WOOD::get));
        fill(60, Y + 1, 29, 70, Y + 6, 29, b(MegBlocks.PANEL_WOOD::get));
        fill(61, Y + 1, 22, 70, Y + 4, 22, b(MegBlocks.BOOKSHELF::get));
        fill(61, Y + 1, 28, 70, Y + 4, 28, b(MegBlocks.BOOKSHELF::get));
        fill(63, Y, 23, 69, Y, 27, b(MegBlocks.RUG::get));
        fill(71, Y + 2, 23, 71, Y + 5, 27, b(MegBlocks.GLASS::get));
        set(67, Y + 1, 24, f(MegBlocks.CHAIR::get, E));
        set(67, Y + 1, 26, f(MegBlocks.CHAIR::get, E));
        set(67, Y + 1, 25, f(MegBlocks.FLOOR_LAMP::get, N));
        put(64, Y + 1, 25, furn("dark_oak_table", null, f(MegBlocks.COUNTER::get, N)));
        set(64, Y + 1, 24, f(MegBlocks.CHAIR::get, S));
        // spa: tiles, two rain showers with a glass divider, a bath, a basin, a slatted bench
        fill(60, Y, 30, 70, Y, 36, b(MegBlocks.FLOOR_TILE::get));
        fill(60, Y + 1, 37, 70, Y + 6, 37, b(MegBlocks.FLOOR_TILE::get));
        fill(71, Y + 1, 30, 71, Y + 6, 36, b(MegBlocks.FLOOR_TILE::get));
        fill(60, Y + 1, 30, 60, Y + 4, 36, b(MegBlocks.GLASS::get));
        hole(60, Y + 1, 32, 60, Y + 3, 33);
        set(62, Y + 6, 35, b(MegBlocks.SHOWER::get));
        set(66, Y + 6, 35, b(MegBlocks.SHOWER::get));
        fill(64, Y + 1, 34, 64, Y + 4, 36, b(MegBlocks.GLASS::get));
        put(69, Y + 1, 31, with(furn("white_bath", S, air), "type", "head"));
        put(69, Y + 1, 32, with(furn("white_bath", S, air), "type", "bottom"));
        put(70, Y + 1, 35, furn("white_basin", W, air));
        for (int x = 61; x <= 63; x++) {
            set(x, Y + 1, 30, f(MegBlocks.BENCH::get, S));
        }
        set(70, Y + 1, 30, f(MegBlocks.PLANTER::get, N));
        set(66, Y + 1, 30, f(MegBlocks.PLANTER::get, N));
        set(70, Y + 1, 33, f(MegBlocks.FLOOR_LAMP::get, W));
        fill(61, Y + 1, 31, 62, Y + 1, 31, f(MegBlocks.BENCH::get, S));
        fill(71, Y + 4, 31, 71, Y + 4, 35, b(MegBlocks.GLASS::get));
        // the hallway down to the corridor
        hole(58, Y + 1, 37, 59, Y + 4, 37);
    }

    private void corridorAndOffices() {
        hole(8, Y + 1, 37, 10, Y + 4, 37);                                   // lounge
        hole(35, Y + 1, 37, 35, Y + 4, 37);                                  // kitchen (beside the fridge)
        hole(53, Y + 1, 37, 54, Y + 4, 37);                                  // conference (clear of the map wall)
        for (int x = 2; x <= 69; x += 6) {
            set(x, Y + 1, 38, f(MegBlocks.PLANTER::get, N));
        }
        for (int i = 0; i < 4; i++) {
            int[] o = MegBase.OFFICES[i];
            int dx = MegBase.OFFICE_DOOR_X[i];
            doors(dx, 41, S);
            set(dx - 1, Y + 2, 40, f(MegBlocks.READER::get, N));
            set(dx + 2, Y + 2, 42, f(MegBlocks.READER::get, S));
            int cx = (o[0] + o[2]) / 2;
            // windows into the fog (corner offices on two sides)
            fill(o[0] + 1, Y + 2, 53, o[2] - 1, Y + 5, 53, b(MegBlocks.GLASS::get));
            if (i == 0) {
                fill(0, Y + 2, 43, 0, Y + 5, 51, b(MegBlocks.GLASS::get));
            }
            if (i == 3) {
                fill(71, Y + 2, 43, 71, Y + 5, 51, b(MegBlocks.GLASS::get));
            }
            // desk facing the door, the chair behind it, two visitor chairs, a computer
            fill(cx - 2, Y, 46, cx + 2, Y, 51, b(MegBlocks.RUG::get));
            for (int x = cx - 1; x <= cx + 1; x++) {
                put(x, Y + 1, 49, furn("dark_oak_desk", N, f(MegBlocks.COUNTER::get, N)));
            }
            set(cx, Y + 1, 50, f(MegBlocks.CHAIR::get, N));
            set(cx - 1, Y + 1, 47, f(MegBlocks.CHAIR::get, S));
            set(cx + 1, Y + 1, 47, f(MegBlocks.CHAIR::get, S));
            put(cx, Y + 2, 49, furn("computer", S, air));
            // bed against the side wall, cabinets, a lamp, a plant
            bed(MegBlocks.EXEC_BED::get, o[0], 45, W);
            put(o[2], Y + 1, 43, furn("dark_oak_storage_cabinet", W, Blocks.BARREL.defaultBlockState()));
            put(o[2], Y + 1, 44, furn("dark_oak_storage_cabinet", W, Blocks.BARREL.defaultBlockState()));
            set(o[0], Y + 1, 51, f(MegBlocks.FLOOR_LAMP::get, N));
            set(o[2], Y + 1, 52, f(MegBlocks.PLANTER::get, N));
            fill(o[0], Y + 1, 47, o[0], Y + 3, 48, b(MegBlocks.BOOKSHELF::get));
            // lounge corner by the window: an L of sofas and a low table
            int sx = o[2] - 4;
            for (int x = sx; x <= o[2] - 1; x++) {
                put(x, Y + 1, 52, furn("white_sofa", N, f(MegBlocks.CHAIR::get, N)));
            }
            put(sx - 1, Y + 1, 51, furn("white_sofa", E, f(MegBlocks.CHAIR::get, E)));
            put(sx - 1, Y + 1, 50, furn("white_sofa", E, f(MegBlocks.CHAIR::get, E)));
            put(sx + 1, Y + 1, 50, furn("oak_table", null, f(MegBlocks.COUNTER::get, N)));
            put(sx + 2, Y + 1, 50, furn("oak_table", null, f(MegBlocks.COUNTER::get, N)));
            put(cx + 4, Y + 3, 42, furn("television", S, air));
            set(o[0] + 1, Y + 1, 42, f(MegBlocks.PLANTER::get, N));
            set(o[2], Y + 6, 47, f(MegBlocks.PENDANT::get, N));
        }
    }
}
