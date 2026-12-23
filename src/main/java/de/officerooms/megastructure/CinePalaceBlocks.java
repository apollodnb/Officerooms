package de.officerooms.megastructure;

import de.officerooms.block.DecorBlock;
import de.officerooms.block.ModBlocks;
import de.officerooms.city.CityBlocks;
import de.officerooms.core.ModSounds;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.megastructure.GrandCinema.P;
import de.officerooms.room.OfficePlanner;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.55.0: blocks of the picture palace (own designs, drawn by tools/gen_0550.py), their states and the decoration pass. */
public final class CinePalaceBlocks {

    private CinePalaceBlocks() {
    }

    public static void init() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register("cine_" + name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register("cine_" + name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static Block.Properties wood() {
        return Block.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.6F, 4F).sound(SoundType.WOOD);
    }

    private static Block.Properties stone() {
        return Block.Properties.of().mapColor(MapColor.QUARTZ).strength(2F, 6F).sound(SoundType.STONE);
    }

    private static Block.Properties wool() {
        return Block.Properties.of().mapColor(MapColor.COLOR_RED).strength(1F, 3F).sound(SoundType.WOOL);
    }

    private static Block.Properties metal() {
        return Block.Properties.of().mapColor(MapColor.GOLD).strength(1.5F, 6F).sound(SoundType.METAL);
    }

    private static DeferredHolder<Block, Block> cube(String name, Supplier<Block.Properties> p, int light) {
        return reg(name, () -> new Block(p.get().lightLevel(s -> light)));
    }

    private static DeferredHolder<Block, Block> piece(String name, Supplier<Block.Properties> p, int light, double... b) {
        return reg(name, () -> new CinemaBlocks.Turned(p.get().noOcclusion().lightLevel(s -> light), b[0], b[1], b[2], b[3], b[4], b[5]));
    }

    static final String[] STYLES = {"burgundy", "red", "blue", "deco"};
    static final DeferredHolder<Block, Block>[] WALL = four(s -> cube("wall_" + s, CinePalaceBlocks::wool, 0));
    static final DeferredHolder<Block, Block>[] TRIM = four(s -> cube("trim_" + s, CinePalaceBlocks::wood, 0));
    static final DeferredHolder<Block, Block>[] CARPET = four(s -> cube("carpet_" + s, CinePalaceBlocks::wool, 0));
    static final DeferredHolder<Block, Block>[] STAIR = four(s -> stairs("carpet_stairs_" + s, CinePalaceBlocks::wool));
    static final DeferredHolder<Block, Block>[] CEIL = four(s -> cube("ceiling_" + s, CinePalaceBlocks::stone, 0));

    @SuppressWarnings("unchecked")
    private static DeferredHolder<Block, Block>[] four(java.util.function.Function<String, DeferredHolder<Block, Block>> f) {
        DeferredHolder<Block, Block>[] a = new DeferredHolder[4];
        for (int i = 0; i < 4; i++) {
            a[i] = f.apply(STYLES[i]);
        }
        return a;
    }

    private static DeferredHolder<Block, Block> stairs(String name, Supplier<Block.Properties> p) {
        return reg(name, () -> new StairBlock(Blocks.STONE.defaultBlockState(), p.get()));
    }

    // lobby
    public static final DeferredHolder<Block, Block> TERR_CREAM = cube("terrazzo_cream", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> TERR_DARK = cube("terrazzo_dark", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> TERR_GOLD = cube("terrazzo_gold", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> DADO = cube("dado", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> PAPER = cube("lobby_wall", CinePalaceBlocks::wood, 0);
    public static final DeferredHolder<Block, Block> FRIEZE = cube("frieze", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> LOBBY_CEIL = cube("lobby_ceiling", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> LOBBY_LAMP = cube("lobby_lamp", CinePalaceBlocks::stone, 13);
    public static final DeferredHolder<Block, Block> LOBBY_LAMP_OFF = cube("lobby_lamp_off", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> COVE = cube("cove_light", CinePalaceBlocks::stone, 10);
    public static final DeferredHolder<Block, Block> FASCIA = cube("fascia", CinePalaceBlocks::metal, 0);
    public static final DeferredHolder<Block, Block> BULBS = cube("bulb_band", CinePalaceBlocks::metal, 10);
    public static final DeferredHolder<Block, Block> LOBBY_STAIRS = stairs("terrazzo_stairs", CinePalaceBlocks::stone);
    public static final DeferredHolder<Block, Block> MARBLE = cube("marble_panel", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> RAIL = piece("glass_rail", CinePalaceBlocks::metal, 0, 0, 0, 0, 16, 16, 3);
    public static final DeferredHolder<Block, Block> COLUMN = piece("column", CinePalaceBlocks::stone, 0, 1, 0, 1, 15, 16, 15);
    public static final DeferredHolder<Block, Block> COLUMN_BASE = piece("column_base", CinePalaceBlocks::stone, 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> COLUMN_CAP = piece("column_cap", CinePalaceBlocks::stone, 6, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> ROD = piece("lamp_rod", CinePalaceBlocks::metal, 0, 7, 0, 7, 9, 16, 9);
    public static final DeferredHolder<Block, Block> GLOBE = piece("star_lamp", CinePalaceBlocks::metal, 15, 2, 2, 2, 14, 16, 14);
    // back of house
    public static final DeferredHolder<Block, Block> SLAB = cube("corridor_ceiling", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> SLAB_LAMP = cube("corridor_lamp", CinePalaceBlocks::stone, 12);
    public static final DeferredHolder<Block, Block> SLAB_LAMP_OFF = cube("corridor_lamp_off", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> BRICK = cube("service_wall", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> CONCRETE = cube("service_floor", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> CONCRETE_STAIRS = stairs("service_stairs", CinePalaceBlocks::stone);
    public static final DeferredHolder<Block, Block> B_CEIL = cube("service_ceiling", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> B_LAMP = cube("service_lamp", CinePalaceBlocks::stone, 12);
    public static final DeferredHolder<Block, Block> B_LAMP_OFF = cube("service_lamp_off", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> RED_LAMP = piece("darkroom_lamp", () -> metal().noCollission(), 7, 5, 4, 10, 11, 13, 16);
    public static final DeferredHolder<Block, Block> DOOR = reg("door", () -> new DoorBlock(BlockSetType.DARK_OAK, wood().noOcclusion()));
    public static final DeferredHolder<Block, Block> PORT = piece("projection_window", () -> Block.Properties.of().mapColor(MapColor.NONE).strength(0.6F).sound(SoundType.GLASS), 0, 0, 0, 5, 16, 16, 11);
    public static final DeferredHolder<Block, Block> MACHINE = reg("projector_35mm", () -> new Machine(metal().noOcclusion().lightLevel(s -> s.getValue(GrandBlocks.Tall.UPPER) && s.getValue(Machine.LIT) ? 10 : 0)));
    public static final DeferredHolder<Block, Block> FILM_SHELF = piece("film_shelf", CinePalaceBlocks::metal, 0, 0, 0, 6, 16, 16, 16);
    public static final DeferredHolder<Block, Block> REWIND = piece("rewind_bench", CinePalaceBlocks::wood, 0, 0, 0, 2, 16, 16, 16);
    public static final DeferredHolder<Block, Block> CANS = piece("film_cans", CinePalaceBlocks::metal, 0, 1, 0, 1, 15, 11, 15);
    public static final DeferredHolder<Block, Block> FILM_SPILL = piece("loose_film", () -> wool().noCollission(), 0, 1, 0, 1, 15, 3, 15);
    // halls
    public static final DeferredHolder<Block, Block> SEPIA = cube("screen_sepia", CinePalaceBlocks::wool, 7);
    public static final DeferredHolder<Block, Block> GREY = cube("screen_grey", CinePalaceBlocks::wool, 7);
    public static final DeferredHolder<Block, Block> LEADER = reg("screen_leader", () -> new Leader(wool().lightLevel(s -> 8)));
    public static final DeferredHolder<Block, Block> CURTAIN = piece("curtain", CinePalaceBlocks::wool, 0, 0, 0, 6, 16, 16, 14);
    public static final DeferredHolder<Block, Block> CURTAIN_HEM = piece("curtain_hem", CinePalaceBlocks::wool, 0, 0, 0, 6, 16, 16, 14);
    public static final DeferredHolder<Block, Block> VALANCE = piece("valance", () -> wool().noCollission(), 0, 0, 4, 6, 16, 16, 14);
    public static final DeferredHolder<Block, Block> FLUTED = cube("gold_fluting", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> GILT = cube("gold_ornament", CinePalaceBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> BOX_FRONT = piece("box_parapet", CinePalaceBlocks::wood, 0, 0, 0, 0, 16, 16, 6);
    public static final DeferredHolder<Block, Block> SPEAKER = piece("speaker", () -> wood().noCollission(), 0, 3, 1, 9, 13, 15, 16);
    public static final DeferredHolder<Block, Block> UPLIGHT = piece("wall_light", () -> metal().noCollission(), 9, 4, 3, 11, 12, 13, 16);
    public static final DeferredHolder<Block, Block> UPLIGHT_OFF = piece("wall_light_off", () -> metal().noCollission(), 0, 4, 3, 11, 12, 13, 16);
    public static final DeferredHolder<Block, Block> FAN = piece("fan_light", () -> metal().noCollission(), 11, 1, 1, 11, 15, 15, 16);
    public static final DeferredHolder<Block, Block> FAN_OFF = piece("fan_light_off", () -> metal().noCollission(), 0, 1, 1, 11, 15, 15, 16);
    public static final DeferredHolder<Block, Block> ORGAN = piece("organ", CinePalaceBlocks::wood, 3, 0, 0, 2, 16, 16, 16);
    public static final DeferredHolder<Block, Block> STAGE = cube("stage_boards", CinePalaceBlocks::wood, 0);
    public static final DeferredHolder<Block, Block> STARS = cube("star_ceiling", CinePalaceBlocks::stone, 4);
    public static final DeferredHolder<Block, Block> SEAT = reg("seat", () -> new Seat(wool().noOcclusion()));
    // furniture
    public static final DeferredHolder<Block, Block> BENCH = piece("bench", CinePalaceBlocks::wool, 0, 0, 0, 2, 16, 14, 16);
    public static final DeferredHolder<Block, Block> ASHTRAY = piece("ashtray", CinePalaceBlocks::metal, 0, 5, 0, 5, 11, 12, 11);
    public static final DeferredHolder<Block, Block> TEA_TABLE = piece("cafe_table", CinePalaceBlocks::metal, 0, 1, 0, 1, 15, 13, 15);
    public static final DeferredHolder<Block, Block> BAR = piece("bar_counter", CinePalaceBlocks::wood, 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> BOTTLES = piece("bottle_shelf", CinePalaceBlocks::wood, 0, 0, 0, 8, 16, 16, 16);
    public static final DeferredHolder<Block, Block> BOX = reg("lost_and_found_box", () -> new CityBlocks.Storage(wood().noOcclusion()));
    public static final DeferredHolder<Block, Block> SIGN = reg("sign", () -> new Sign(metal().noCollission().noOcclusion().lightLevel(s -> 6)));

    // --- block classes ----------------------------------------------------------------------------------------------------

    /** Cinema seat: colour of the hall; state 0 down, 1 folded up, 2 broken, 3 under a dust sheet. */
    public static final class Seat extends CinemaBlocks.Turned {
        public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 3);
        public static final IntegerProperty STATE = IntegerProperty.create("state", 0, 3);

        public Seat(Properties p) {
            super(p, 0, 0, 3, 16, 15, 15);
            registerDefaultState(defaultBlockState().setValue(COLOR, 0).setValue(STATE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(COLOR, STATE);
        }
    }

    /** Film leader on a screen, 8 x 8 blocks: counts for ever and never gets to the film. */
    public static final class Leader extends DecorBlock {
        public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 63);

        public Leader(Properties p) {
            super(p, net.minecraft.world.phys.shapes.Shapes.block());
            registerDefaultState(defaultBlockState().setValue(TILE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(TILE);
        }
    }

    /** Lit enamel sign: 0 stalls, 1 balcony, 2 circle, 3 boxes, 4 staff only, 5 restrooms, 6 arcade, 7 Palace 1931. */
    public static final class Sign extends CinemaBlocks.Turned {
        public static final IntegerProperty TEXT = IntegerProperty.create("text", 0, 7);

        public Sign(Properties p) {
            super(p, 0, 4, 14, 16, 12, 16);
            registerDefaultState(defaultBlockState().setValue(TEXT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(TEXT);
        }
    }

    /** The projector, two blocks tall. While it runs, dust drifts through its beam down to the screen and it rattles. */
    public static final class Machine extends CinemaBlocks.Turned {
        public static final BooleanProperty UPPER = GrandBlocks.Tall.UPPER;
        public static final BooleanProperty LIT = BooleanProperty.create("lit");

        public Machine(Properties p) {
            super(p, 2, 0, 0, 14, 16, 16);
            registerDefaultState(defaultBlockState().setValue(UPPER, false).setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(UPPER, LIT);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource rnd) {
            if (!s.getValue(UPPER) || !s.getValue(LIT)) {
                return;
            }
            Direction f = s.getValue(FACING);
            for (int k = 0; k < 5; k++) {
                double r = 2 + rnd.nextDouble() * 36;
                double wide = 0.2 + r * 0.05;
                level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + 0.5 + f.getStepX() * r + f.getStepZ() * (rnd.nextDouble() - 0.5) * wide * 2,
                        pos.getY() + 0.6 - r * 0.06 + (rnd.nextDouble() - 0.5) * wide,
                        pos.getZ() + 0.5 + f.getStepZ() * r + f.getStepX() * (rnd.nextDouble() - 0.5) * wide * 2, 0, 0, 0);
            }
            if (rnd.nextInt(18) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ModSounds.CINEMA_PROJECTOR.get(), SoundSource.BLOCKS,
                        0.8F, 0.95F + rnd.nextFloat() * 0.1F, false);
            }
        }
    }

    // --- states -------------------------------------------------------------------------------------------------------------

    private static final Direction[] DIRS = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    private static BlockState f(DeferredHolder<Block, Block> b, Direction d) {
        return b.get().defaultBlockState().setValue(DecorBlock.FACING, d);
    }

    private static BlockState id(String name, Direction d) {
        BlockState s = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, name)).defaultBlockState();
        return s.hasProperty(DecorBlock.FACING) ? s.setValue(DecorBlock.FACING, d) : s;
    }

    private static BlockState stair(DeferredHolder<Block, Block> b, Direction d) {
        return b.get().defaultBlockState().setValue(StairBlock.FACING, d);
    }

    private static BlockState[] states;

    /** State for a voxel code of {@link GrandCinema}. */
    public static BlockState state(int code) {
        BlockState[] a = states;
        if (a == null) {
            a = new BlockState[GrandCinema.ALL.length * 4];
            for (int i = 0; i < a.length; i++) {
                a[i] = make(GrandCinema.ALL[i >> 2], DIRS[i & 3]);
            }
            states = a;
        }
        return a[code];
    }

    private static BlockState make(P p, Direction d) {
        return switch (p) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case GLOW -> Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 12);
            case SOLID, BRICK -> BRICK.get().defaultBlockState();
            case WALL_0, WALL_1, WALL_2, WALL_3 -> WALL[p.ordinal() - P.WALL_0.ordinal()].get().defaultBlockState();
            case TRIM_0, TRIM_1, TRIM_2, TRIM_3 -> TRIM[p.ordinal() - P.TRIM_0.ordinal()].get().defaultBlockState();
            case CARPET_0, CARPET_1, CARPET_2, CARPET_3 -> CARPET[p.ordinal() - P.CARPET_0.ordinal()].get().defaultBlockState();
            case STAIR_0, STAIR_1, STAIR_2, STAIR_3 -> stair(STAIR[p.ordinal() - P.STAIR_0.ordinal()], d);
            case CEIL_0, CEIL_1, CEIL_2, CEIL_3 -> CEIL[p.ordinal() - P.CEIL_0.ordinal()].get().defaultBlockState();
            case TERR_CREAM -> TERR_CREAM.get().defaultBlockState();
            case TERR_DARK -> TERR_DARK.get().defaultBlockState();
            case TERR_GOLD -> TERR_GOLD.get().defaultBlockState();
            case DADO -> DADO.get().defaultBlockState();
            case PAPER -> PAPER.get().defaultBlockState();
            case FRIEZE -> FRIEZE.get().defaultBlockState();
            case LOBBY_CEIL -> LOBBY_CEIL.get().defaultBlockState();
            case LOBBY_LAMP -> LOBBY_LAMP.get().defaultBlockState();
            case LOBBY_LAMP_OFF -> LOBBY_LAMP_OFF.get().defaultBlockState();
            case COVE -> COVE.get().defaultBlockState();
            case FASCIA -> FASCIA.get().defaultBlockState();
            case BULBS -> BULBS.get().defaultBlockState();
            case LOBBY_STAIR -> stair(LOBBY_STAIRS, d);
            case STAIR_BODY -> MARBLE.get().defaultBlockState();
            case RAIL -> f(RAIL, d);
            case COLUMN -> f(COLUMN, d);
            case COLUMN_BASE -> f(COLUMN_BASE, d);
            case COLUMN_CAP -> f(COLUMN_CAP, d);
            case ROD -> f(ROD, d);
            case GLOBE -> f(GLOBE, d);
            case SLAB -> SLAB.get().defaultBlockState();
            case SLAB_LAMP -> SLAB_LAMP.get().defaultBlockState();
            case SLAB_LAMP_OFF -> SLAB_LAMP_OFF.get().defaultBlockState();
            case CONCRETE -> CONCRETE.get().defaultBlockState();
            case CONCRETE_STAIR -> stair(CONCRETE_STAIRS, d);
            case B_CEIL -> B_CEIL.get().defaultBlockState();
            case B_LAMP -> B_LAMP.get().defaultBlockState();
            case B_LAMP_OFF -> B_LAMP_OFF.get().defaultBlockState();
            case RED_LAMP -> f(RED_LAMP, d);
            case DOOR_LO -> DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, d);
            case DOOR_HI -> DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, d).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
            case PORT -> f(PORT, d);
            case MACHINE_LO -> f(MACHINE, d);
            case MACHINE_HI -> f(MACHINE, d).setValue(Machine.UPPER, true);
            case FILM_SHELF -> f(FILM_SHELF, d);
            case REWIND -> f(REWIND, d);
            case CANS -> f(CANS, d);
            case FILM_SPILL -> f(FILM_SPILL, d);
            case SCREEN -> CinemaBlocks.SCREEN.get().defaultBlockState();
            case SCREEN_STATIC -> CinemaBlocks.SCREEN_STATIC.get().defaultBlockState();
            case SCREEN_OFF -> CinemaBlocks.SCREEN_OFF.get().defaultBlockState();
            case SCREEN_TORN -> CinemaBlocks.SCREEN_TORN.get().defaultBlockState();
            case SCREEN_SEPIA -> SEPIA.get().defaultBlockState();
            case SCREEN_GREY -> GREY.get().defaultBlockState();
            case FIG_LO -> CinemaBlocks.FIGURE_LOWER.get().defaultBlockState();
            case FIG_HI -> CinemaBlocks.FIGURE_UPPER.get().defaultBlockState();
            case CURTAIN -> f(CURTAIN, d);
            case CURTAIN_HEM -> f(CURTAIN_HEM, d);
            case VALANCE -> f(VALANCE, d);
            case FLUTED -> FLUTED.get().defaultBlockState();
            case GILT -> GILT.get().defaultBlockState();
            case BOX_FRONT -> f(BOX_FRONT, d);
            case SPEAKER -> f(SPEAKER, d);
            case UPLIGHT -> f(UPLIGHT, d);
            case UPLIGHT_OFF -> f(UPLIGHT_OFF, d);
            case AISLE -> f(CinemaBlocks.AISLE_LIGHT, d);
            case EXIT -> f(CinemaBlocks.EXIT, d);
            case ORGAN -> f(ORGAN, d);
            case STAGE -> STAGE.get().defaultBlockState();
            case FAN -> f(FAN, d);
            case FAN_OFF -> f(FAN_OFF, d);
            case STARS -> STARS.get().defaultBlockState();
            case CH_ROD -> f(GrandBlocks.ROD, d);
            case CH_HUB -> f(GrandBlocks.HUB, d);
            case CH_ARM -> f(GrandBlocks.ARM, d);
            case CH_RING -> f(GrandBlocks.RING, d);
            case ARMCHAIR -> f(GrandBlocks.CHAIR_RED, d);
            case COUNTER -> f(CinemaBlocks.COUNTER, d);
            case TICKET -> f(CinemaBlocks.TICKET_WINDOW, d);
            case POPCORN -> f(CinemaBlocks.POPCORN, d);
            case SODA -> f(CinemaBlocks.SODA, d);
            case CANDY -> f(CinemaBlocks.CANDY, d);
            case MENU -> f(CinemaBlocks.MENU, d);
            case STANCHION -> f(CinemaBlocks.STANCHION, d);
            case ROPE -> f(CinemaBlocks.ROPE, d);
            case TRASH -> f(CinemaBlocks.TRASH, d);
            case SPILL -> CinemaBlocks.SPILL.get().defaultBlockState();
            case BENCH -> f(BENCH, d);
            case ASHTRAY -> f(ASHTRAY, d);
            case PLANT -> id("mall_plant", d);
            case TEA_TABLE -> f(TEA_TABLE, d);
            case TEA_CHAIR -> f(GrandBlocks.DINING_CHAIR, d);
            case BAR -> f(BAR, d);
            case BOTTLES -> f(BOTTLES, d);
            case STACKED -> id("stacking_chair", d);
            case PARCEL -> id("parcel_stack", d);
            case VEND_LO -> id("vending_machine", d);
            case VEND_HI -> id("vending_machine_top", d);
            case ARC_LO -> id("arcade_cabinet", d);
            case ARC_HI -> id("arcade_cabinet_top", d);
            case TOILET -> id("home_toilet", d);
            case BASIN -> f(GrandBlocks.SIDEBOARD, d);
            case MIRROR -> id("bathroom_mirror", d);
            case W_TILE -> id("restroom_wall_tile", d);
            case W_FLOOR -> id("restroom_floor_tile", d);
            case SAFE_DESK -> id("office_desk", d);
            case SEAT_0, SEAT_1, SEAT_2, SEAT_3, FOLDED_0, FOLDED_1, FOLDED_2, FOLDED_3, BROKEN_0, BROKEN_1, BROKEN_2, BROKEN_3, SHEET_0, SHEET_1, SHEET_2, SHEET_3 -> {
                int k = p.ordinal() - P.SEAT_0.ordinal();
                yield f(SEAT, d).setValue(Seat.COLOR, k % 4).setValue(Seat.STATE, k / 4);
            }
        };
    }

    // --- decoration -----------------------------------------------------------------------------------------------------------

    static void decorate(OfficePlanner p, GrandCinema g, WorldGenLevel level, ChunkAccess chunk, int baseX, int baseZ, int yBase) {
        for (GrandCinema.Extra e : g.extras()) {
            int x = baseX + e.x(), z = baseZ + e.z();
            if (!MegaDecorator.chunkHas(chunk, x, z)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, yBase + e.y(), z);
            Direction d = DIRS[e.dir()];
            String kind = e.kind();
            if (kind.startsWith("box:")) {
                GrandBlocks.storage(p, level, pos, f(BOX, d), kind.substring(4));
                continue;
            }
            BlockState s = switch (kind) {
                case "letter" -> f(CinemaBlocks.LETTER, d).setValue(CinemaBlocks.Letter.GLYPH, e.a());
                case "poster" -> f(CinemaBlocks.POSTER, d).setValue(CinemaBlocks.Poster.VARIANT, e.a()).setValue(CinemaBlocks.Poster.UPPER, e.b() == 1);
                case "sign" -> f(SIGN, d).setValue(Sign.TEXT, e.a());
                case "leader" -> f(LEADER, d).setValue(Leader.TILE, e.a());
                case "nobeam" -> f(MACHINE, d).setValue(Machine.UPPER, true).setValue(Machine.LIT, false);
                default -> null;
            };
            if (s != null) {
                level.setBlock(pos, s, 2);
            }
        }
        GrandBlocks.furbish(level, chunk, baseX, baseZ, yBase, GrandCinema.W, GrandCinema.H, (lx, y, lz) -> {
            P q = g.get(lx, y, lz);
            return q == P.TOILET ? new Object[]{"white_toilet", DIRS[g.at(lx, y, lz) & 3]} : q == P.BASIN ? new Object[]{"white_basin", DIRS[g.at(lx, y, lz) & 3]} : null;
        });
    }
}
