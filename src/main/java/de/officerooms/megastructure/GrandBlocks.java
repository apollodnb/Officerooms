package de.officerooms.megastructure;

import de.officerooms.block.DecorBlock;
import de.officerooms.block.ModBlocks;
import de.officerooms.city.CityBlocks;
import de.officerooms.core.OfficeRoomsIds;
import de.officerooms.megastructure.GrandHotel.P;
import de.officerooms.room.OfficePlanner;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.54.0: blocks of the grand hotel (own designs, drawn by tools/gen_0540.py), their states and the decoration pass. */
public final class GrandBlocks {

    private GrandBlocks() {
    }

    public static void init() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register("grand_" + name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register("grand_" + name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static Block.Properties wood(MapColor c) {
        return Block.Properties.of().mapColor(c).strength(1.6F, 4F).sound(SoundType.WOOD);
    }

    private static Block.Properties stone(MapColor c) {
        return Block.Properties.of().mapColor(c).strength(2F, 6F).sound(SoundType.STONE);
    }

    private static Block.Properties wool(MapColor c) {
        return Block.Properties.of().mapColor(c).strength(1F, 3F).sound(SoundType.WOOL);
    }

    private static Block.Properties metal(MapColor c) {
        return Block.Properties.of().mapColor(c).strength(1.5F, 6F).sound(SoundType.METAL);
    }

    private static DeferredHolder<Block, Block> cube(String name, Supplier<Block.Properties> p) {
        return reg(name, () -> new Block(p.get()));
    }

    private static DeferredHolder<Block, Block> piece(String name, Supplier<Block.Properties> p, int light, double... b) {
        return reg(name, () -> new CinemaBlocks.Turned(p.get().noOcclusion().lightLevel(s -> light), b[0], b[1], b[2], b[3], b[4], b[5]));
    }

    static final String[] WINGS = {"green", "red", "ochre"};
    static final DeferredHolder<Block, Block>[] WAINSCOT = wings("wainscot_", () -> wood(MapColor.COLOR_BROWN));
    static final DeferredHolder<Block, Block>[] PAPER = wings("wallpaper_", () -> wood(MapColor.COLOR_RED));
    static final DeferredHolder<Block, Block>[] CARPET = wings("carpet_", () -> wool(MapColor.COLOR_RED));

    @SuppressWarnings("unchecked")
    private static DeferredHolder<Block, Block>[] wings(String prefix, Supplier<Block.Properties> p) {
        DeferredHolder<Block, Block>[] a = new DeferredHolder[3];
        for (int i = 0; i < 3; i++) {
            a[i] = cube(prefix + WINGS[i], p);
        }
        return a;
    }

    public static final DeferredHolder<Block, Block> PANEL = cube("panel", () -> wood(MapColor.COLOR_BROWN));
    public static final DeferredHolder<Block, Block> BEAM = cube("beam", () -> wood(MapColor.COLOR_BROWN));
    public static final DeferredHolder<Block, Block> PLASTER = cube("plaster", () -> stone(MapColor.SAND));
    public static final DeferredHolder<Block, Block> CEILING = cube("ceiling", () -> stone(MapColor.SAND));
    public static final DeferredHolder<Block, Block> RUNNER = cube("runner", () -> wool(MapColor.COLOR_RED));
    public static final DeferredHolder<Block, Block> PARQUET = cube("parquet", () -> wood(MapColor.WOOD));
    public static final DeferredHolder<Block, Block> TILE_BLACK = cube("tile_black", () -> stone(MapColor.COLOR_BLACK));
    public static final DeferredHolder<Block, Block> TILE_WHITE = cube("tile_white", () -> stone(MapColor.QUARTZ));
    public static final DeferredHolder<Block, Block> GALLERY = cube("gallery_edge", () -> wood(MapColor.COLOR_BROWN));
    public static final DeferredHolder<Block, Block> LAMP = reg("ceiling_lamp", () -> new Block(stone(MapColor.SAND).lightLevel(s -> 11)));
    public static final DeferredHolder<Block, Block> LAMP_OFF = cube("ceiling_lamp_off", () -> stone(MapColor.SAND));
    public static final DeferredHolder<Block, Block> SCONCE = piece("sconce", () -> metal(MapColor.GOLD).noCollission(), 11, 4, 2, 10, 12, 14, 16);
    public static final DeferredHolder<Block, Block> SCONCE_OFF = piece("sconce_off", () -> metal(MapColor.GOLD).noCollission(), 0, 4, 2, 10, 12, 14, 16);
    public static final DeferredHolder<Block, Block> COLUMN = piece("column", () -> wood(MapColor.COLOR_BROWN), 0, 2, 0, 2, 14, 16, 14);
    public static final DeferredHolder<Block, Block> COLUMN_BASE = piece("column_base", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> COLUMN_CAP = piece("column_cap", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> RAILING = piece("railing", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 0, 16, 16, 4);
    public static final DeferredHolder<Block, Block> STAIRS = reg("stairs", () -> new StairBlock(PANEL.get().defaultBlockState(), wood(MapColor.COLOR_BROWN)));
    // chandelier
    public static final DeferredHolder<Block, Block> ROD = piece("chandelier_rod", () -> metal(MapColor.GOLD), 0, 6, 0, 6, 10, 16, 10);
    public static final DeferredHolder<Block, Block> HUB = piece("chandelier_hub", () -> metal(MapColor.GOLD), 12, 2, 0, 2, 14, 16, 14);
    public static final DeferredHolder<Block, Block> ARM = piece("chandelier_arm", () -> metal(MapColor.GOLD), 0, 6, 5, 0, 10, 11, 16);
    public static final DeferredHolder<Block, Block> RING = piece("chandelier_candles", () -> metal(MapColor.GOLD), 13, 2, 0, 2, 14, 16, 14);
    // doors
    public static final DeferredHolder<Block, Block> DOOR = reg("door", () -> new DoorBlock(BlockSetType.DARK_OAK, wood(MapColor.COLOR_BROWN).noOcclusion()));
    public static final DeferredHolder<Block, Block> DOOR_LOCKED = reg("door_locked", () -> new DoorBlock(BlockSetType.IRON, wood(MapColor.COLOR_BROWN).strength(5F).noOcclusion()));
    public static final DeferredHolder<Block, Block> NUMBER = reg("number", () -> new Number(metal(MapColor.GOLD).noCollission().noOcclusion()));
    public static final DeferredHolder<Block, Block> SIGN = reg("sign", () -> new Sign(metal(MapColor.GOLD).noCollission().noOcclusion()));
    // furniture
    public static final DeferredHolder<Block, Block> COUNTER = piece("counter", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> PIGEON = reg("key_rack", () -> new Rack(wood(MapColor.COLOR_BROWN)));
    public static final DeferredHolder<Block, Block> CLOCK = reg("clock", () -> new Tall(wood(MapColor.COLOR_BROWN).noOcclusion(), 3, 3, 13, 15));
    public static final DeferredHolder<Block, Block> CHAIR_RED = piece("armchair_red", () -> wool(MapColor.COLOR_RED), 0, 1, 0, 1, 15, 15, 15);
    public static final DeferredHolder<Block, Block> CHAIR_GREEN = piece("armchair_green", () -> wool(MapColor.COLOR_GREEN), 0, 1, 0, 1, 15, 15, 15);
    public static final DeferredHolder<Block, Block> VASE_TABLE = piece("side_table", () -> wood(MapColor.COLOR_BROWN), 0, 2, 0, 2, 14, 15, 14);
    public static final DeferredHolder<Block, Block> PAINTING = reg("painting", () -> new Painting(wood(MapColor.COLOR_BROWN).noCollission().noOcclusion()));
    public static final DeferredHolder<Block, Block> TABLE = piece("round_table", () -> wool(MapColor.SNOW), 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> DINING_CHAIR = piece("dining_chair", () -> wood(MapColor.COLOR_RED), 0, 2, 0, 2, 14, 16, 14);
    public static final DeferredHolder<Block, Block> SIDEBOARD = piece("sideboard", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 3, 16, 15, 16);
    public static final DeferredHolder<Block, Block> CANDELABRA = piece("candelabra", () -> metal(MapColor.GOLD), 11, 4, 0, 4, 12, 13, 12);
    public static final DeferredHolder<Block, Block> BED = reg("bed", () -> new Bed(wood(MapColor.COLOR_RED).noOcclusion()));
    public static final DeferredHolder<Block, Block> NIGHT = reg("nightstand", () -> new Lit(wood(MapColor.COLOR_BROWN).noOcclusion().lightLevel(s -> s.getValue(Lit.LIT) ? 9 : 0), 2, 0, 3, 14, 16, 16));
    public static final DeferredHolder<Block, Block> WARDROBE = reg("wardrobe", () -> new Tall(wood(MapColor.COLOR_BROWN).noOcclusion(), 0, 4, 16, 16));
    public static final DeferredHolder<Block, Block> DRESSER = piece("dresser", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 4, 16, 16, 16);
    public static final DeferredHolder<Block, Block> DESK = piece("desk", () -> wood(MapColor.COLOR_BROWN), 0, 0, 0, 2, 16, 15, 16);
    public static final DeferredHolder<Block, Block> STOOL = piece("stool", () -> wood(MapColor.COLOR_RED), 0, 3, 0, 3, 13, 9, 13);
    public static final DeferredHolder<Block, Block> MIRROR = piece("mirror", () -> wood(MapColor.GOLD).noCollission(), 0, 2, 0, 14, 14, 16, 16);
    public static final DeferredHolder<Block, Block> LINEN = piece("linen_stack", () -> wool(MapColor.SNOW), 0, 1, 0, 1, 15, 15, 15);
    public static final DeferredHolder<Block, Block> TRUNK = reg("trunk", () -> new CityBlocks.Storage(wood(MapColor.COLOR_BROWN).noOcclusion()));
    public static final DeferredHolder<Block, Block> LUGGAGE = piece("suitcases", () -> wood(MapColor.COLOR_BROWN), 0, 1, 0, 3, 15, 12, 13);
    // bath
    public static final DeferredHolder<Block, Block> BATH_TILE = cube("bath_tile", () -> stone(MapColor.COLOR_LIGHT_GREEN));
    public static final DeferredHolder<Block, Block> BATH_FLOOR = cube("bath_floor", () -> stone(MapColor.COLOR_LIGHT_GREEN));
    // basement
    public static final DeferredHolder<Block, Block> BRICK = cube("cellar_brick", () -> stone(MapColor.TERRACOTTA_BROWN));
    public static final DeferredHolder<Block, Block> CELLAR_FLOOR = cube("cellar_floor", () -> stone(MapColor.STONE));
    public static final DeferredHolder<Block, Block> GRATE = cube("boiler_floor", () -> metal(MapColor.METAL));
    public static final DeferredHolder<Block, Block> BOILER = cube("boiler", () -> metal(MapColor.COLOR_BLACK));
    public static final DeferredHolder<Block, Block> BOILER_CAP = cube("boiler_cap", () -> metal(MapColor.COLOR_BLACK));
    public static final DeferredHolder<Block, Block> BOILER_DOOR = reg("boiler_door", () -> new Fire(metal(MapColor.COLOR_BLACK).lightLevel(s -> 10)));
    public static final DeferredHolder<Block, Block> BOILER_GAUGE = reg("boiler_gauge", () -> new DecorBlock(metal(MapColor.COLOR_BLACK), Shapes.block()));
    public static final DeferredHolder<Block, Block> CELLAR_LAMP = reg("cellar_lamp", () -> new Block(stone(MapColor.STONE).lightLevel(s -> 12)));

    // --- block classes ----------------------------------------------------------------------------------------------------

    /** Two blocks tall, with its own footprint. */
    public static final class Tall extends CinemaBlocks.Turned {
        public static final BooleanProperty UPPER = BooleanProperty.create("upper");

        public Tall(Properties p, double x0, double z0, double x1, double z1) {
            super(p, x0, 0, z0, x1, 16, z1);
            registerDefaultState(defaultBlockState().setValue(UPPER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(UPPER);
        }
    }

    public static final class Lit extends CinemaBlocks.Turned {
        public static final BooleanProperty LIT = BooleanProperty.create("lit");

        public Lit(Properties p, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(p, x0, y0, z0, x1, y1, z1);
            registerDefaultState(defaultBlockState().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LIT);
        }
    }

    /** Pigeonholes behind the reception; GAP: one key is missing. */
    public static final class Rack extends DecorBlock {
        public static final BooleanProperty GAP = BooleanProperty.create("gap");

        public Rack(Properties p) {
            super(p, Shapes.block());
            registerDefaultState(defaultBlockState().setValue(GAP, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(GAP);
        }
    }

    public static final class Painting extends CinemaBlocks.Turned {
        public static final IntegerProperty MOTIF = IntegerProperty.create("motif", 0, 7);

        public Painting(Properties p) {
            super(p, 0, 0, 14, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(MOTIF, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(MOTIF);
        }
    }

    /** Double bed, 2 x 2: 0 and 1 the head end, 2 and 3 the foot end (0 and 2 on the reader's right when he looks at the head). */
    public static final class Bed extends CinemaBlocks.Turned {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

        public Bed(Properties p) {
            super(p, 0, 0, 0, 16, 10, 16);
            registerDefaultState(defaultBlockState().setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART);
        }
    }

    /** Brass room number, three digits. */
    public static final class Number extends CinemaBlocks.Turned {
        public static final IntegerProperty HUNDREDS = IntegerProperty.create("hundreds", 0, 8);
        public static final IntegerProperty TENS = IntegerProperty.create("tens", 0, 9);
        public static final IntegerProperty ONES = IntegerProperty.create("ones", 0, 9);

        public Number(Properties p) {
            super(p, 2, 4, 15, 14, 11, 16);
            registerDefaultState(defaultBlockState().setValue(HUNDREDS, 0).setValue(TENS, 0).setValue(ONES, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(HUNDREDS, TENS, ONES);
        }
    }

    /** Brass signpost: 0 lobby, 1 dining room, 2 stairs, 3.. rooms of a floor; the arrow points to the reader's left or right. */
    public static final class Sign extends CinemaBlocks.Turned {
        public static final IntegerProperty TEXT = IntegerProperty.create("text", 0, 18);
        public static final BooleanProperty RIGHT = BooleanProperty.create("right");

        public Sign(Properties p) {
            super(p, 0, 4, 15, 16, 12, 16);
            registerDefaultState(defaultBlockState().setValue(TEXT, 0).setValue(RIGHT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(TEXT, RIGHT);
        }
    }

    /** Fire door of a boiler: it glows, sparks and breathes. */
    public static final class Fire extends DecorBlock {
        public Fire(Properties p) {
            super(p, Shapes.block());
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            Direction d = s.getValue(FACING);
            if (r.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + d.getStepX() * 0.55 + (r.nextDouble() - 0.5) * 0.3, pos.getY() + 0.35,
                        pos.getZ() + 0.5 + d.getStepZ() * 0.55 + (r.nextDouble() - 0.5) * 0.3, 0, 0.01, 0);
            }
            if (r.nextInt(40) == 0) {
                level.playLocalSound(pos, net.minecraft.sounds.SoundEvents.FURNACE_FIRE_CRACKLE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.6F, false);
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

    private static BlockState door(DeferredHolder<Block, Block> b, Direction d, boolean open, boolean upper) {
        return b.get().defaultBlockState().setValue(DoorBlock.FACING, d).setValue(DoorBlock.OPEN, open).setValue(DoorBlock.HALF, upper ? DoubleBlockHalf.UPPER : DoubleBlockHalf.LOWER);
    }

    private static BlockState[] states;

    /** State for a voxel code of {@link GrandHotel}. */
    public static BlockState state(int code) {
        BlockState[] a = states;
        if (a == null) {
            a = new BlockState[GrandHotel.ALL.length * 4];
            for (int i = 0; i < a.length; i++) {
                a[i] = make(GrandHotel.ALL[i >> 2], DIRS[i & 3]);
            }
            states = a;
        }
        return a[code];
    }

    private static BlockState make(P p, Direction d) {
        return switch (p) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case GLOW -> Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 14);
            case SOLID, PLASTER -> PLASTER.get().defaultBlockState();
            case CEILING -> CEILING.get().defaultBlockState();
            case WAINSCOT_0, WAINSCOT_1, WAINSCOT_2 -> WAINSCOT[p.ordinal() - P.WAINSCOT_0.ordinal()].get().defaultBlockState();
            case PAPER_0, PAPER_1, PAPER_2 -> PAPER[p.ordinal() - P.PAPER_0.ordinal()].get().defaultBlockState();
            case CARPET_0, CARPET_1, CARPET_2 -> CARPET[p.ordinal() - P.CARPET_0.ordinal()].get().defaultBlockState();
            case PANEL -> PANEL.get().defaultBlockState();
            case BEAM -> BEAM.get().defaultBlockState();
            case RUNNER -> RUNNER.get().defaultBlockState();
            case PARQUET, STAIR_BODY -> PARQUET.get().defaultBlockState();
            case TILE_BLACK -> TILE_BLACK.get().defaultBlockState();
            case TILE_WHITE -> TILE_WHITE.get().defaultBlockState();
            case GALLERY -> GALLERY.get().defaultBlockState();
            case LAMP -> LAMP.get().defaultBlockState();
            case LAMP_OFF -> LAMP_OFF.get().defaultBlockState();
            case SCONCE -> f(SCONCE, d);
            case SCONCE_OFF -> f(SCONCE_OFF, d);
            case COLUMN -> f(COLUMN, d);
            case COLUMN_BASE -> f(COLUMN_BASE, d);
            case COLUMN_CAP -> f(COLUMN_CAP, d);
            case RAILING -> f(RAILING, d);
            case STAIR -> STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, d);
            case ROD -> f(ROD, d);
            case HUB -> f(HUB, d);
            case ARM -> f(ARM, d);
            case RING -> f(RING, d);
            case DOOR_LO -> door(DOOR, d, false, false);
            case DOOR_HI -> door(DOOR, d, false, true);
            case DOOR_OPEN_LO -> door(DOOR, d, true, false);
            case DOOR_OPEN_HI -> door(DOOR, d, true, true);
            case LOCKED_LO -> door(DOOR_LOCKED, d.getOpposite(), false, false);
            case LOCKED_HI -> door(DOOR_LOCKED, d.getOpposite(), false, true);
            case COUNTER -> f(COUNTER, d);
            case PIGEON -> f(PIGEON, d);
            case PIGEON_GAP -> f(PIGEON, d).setValue(Rack.GAP, true);
            case CLOCK_LO -> f(CLOCK, d);
            case CLOCK_HI -> f(CLOCK, d).setValue(Tall.UPPER, true);
            case CHAIR_RED -> f(CHAIR_RED, d);
            case CHAIR_GREEN -> f(CHAIR_GREEN, d);
            case VASE_TABLE -> f(VASE_TABLE, d);
            case PAINTING_0, PAINTING_1, PAINTING_2, PAINTING_3, PAINTING_4, PAINTING_5, PAINTING_6, PAINTING_7 ->
                    f(PAINTING, d).setValue(Painting.MOTIF, p.ordinal() - P.PAINTING_0.ordinal());
            case PLANT -> id("mall_plant", d);
            case TABLE -> f(TABLE, d);
            case DINING_CHAIR -> f(DINING_CHAIR, d);
            case SIDEBOARD -> f(SIDEBOARD, d);
            case CANDELABRA -> f(CANDELABRA, d);
            case BED_0, BED_1, BED_2, BED_3 -> f(BED, d).setValue(Bed.PART, p.ordinal() - P.BED_0.ordinal());
            case NIGHT -> f(NIGHT, d);
            case WARDROBE_LO -> f(WARDROBE, d);
            case WARDROBE_HI -> f(WARDROBE, d).setValue(Tall.UPPER, true);
            case DRESSER -> f(DRESSER, d);
            case DESK -> f(DESK, d);
            case STOOL -> f(STOOL, d);
            case PHONE -> id("hotel_phone", d);
            case TV -> id("static_tv", d);
            case BOOKS -> id("meg_bookshelf", d);
            case CART -> id("housekeeping_cart", d);
            case ICE -> id("ice_machine", d);
            case LUGGAGE -> f(LUGGAGE, d);
            case PAPERS -> id("magazine_stack", d);
            case MIRROR -> f(MIRROR, d);
            case BATH_TILE -> BATH_TILE.get().defaultBlockState();
            case BATH_FLOOR -> BATH_FLOOR.get().defaultBlockState();
            case TUB_A -> id("home_bathtub", d);
            case TUB_B -> with(id("home_bathtub", d), 1);
            case TOILET -> id("home_toilet", d);
            case BASIN -> f(SIDEBOARD, d);
            case LINEN -> f(LINEN, d);
            case COBWEB -> Blocks.COBWEB.defaultBlockState();
            case BRICK -> BRICK.get().defaultBlockState();
            case B_FLOOR -> CELLAR_FLOOR.get().defaultBlockState();
            case B_CEIL -> CELLAR_FLOOR.get().defaultBlockState();
            case PIPE_X -> pipe(Direction.Axis.X);
            case PIPE_Y -> pipe(Direction.Axis.Y);
            case PIPE_Z -> pipe(Direction.Axis.Z);
            case BOILER -> BOILER.get().defaultBlockState();
            case BOILER_CAP -> BOILER_CAP.get().defaultBlockState();
            case BOILER_DOOR -> f(BOILER_DOOR, d);
            case BOILER_GAUGE -> f(BOILER_GAUGE, d);
            case B_LAMP -> CELLAR_LAMP.get().defaultBlockState();
            case CRATE -> id("parcel_stack", d);
            case SECURITY -> ModBlocks.SECURITY_WALL.get().defaultBlockState();
            case GRATE -> GRATE.get().defaultBlockState();
        };
    }

    private static BlockState with(BlockState s, int part) {
        for (net.minecraft.world.level.block.state.properties.Property<?> q : s.getProperties()) {
            if (q instanceof IntegerProperty ip && q.getName().equals("part")) {
                return s.setValue(ip, part);
            }
        }
        return s;
    }

    private static BlockState pipe(Direction.Axis a) {
        return ModBlocks.PIPE.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }

    // --- decoration -----------------------------------------------------------------------------------------------------------

    private static final Object[][] REFURBISHED = {{P.TUB_A, "green_bath", "head"}, {P.TUB_B, "green_bath", "bottom"}, {P.TOILET, "green_toilet", null}, {P.BASIN, "green_basin", null},
            {P.STOOL, "red_stool", null}};

    /** Chests, signs and numbers, and Refurbished Furniture for the bathrooms where that mod is installed. */
    static void decorate(OfficePlanner p, GrandHotel g, WorldGenLevel level, ChunkAccess chunk, int baseX, int baseZ, int yBase) {
        for (GrandHotel.Extra e : g.extras()) {
            int x = baseX + e.x(), z = baseZ + e.z();
            if (!MegaDecorator.chunkHas(chunk, x, z)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, yBase + e.y(), z);
            Direction d = DIRS[e.dir()];
            String kind = e.kind();
            if (kind.startsWith("chest:")) {
                storage(p, level, pos, f(TRUNK, d), kind.substring(6));
                continue;
            }
            BlockState s = switch (kind) {
                case "number" -> f(NUMBER, d).setValue(Number.HUNDREDS, e.a() / 100).setValue(Number.TENS, e.a() / 10 % 10).setValue(Number.ONES, e.a() % 10);
                case "sign" -> f(SIGN, d).setValue(Sign.TEXT, e.a()).setValue(Sign.RIGHT, e.b() == 1);
                case "bell" -> id("service_bell", d);
                case "lamp" -> id("desk_lamp", d);
                case "phone" -> id("hotel_phone", d);
                default -> Blocks.AIR.defaultBlockState();
            };
            level.setBlock(pos, s, 2);
        }
        if (!net.neoforged.fml.ModList.get().isLoaded("refurbished_furniture")) {
            return;
        }
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = x0 + dx - baseX, lz = z0 + dz - baseZ;
                if (lx < 3 || lz < 3 || lx > GrandHotel.W - 3 || lz > GrandHotel.W - 3) {
                    continue;
                }
                for (int y = 6; y < GrandHotel.H; y++) {
                    int code = g.at(lx, y, lz);
                    P part = GrandHotel.part(code);
                    if (part.ordinal() < P.STOOL.ordinal()) {
                        continue;
                    }
                    for (Object[] r : REFURBISHED) {
                        if (r[0] != part) {
                            continue;
                        }
                        Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("refurbished_furniture", (String) r[1]));
                        if (b == Blocks.AIR) {
                            continue;
                        }
                        BlockState s = b.defaultBlockState();
                        s = de.officerooms.city.CityBlocks.with(s, "facing", DIRS[code & 3].getOpposite().getSerializedName());
                        if (r[2] != null) {
                            s = de.officerooms.city.CityBlocks.with(s, "type", (String) r[2]);
                        }
                        level.setBlock(new BlockPos(x0 + dx, yBase + y, z0 + dz), s, 2);
                    }
                }
            }
        }
    }

    /** What to put instead of a voxel when Refurbished Furniture is there: {id, front}, or null. */
    interface Swap {
        Object[] at(int lx, int y, int lz);
    }

    /** 0.55.0: replaces single voxels of a chunk by furniture of Refurbished Furniture. */
    static void furbish(WorldGenLevel level, ChunkAccess chunk, int baseX, int baseZ, int yBase, int w, int h, Swap swap) {
        if (!net.neoforged.fml.ModList.get().isLoaded("refurbished_furniture")) {
            return;
        }
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int lx = x0 + dx - baseX, lz = z0 + dz - baseZ;
                if (lx < 3 || lz < 3 || lx > w - 3 || lz > w - 3) {
                    continue;
                }
                for (int y = 0; y < h; y++) {
                    Object[] o = swap.at(lx, y, lz);
                    Block b = o == null ? Blocks.AIR : BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("refurbished_furniture", (String) o[0]));
                    if (b != Blocks.AIR) {
                        level.setBlock(new BlockPos(x0 + dx, yBase + y, z0 + dz),
                                CityBlocks.with(b.defaultBlockState(), "facing", ((Direction) o[1]).getOpposite().getSerializedName()), 2);
                    }
                }
            }
        }
    }

    static void storage(OfficePlanner p, WorldGenLevel level, BlockPos pos, BlockState s, String table) {
        level.setBlock(pos, s, 2);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity be) {
            be.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(OfficeRoomsIds.MOD_ID, "chests/" + table)), p.seed ^ pos.asLong());
        }
    }
}
