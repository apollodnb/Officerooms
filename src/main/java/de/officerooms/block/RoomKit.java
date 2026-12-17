package de.officerooms.block;

import de.officerooms.megastructure.CinemaBlocks;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 0.46.0: blocks of the new room types (content version 5): department carpets, risers and steps for raked seating
 * and stages, lecture seats and lecterns, lab benches and fume hoods, security glass, server racks with blinking
 * lights, cooling units and raised server floors, and the caution tape that marks the hidden security rooms.
 * Own designs, drawn in {@code tools/gen_0460c.py}.
 */
public final class RoomKit {

    private RoomKit() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static BlockBehaviour.Properties props(MapColor c, SoundType st, int light) {
        return Block.Properties.of().mapColor(c).strength(1.5F, 6F).sound(st).lightLevel(s -> light);
    }

    private static DeferredHolder<Block, Block> carpet(String name, MapColor c) {
        return reg(name, () -> new CarpetBlock(Block.Properties.of().mapColor(c).strength(0.3F).sound(SoundType.WOOL)));
    }

    private static DeferredHolder<Block, Block> cube(String name, MapColor c, SoundType st, int light) {
        return reg(name, () -> new Block(props(c, st, light)));
    }

    private static DeferredHolder<Block, Block> piece(String name, MapColor c, SoundType st, int light, double... box) {
        return reg(name, () -> new OfficeFurniture.Piece(props(c, st, light).noOcclusion(), box));
    }

    // --- department carpets (the grey one stays vanilla) ----------------------------------------------------------------
    public static final DeferredHolder<Block, Block> CARPET_BLUE = carpet("office_carpet_blue", MapColor.COLOR_BLUE);
    public static final DeferredHolder<Block, Block> CARPET_GREEN = carpet("office_carpet_green", MapColor.COLOR_GREEN);
    public static final DeferredHolder<Block, Block> CARPET_BURGUNDY = carpet("office_carpet_burgundy", MapColor.COLOR_RED);
    public static final DeferredHolder<Block, Block> CARPET_TEAL = carpet("office_carpet_teal", MapColor.COLOR_CYAN);
    public static final DeferredHolder<Block, Block> CARPET_BEIGE = carpet("office_carpet_beige", MapColor.SAND);

    // --- risers, steps, stages ---------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> RISER = cube("office_riser", MapColor.COLOR_GRAY, SoundType.WOOD, 0);
    public static final DeferredHolder<Block, Block> RISER_STAIRS = reg("office_riser_stairs",
            () -> new StairBlock(RISER.get().defaultBlockState(), props(MapColor.COLOR_GRAY, SoundType.WOOD, 0)));
    public static final DeferredHolder<Block, Block> STAGE = cube("office_stage", MapColor.WOOD, SoundType.WOOD, 0);
    public static final DeferredHolder<Block, Block> STAGE_STAIRS = reg("office_stage_stairs",
            () -> new StairBlock(STAGE.get().defaultBlockState(), props(MapColor.WOOD, SoundType.WOOD, 0)));

    // --- lecture halls -----------------------------------------------------------------------------------------------
    /** Part 0 seat, 1 seat with the writing tablet on the right. */
    public static final DeferredHolder<Block, Block> LECTURE_SEAT = piece("lecture_seat", MapColor.COLOR_RED, SoundType.WOOL, 0, 1, 0, 2, 15, 12, 15);
    public static final DeferredHolder<Block, Block> LECTERN = piece("office_lectern", MapColor.WOOD, SoundType.WOOD, 0, 2, 0, 3, 14, 16, 14);
    public static final DeferredHolder<Block, Block> SECURITY_GLASS = reg("security_glass", () -> new Block(props(MapColor.COLOR_LIGHT_GRAY, SoundType.GLASS, 0)
            .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));

    // --- labs --------------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> LAB_FLOOR = cube("lab_floor", MapColor.SNOW, SoundType.STONE, 0);
    /** Part 0 plain bench, 1 with a sink, 2 with flasks and a burner. */
    public static final DeferredHolder<Block, Block> LAB_BENCH = piece("lab_bench", MapColor.COLOR_BLACK, SoundType.STONE, 0, 0, 0, 0, 16, 16, 16);
    /** Part 0 lower (sash), 1 upper (hood). */
    public static final DeferredHolder<Block, Block> FUME_HOOD = piece("fume_hood", MapColor.SNOW, SoundType.METAL, 2, 0, 0, 1, 16, 16, 16);
    public static final DeferredHolder<Block, Block> EYEWASH = piece("lab_eyewash", MapColor.COLOR_GREEN, SoundType.METAL, 0, 4, 2, 11, 12, 14, 16);

    // --- server rooms ------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> SERVER_RACK_TOP = reg("server_rack_top", () -> new DecorBlock(props(MapColor.COLOR_BLACK, SoundType.METAL, 3)
            .noOcclusion(), Block.box(1, 0, 1, 15, 15, 15)));
    public static final DeferredHolder<Block, Block> SERVER_FLOOR = cube("server_floor", MapColor.COLOR_LIGHT_GRAY, SoundType.METAL, 0);
    /** Part 0 lower, 1 upper. */
    public static final DeferredHolder<Block, Block> COOLING_UNIT = piece("server_cooling_unit", MapColor.SNOW, SoundType.METAL, 2, 0, 0, 1, 16, 16, 16);
    public static final DeferredHolder<Block, Block> CABLE_TRAY = piece("cable_tray", MapColor.COLOR_YELLOW, SoundType.METAL, 0, 0, 12, 4, 16, 16, 12);

    // --- caution tape (0.46.0: marks the walk-through walls of the hidden security rooms) -------------------------------
    /** Part 0 top (band at the bottom edge), 1/2 sides (band at the left/right edge), 3/4 upper corners. */
    public static final DeferredHolder<Block, Block> CAUTION_TAPE = reg("caution_tape", () -> new OfficeFurniture.Piece(Block.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW).strength(0.2F).sound(SoundType.WOOL).noOcclusion().noCollission(), 0, 0, 15, 16, 16, 16));

    public static void init() {
    }

    public static BlockState p(DeferredHolder<Block, Block> b, Direction f, int part) {
        return b.get().defaultBlockState().setValue(DecorBlock.FACING, f).setValue(OfficeFurniture.Piece.PART, part);
    }

    public static BlockState f(DeferredHolder<Block, Block> b, Direction f) {
        return b.get().defaultBlockState().setValue(DecorBlock.FACING, f);
    }

    public static BlockState stairs(DeferredHolder<Block, Block> b, Direction facing) {
        return b.get().defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    /** Whether the block is an office carpet (grey or one of the department colours). */
    public static boolean isOfficeCarpet(BlockState s) {
        return s.is(net.minecraft.world.level.block.Blocks.GRAY_CARPET) || s.is(CARPET_BLUE.get()) || s.is(CARPET_GREEN.get())
                || s.is(CARPET_BURGUNDY.get()) || s.is(CARPET_TEAL.get()) || s.is(CARPET_BEIGE.get());
    }

    /** Department carpet of colour {@code k} (0 = the grey vanilla carpet). */
    public static BlockState carpet(int k) {
        return switch (k) {
            case 1 -> CARPET_BLUE.get().defaultBlockState();
            case 2 -> CARPET_GREEN.get().defaultBlockState();
            case 3 -> CARPET_BURGUNDY.get().defaultBlockState();
            case 4 -> CARPET_TEAL.get().defaultBlockState();
            case 5 -> CARPET_BEIGE.get().defaultBlockState();
            default -> net.minecraft.world.level.block.Blocks.GRAY_CARPET.defaultBlockState();
        };
    }
}
