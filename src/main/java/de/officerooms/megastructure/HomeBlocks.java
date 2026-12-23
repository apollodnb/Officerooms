package de.officerooms.megastructure;

import de.officerooms.block.DecorBlock;
import de.officerooms.block.ModBlocks;
import de.officerooms.block.OfficeFurniture;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 0.46.0: blocks of the natural Neighbourhood (content version 5): house siding, windows, floorboards, the night
 * ceiling and fog walls, and the home furniture (sofas, kitchens, beds, bathrooms, lamps, pictures, mailboxes,
 * garden lamps, benches). Own designs, drawn in {@code tools/gen_0460.py}. Furniture pieces use
 * {@link OfficeFurniture.Piece}: FACING is the front side (where you stand or sit), PART is the piece of a set.
 */
public final class HomeBlocks {

    private HomeBlocks() {
    }

    private static BlockBehaviour.Properties props(MapColor c, SoundType st, ToIntFunction<BlockState> light) {
        return Block.Properties.of().mapColor(c).strength(1.5F, 4F).sound(st).noOcclusion().lightLevel(light);
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static DeferredHolder<Block, Block> cube(String name, MapColor c, SoundType st) {
        return reg(name, () -> new Block(Block.Properties.of().mapColor(c).strength(1.5F, 6F).sound(st)));
    }

    private static DeferredHolder<Block, Block> piece(String name, MapColor c, SoundType st, double... box) {
        return reg(name, () -> new OfficeFurniture.Piece(props(c, st, s -> 0), box));
    }

    private static DeferredHolder<Block, Block> lampPiece(String name, MapColor c, int litPart, int light, double... box) {
        return reg(name, () -> new OfficeFurniture.Piece(props(c, SoundType.LANTERN,
                s -> s.getValue(OfficeFurniture.Piece.PART) == litPart ? light : 0), box));
    }

    // --- building -----------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> NIGHT_CEILING = cube("hood_night_ceiling", MapColor.COLOR_BLACK, SoundType.STONE);
    public static final DeferredHolder<Block, Block> FOG_WALL = cube("hood_fog_wall", MapColor.COLOR_GRAY, SoundType.STONE);
    public static final DeferredHolder<Block, Block> SIDING_WHITE = cube("home_siding_white", MapColor.SNOW, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> SIDING_BLUE = cube("home_siding_blue", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> SIDING_SAGE = cube("home_siding_sage", MapColor.COLOR_LIGHT_GREEN, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> SIDING_BEIGE = cube("home_siding_beige", MapColor.SAND, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> TRIM = cube("home_trim", MapColor.SNOW, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> FLOORBOARDS = cube("home_floorboards", MapColor.WOOD, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> WINDOW = reg("home_window", () -> new Block(Block.Properties.of().mapColor(MapColor.SNOW)
            .strength(0.6F).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false)));
    public static final DeferredHolder<Block, Block> WINDOW_BOARDED = cube("home_window_boarded", MapColor.WOOD, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> RUG = reg("home_rug", () -> new DecorBlock(props(MapColor.COLOR_RED, SoundType.WOOL, s -> 0),
            Block.box(0, 0, 0, 16, 1, 16)));

    // --- furniture ------------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> SOFA = piece("home_sofa", MapColor.COLOR_GREEN, SoundType.WOOL, 0, 0, 2, 16, 9, 16);
    public static final DeferredHolder<Block, Block> ARMCHAIR = piece("home_armchair", MapColor.COLOR_BROWN, SoundType.WOOL, 1, 0, 2, 15, 9, 16);
    public static final DeferredHolder<Block, Block> COFFEE_TABLE = piece("home_coffee_table", MapColor.WOOD, SoundType.WOOD, 1, 0, 2, 15, 7, 14);
    public static final DeferredHolder<Block, Block> TV_CABINET = piece("home_tv_cabinet", MapColor.WOOD, SoundType.WOOD, 0, 0, 3, 16, 10, 16);
    public static final DeferredHolder<Block, Block> CRT_TV = piece("home_crt_tv", MapColor.COLOR_GRAY, SoundType.METAL, 2, 0, 3, 14, 12, 15);
    public static final DeferredHolder<Block, Block> BOOKCASE = piece("home_bookcase", MapColor.WOOD, SoundType.WOOD, 0, 0, 4, 16, 16, 16);
    public static final DeferredHolder<Block, Block> FRIDGE = piece("home_fridge", MapColor.SNOW, SoundType.METAL, 1, 0, 2, 15, 16, 16);
    /** Part 0 counter with drawers, 1 stove, 2 sink. */
    public static final DeferredHolder<Block, Block> COUNTER = piece("home_counter", MapColor.SNOW, SoundType.WOOD, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> WALL_CABINET = piece("home_wall_cabinet", MapColor.SNOW, SoundType.WOOD, 0, 2, 8, 16, 14, 16);
    public static final DeferredHolder<Block, Block> DINING_TABLE = piece("home_dining_table", MapColor.WOOD, SoundType.WOOD, 0, 0, 0, 16, 13, 16);
    public static final DeferredHolder<Block, Block> DINING_CHAIR = piece("home_dining_chair", MapColor.WOOD, SoundType.WOOD, 3, 0, 3, 13, 9, 13);
    /** Part 0 pole, 1 shade (off), 2 shade (left on). */
    public static final DeferredHolder<Block, Block> FLOOR_LAMP = lampPiece("home_floor_lamp", MapColor.TERRACOTTA_WHITE, 2, 10, 5, 0, 5, 11, 16, 11);
    public static final DeferredHolder<Block, Block> PENDANT = piece("home_pendant", MapColor.TERRACOTTA_WHITE, SoundType.LANTERN, 4, 4, 4, 12, 16, 12);
    /** Part 0 head end, 1 foot end. FACING points from the head to the foot. */
    public static final DeferredHolder<Block, Block> BED = piece("home_bed", MapColor.COLOR_BLUE, SoundType.WOOL, 0, 0, 0, 16, 9, 16);
    public static final DeferredHolder<Block, Block> NIGHTSTAND = piece("home_nightstand", MapColor.WOOD, SoundType.WOOD, 2, 0, 2, 14, 10, 14);
    /** Part 0 lower, 1 upper. */
    public static final DeferredHolder<Block, Block> WARDROBE = piece("home_wardrobe", MapColor.WOOD, SoundType.WOOD, 0, 0, 2, 16, 16, 16);
    public static final DeferredHolder<Block, Block> DESK = piece("home_desk", MapColor.WOOD, SoundType.WOOD, 0, 0, 2, 16, 13, 16);
    /** Part 0 left end, 1 right end (with the tap). */
    public static final DeferredHolder<Block, Block> BATHTUB = piece("home_bathtub", MapColor.SNOW, SoundType.STONE, 0, 0, 1, 16, 9, 16);
    public static final DeferredHolder<Block, Block> TOILET = piece("home_toilet", MapColor.SNOW, SoundType.STONE, 3, 0, 2, 13, 14, 16);
    /** Parts 0–3: four different pictures. */
    public static final DeferredHolder<Block, Block> PICTURE = piece("home_picture", MapColor.WOOD, SoundType.WOOD, 1, 2, 15, 15, 14, 16);
    /** Part 0 post, 1 box. */
    public static final DeferredHolder<Block, Block> MAILBOX = piece("home_mailbox", MapColor.COLOR_BLACK, SoundType.METAL, 4, 0, 3, 12, 16, 13);
    /** Part 0 off, 1 left on. */
    public static final DeferredHolder<Block, Block> PORCH_LIGHT = lampPiece("home_porch_light", MapColor.COLOR_BLACK, 1, 9, 5, 3, 12, 11, 13, 16);
    /** Part 0 pole, 1 head (off), 2 head (on). */
    public static final DeferredHolder<Block, Block> LAMP_POST = lampPiece("hood_lamp_post", MapColor.COLOR_BLACK, 2, 12, 5, 0, 5, 11, 16, 11);
    /** Part 0 left, 1 right. */
    public static final DeferredHolder<Block, Block> BENCH = piece("hood_bench", MapColor.WOOD, SoundType.WOOD, 0, 0, 3, 16, 12, 15);

    public static void init() {
    }

    // --- states -----------------------------------------------------------------------------------------------------

    public static BlockState p(DeferredHolder<Block, Block> b, Direction f, int part) {
        return b.get().defaultBlockState().setValue(DecorBlock.FACING, f).setValue(OfficeFurniture.Piece.PART, part);
    }

    private static BlockState[] cache;

    /** Block state of a Neighbourhood part in the natural (content version 5) Neighbourhood. */
    public static BlockState state(Neighbourhood.Part part) {
        BlockState[] c = cache;
        if (c == null) {
            Neighbourhood.Part[] all = Neighbourhood.Part.values();
            c = new BlockState[all.length];
            for (Neighbourhood.Part q : all) {
                c[q.ordinal()] = make(q);
            }
            cache = c;
        }
        return c[part.ordinal()];
    }

    private static BlockState door(boolean open, boolean upper) {
        return Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH).setValue(DoorBlock.OPEN, open)
                .setValue(DoorBlock.HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
    }

    private static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    private static BlockState make(Neighbourhood.Part q) {
        Direction n = Direction.NORTH, s = Direction.SOUTH, e = Direction.EAST, w = Direction.WEST;
        return switch (q) {
            case AIR, OFFICE -> Blocks.AIR.defaultBlockState();
            case HALL_WALL -> FOG_WALL.get().defaultBlockState();
            case CEILING -> NIGHT_CEILING.get().defaultBlockState();
            case STREET, LINE, SIDEWALK, PATH -> Blocks.DIRT_PATH.defaultBlockState();
            case LAWN -> Blocks.GRASS_BLOCK.defaultBlockState();
            case FENCE, RAIL -> Blocks.SPRUCE_FENCE.defaultBlockState();
            case H_FLOOR, H_ATTIC, BOARD -> FLOORBOARDS.get().defaultBlockState();
            case H_WALL -> SIDING_WHITE.get().defaultBlockState();
            case H_CORNER -> TRIM.get().defaultBlockState();
            case GLASS -> WINDOW.get().defaultBlockState();
            case ROOF -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case ROOF_S -> Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, s);
            case ROOF_N -> Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, n);
            case CHIMNEY -> Blocks.BRICKS.defaultBlockState();
            case DOOR_LO -> door(false, false);
            case DOOR_HI -> door(false, true);
            case DOOR_OPEN_LO -> door(true, false);
            case DOOR_OPEN_HI -> door(true, true);
            case STAIR_E -> Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, e);
            case POST, STREET_LAMP_LIT, STREET_LAMP, MAILBOX, SHELF, SOFA, TABLE_LEG, TABLE_TOP, TV, TV_STAND, CARPET, BED, LAMP,
                 LANTERN, WARDROBE -> Blocks.AIR.defaultBlockState();
            case SAND -> Blocks.SAND.defaultBlockState();
            case CHAIN -> Blocks.CHAIN.defaultBlockState();
            case SEAT -> Blocks.SPRUCE_SLAB.defaultBlockState();
            case TRUNK -> Blocks.OAK_LOG.defaultBlockState();
            case LEAVES -> leaves(Blocks.OAK_LEAVES);
            // 0.46.0
            case DIRT -> Blocks.DIRT.defaultBlockState();
            case COARSE_DIRT -> Blocks.COARSE_DIRT.defaultBlockState();
            case MOSSY_PATH -> Blocks.MOSS_BLOCK.defaultBlockState();
            case PORCH -> Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            case DOORMAT -> de.officerooms.block.RoomDecorBlocks.DOORMAT.get().defaultBlockState();
            case GRASS_TUFT -> Blocks.SHORT_GRASS.defaultBlockState();
            case FERN -> Blocks.FERN.defaultBlockState();
            case FLOWER_Y -> Blocks.DANDELION.defaultBlockState();
            case FLOWER_R -> Blocks.POPPY.defaultBlockState();
            case FLOWER_B -> Blocks.CORNFLOWER.defaultBlockState();
            case FLOWER_W -> Blocks.OXEYE_DAISY.defaultBlockState();
            case FLOWER_A -> Blocks.AZURE_BLUET.defaultBlockState();
            case HEDGE -> leaves(Blocks.AZALEA_LEAVES);
            case BIRCH_LOG -> Blocks.BIRCH_LOG.defaultBlockState();
            case BIRCH_LEAVES -> leaves(Blocks.BIRCH_LEAVES);
            case SPRUCE_LOG -> Blocks.SPRUCE_LOG.defaultBlockState();
            case SPRUCE_LEAVES -> leaves(Blocks.SPRUCE_LEAVES);
            case WATER -> Blocks.WATER.defaultBlockState();
            case LILY -> Blocks.LILY_PAD.defaultBlockState();
            case SIDING_BLUE -> SIDING_BLUE.get().defaultBlockState();
            case SIDING_SAGE -> SIDING_SAGE.get().defaultBlockState();
            case SIDING_BEIGE -> SIDING_BEIGE.get().defaultBlockState();
            case WINDOW_BOARDED -> WINDOW_BOARDED.get().defaultBlockState();
            case RUG -> RUG.get().defaultBlockState();
            case SOFA_0 -> p(SOFA, e, 0);
            case SOFA_1 -> p(SOFA, e, 1);
            case SOFA_2 -> p(SOFA, e, 2);
            case ARMCHAIR_N -> p(ARMCHAIR, n, 0);
            case COFFEE_TABLE -> p(COFFEE_TABLE, n, 0);
            case TV_CABINET_W -> p(TV_CABINET, w, 0);
            case CRT_TV_W -> p(CRT_TV, w, 0);
            case BOOKCASE_LO -> p(BOOKCASE, w, 0);
            case BOOKCASE_HI -> p(BOOKCASE, w, 1);
            case FRIDGE_LO -> p(FRIDGE, e, 0);
            case FRIDGE_HI -> p(FRIDGE, e, 1);
            case COUNTER_E -> p(COUNTER, e, 0);
            case STOVE_E -> p(COUNTER, e, 1);
            case SINK_E -> p(COUNTER, e, 2);
            case WALL_CABINET_E -> p(WALL_CABINET, e, 0);
            case DINING_TABLE -> p(DINING_TABLE, n, 0);
            case CHAIR_E -> p(DINING_CHAIR, e, 0);
            case CHAIR_W -> p(DINING_CHAIR, w, 0);
            case CHAIR_N -> p(DINING_CHAIR, n, 0);
            case FLOOR_LAMP_LO -> p(FLOOR_LAMP, n, 0);
            case FLOOR_LAMP_HI -> p(FLOOR_LAMP, n, 1);
            case FLOOR_LAMP_ON -> p(FLOOR_LAMP, n, 2);
            case PENDANT -> p(PENDANT, n, 0);
            case BED_HEAD -> p(BED, s, 0);
            case BED_FOOT -> p(BED, s, 1);
            case NIGHTSTAND -> p(NIGHTSTAND, s, 0);
            case WARDROBE_LO_E -> p(WARDROBE, e, 0);
            case WARDROBE_HI_E -> p(WARDROBE, e, 1);
            case WARDROBE_LO_W -> p(WARDROBE, w, 0);
            case WARDROBE_HI_W -> p(WARDROBE, w, 1);
            case DESK_S -> p(DESK, s, 0);
            case TUB_0 -> p(BATHTUB, n, 0);
            case TUB_1 -> p(BATHTUB, n, 1);
            case TOILET_W -> p(TOILET, w, 0);
            case PICTURE_S0 -> p(PICTURE, s, 0);
            case PICTURE_S1 -> p(PICTURE, s, 1);
            case PICTURE_N2 -> p(PICTURE, n, 2);
            case PICTURE_N3 -> p(PICTURE, n, 3);
            case MAILBOX_POST -> p(MAILBOX, n, 0);
            case MAILBOX_BOX -> p(MAILBOX, n, 1);
            case PORCH_LAMP -> p(PORCH_LIGHT, n, 0);
            case PORCH_LAMP_ON -> p(PORCH_LIGHT, n, 1);
            case LAMP_POLE -> p(LAMP_POST, n, 0);
            case LAMP_HEAD -> p(LAMP_POST, n, 1);
            case LAMP_HEAD_ON -> p(LAMP_POST, n, 2);
            case BENCH_0 -> p(BENCH, s, 0);
            case BENCH_1 -> p(BENCH, s, 1);
            case CITY_GATE -> de.officerooms.city.CityBlocks.PASSAGE.get().defaultBlockState();
            case ASPHALT -> de.officerooms.city.CityBlocks.ASPHALT.get().defaultBlockState();
            case SIGN_EAST -> de.officerooms.city.CityBlocks.ARROW_SIGN.get().defaultBlockState().setValue(de.officerooms.block.DecorBlock.FACING, w)
                    .setValue(de.officerooms.city.CityBlocks.ArrowSign.AHEAD, true);
            case SIGN_SOUTH -> de.officerooms.city.CityBlocks.ARROW_SIGN.get().defaultBlockState().setValue(de.officerooms.block.DecorBlock.FACING, w)
                    .setValue(de.officerooms.city.CityBlocks.ArrowSign.RIGHT, true);
            case SIGN_NORTH -> de.officerooms.city.CityBlocks.ARROW_SIGN.get().defaultBlockState().setValue(de.officerooms.block.DecorBlock.FACING, w);
            case PLANT -> de.officerooms.block.RoomDecorBlocks.decor("office_plant", Direction.SOUTH);
        };
    }
}
