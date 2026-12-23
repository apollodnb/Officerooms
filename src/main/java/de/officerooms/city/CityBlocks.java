package de.officerooms.city;

import de.officerooms.block.DecorBlock;
import de.officerooms.block.ModBlocks;
import de.officerooms.megastructure.CinemaBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.52.0: blocks of the Endless City (own designs, drawn by tools/gen_0520.py). The city's shell cannot be broken. */
public final class CityBlocks {

    private CityBlocks() {
    }

    public static void init() {
    }

    /** Sets a property by name (for blocks of other mods). */
    public static BlockState with(BlockState s, String prop, String value) {
        return Canvas.with(s, prop, value);
    }

    /** 0.56.0: a block of this mod by name, front and properties ("part=1,lit=true" or null). */
    public static BlockState named(String id, net.minecraft.core.Direction front, String props) {
        return Canvas.st(id, front, props);
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static Block.Properties hard(MapColor c, SoundType s) {
        return Block.Properties.of().mapColor(c).strength(-1F, 3600000F).sound(s).noLootTable();
    }

    private static Block.Properties soft(MapColor c, SoundType s) {
        return Block.Properties.of().mapColor(c).strength(1.2F, 6F).sound(s);
    }

    private static DeferredHolder<Block, Block> shell(String name, MapColor c) {
        return reg(name, () -> new Block(hard(c, SoundType.STONE)));
    }

    private static DeferredHolder<Block, Block> piece(String name, MapColor c, int light, double... b) {
        return reg(name, () -> new CinemaBlocks.Turned(hard(c, SoundType.METAL).noOcclusion().lightLevel(s -> light), b[0], b[1], b[2], b[3], b[4], b[5]));
    }

    // streets
    public static final DeferredHolder<Block, Block> ASPHALT = shell("city_asphalt", MapColor.COLOR_GRAY);
    public static final DeferredHolder<Block, Block> ASPHALT_WORN = shell("city_asphalt_worn", MapColor.COLOR_GRAY);
    /** A yellow line along the edge the block faces (two of them back to back make the double centre line). */
    public static final DeferredHolder<Block, Block> ROAD_LINE = reg("city_road_line", () -> new DecorBlock(hard(MapColor.COLOR_GRAY, SoundType.STONE), Shapes.block()));
    public static final DeferredHolder<Block, Block> CROSSWALK = shell("city_crosswalk", MapColor.SNOW);
    public static final DeferredHolder<Block, Block> MANHOLE = reg("city_manhole", () -> new Manhole(hard(MapColor.COLOR_GRAY, SoundType.METAL)));
    public static final DeferredHolder<Block, Block> SIDEWALK = shell("city_sidewalk", MapColor.COLOR_LIGHT_GRAY);
    public static final DeferredHolder<Block, Block> PAVING = shell("city_paving", MapColor.COLOR_LIGHT_GRAY);
    // facades
    public static final DeferredHolder<Block, Block> CONCRETE_LIGHT = shell("city_concrete_light", MapColor.SAND);
    public static final DeferredHolder<Block, Block> CONCRETE_GREY = shell("city_concrete_grey", MapColor.COLOR_LIGHT_GRAY);
    public static final DeferredHolder<Block, Block> CONCRETE_BROWN = shell("city_concrete_brown", MapColor.COLOR_BROWN);
    public static final DeferredHolder<Block, Block> BRICK_RED = shell("city_brick_red", MapColor.COLOR_RED);
    public static final DeferredHolder<Block, Block> BRICK_BROWN = shell("city_brick_brown", MapColor.TERRACOTTA_BROWN);
    public static final DeferredHolder<Block, Block> LIMESTONE = shell("city_limestone", MapColor.SAND);
    public static final DeferredHolder<Block, Block> PANEL_WHITE = shell("city_panel_white", MapColor.SNOW);
    public static final DeferredHolder<Block, Block> STEEL = shell("city_steel", MapColor.METAL);
    public static final DeferredHolder<Block, Block> SPANDREL = shell("city_spandrel", MapColor.COLOR_BLACK);
    public static final DeferredHolder<Block, Block> CORNICE = shell("city_cornice", MapColor.SAND);
    public static final DeferredHolder<Block, Block> ROOF = shell("city_roof", MapColor.COLOR_GRAY);
    /** Windows of sealed buildings: black mirrors with nothing behind them. */
    public static final DeferredHolder<Block, Block> MIRROR = reg("city_mirror", () -> new Block(hard(MapColor.COLOR_BLACK, SoundType.GLASS)));
    public static final DeferredHolder<Block, Block> WINDOW = reg("city_window", () -> new net.minecraft.world.level.block.TransparentBlock(hard(MapColor.NONE, SoundType.GLASS).noOcclusion()
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final DeferredHolder<Block, Block> SEALED_DOOR = reg("city_sealed_door", () -> new Tall(hard(MapColor.COLOR_BLACK, SoundType.METAL)));
    // street furniture
    public static final DeferredHolder<Block, Block> LAMP_POLE = piece("city_lamp_pole", MapColor.METAL, 0, 6.5, 0, 6.5, 9.5, 16, 9.5);
    public static final DeferredHolder<Block, Block> LAMP_HEAD = piece("city_lamp_head", MapColor.METAL, 0, 5, 0, 0, 11, 16, 10);
    public static final DeferredHolder<Block, Block> LAMP_HEAD_LIT = piece("city_lamp_head_lit", MapColor.METAL, 14, 5, 0, 0, 11, 16, 10);
    public static final DeferredHolder<Block, Block> TRAFFIC_LIGHT = reg("city_traffic_light", () -> new TrafficLight(hard(MapColor.COLOR_BLACK, SoundType.METAL).noOcclusion().lightLevel(s -> 5).randomTicks()));
    public static final DeferredHolder<Block, Block> HYDRANT = piece("city_hydrant", MapColor.COLOR_RED, 0, 4, 0, 4, 12, 13, 12);
    public static final DeferredHolder<Block, Block> TRASH_CAN = piece("city_trash_can", MapColor.COLOR_GREEN, 0, 3, 0, 3, 13, 15, 13);
    public static final DeferredHolder<Block, Block> BENCH = piece("city_bench", MapColor.WOOD, 0, 0, 0, 3, 16, 14, 14);
    public static final DeferredHolder<Block, Block> BUS_STOP = reg("city_bus_stop", () -> new Tall(hard(MapColor.COLOR_BLUE, SoundType.METAL).noOcclusion()) {
        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Block.box(6, 0, 6, 10, 16, 10);
        }
    });
    public static final DeferredHolder<Block, Block> PARKING_METER = piece("city_parking_meter", MapColor.METAL, 0, 5, 0, 5, 11, 16, 11);
    public static final DeferredHolder<Block, Block> AC_UNIT = piece("city_ac_unit", MapColor.METAL, 0, 0, 0, 1, 16, 14, 15);
    public static final DeferredHolder<Block, Block> AWNING = piece("city_awning", MapColor.COLOR_GREEN, 0, 0, 4, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> BEACON = piece("city_beacon", MapColor.COLOR_RED, 12, 5, 0, 5, 11, 12, 11);
    /** Vending machine (two blocks tall): a free almond water now and then. */
    public static final DeferredHolder<Block, Block> VENDING = reg("city_vending_machine", () -> new Vending(hard(MapColor.COLOR_LIGHT_BLUE, SoundType.METAL).noOcclusion().lightLevel(s -> 7)));
    public static final DeferredHolder<Block, Block> ARROW_SIGN = reg("city_arrow_sign", () -> new ArrowSign(soft(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion().lightLevel(s -> 9).emissiveRendering((s, l, p) -> true)));
    public static final DeferredHolder<Block, Block> BOLLARD = piece("city_bollard", MapColor.METAL, 0, 6, 0, 6, 10, 14, 10);
    public static final DeferredHolder<Block, Block> LETTER_BOX = piece("city_letter_box", MapColor.COLOR_BLUE, 0, 2, 0, 3, 14, 16, 13);
    public static final DeferredHolder<Block, Block> NEWS_BOX = piece("city_news_box", MapColor.COLOR_YELLOW, 0, 3, 0, 4, 13, 16, 12);
    public static final DeferredHolder<Block, Block> BIKE_RACK = piece("city_bike_rack", MapColor.METAL, 0, 0, 0, 6, 16, 13, 10);
    public static final DeferredHolder<Block, Block> FLOWER_TUB = piece("city_flower_tub", MapColor.COLOR_LIGHT_GRAY, 0, 1, 0, 1, 15, 14, 15);
    public static final DeferredHolder<Block, Block> PHONE_BOOTH = reg("city_phone_booth", () -> new PhoneBooth(hard(MapColor.COLOR_LIGHT_BLUE, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(Tall.UPPER) ? 8 : 0)));
    /** Two blocks wide: part 0 on the reader's left. */
    public static final DeferredHolder<Block, Block> DUMPSTER = reg("city_dumpster", () -> new Parts(hard(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion(), 0, 0, 1, 16, 16, 15));
    /** Iron balconies on brick walls: part 0 balcony, 1 balcony with ladder. */
    public static final DeferredHolder<Block, Block> FIRE_ESCAPE = reg("city_fire_escape", () -> new Parts(hard(MapColor.COLOR_BLACK, SoundType.METAL).noOcclusion(), 0, 0, 0, 16, 2, 16));
    public static final DeferredHolder<Block, Block> SHUTTER = shell("city_shutter", MapColor.METAL);
    /** Three blocks wide shop sign: NAME picks the shop, part 0..2 from the reader's left. */
    public static final DeferredHolder<Block, Block> STORE_SIGN = reg("city_store_sign", () -> new StoreSign(hard(MapColor.COLOR_RED, SoundType.METAL).noOcclusion().lightLevel(s -> 4)));
    public static final DeferredHolder<Block, Block> CURB = reg("city_curb", () -> new DecorBlock(hard(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE), Shapes.block()));
    public static final DeferredHolder<Block, Block> TREE_GRATE = shell("city_tree_grate", MapColor.COLOR_BLACK);
    // green that was planted by a city
    public static final DeferredHolder<Block, Block> LAWN = reg("city_lawn", () -> new Block(hard(MapColor.GRASS, SoundType.GRASS)));
    public static final DeferredHolder<Block, Block> BARK = reg("city_plane_trunk", () -> new Block(hard(MapColor.WOOD, SoundType.WOOD).noOcclusion()) {
        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Block.box(3, 0, 3, 13, 16, 13);
        }
    });
    public static final DeferredHolder<Block, Block> LEAVES = reg("city_plane_leaves", () -> new Block(leaf(MapColor.PLANT)));
    public static final DeferredHolder<Block, Block> LEAVES_GINKGO = reg("city_ginkgo_leaves", () -> new Block(leaf(MapColor.COLOR_YELLOW)));
    public static final DeferredHolder<Block, Block> HEDGE = reg("city_hedge", () -> new Block(leaf(MapColor.PLANT)));
    // roofs
    public static final DeferredHolder<Block, Block> SHINGLE_STAIRS = reg("city_shingle_stairs", () -> new net.minecraft.world.level.block.StairBlock(CONCRETE_GREY.get().defaultBlockState(),
            hard(MapColor.COLOR_GRAY, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> WOOD_STAIRS = reg("city_wood_stairs", () -> new net.minecraft.world.level.block.StairBlock(CONCRETE_GREY.get().defaultBlockState(),
            hard(MapColor.WOOD, SoundType.WOOD)));
    public static final DeferredHolder<Block, Block> TANK = shell("city_water_tank", MapColor.WOOD);
    public static final DeferredHolder<Block, Block> TANK_ROOF = piece("city_water_tank_roof", MapColor.COLOR_GRAY, 0, 0, 0, 0, 16, 8, 16);
    // --- 0.53.0: subway, canals, school, hospital, base, plant
    public static final DeferredHolder<Block, Block> RAIL = reg("city_rail", () -> new DecorBlock(hard(MapColor.STONE, SoundType.METAL), Shapes.block()));
    public static final DeferredHolder<Block, Block> SUBWAY_TILE = shell("city_subway_tile", MapColor.QUARTZ);
    public static final DeferredHolder<Block, Block> SUBWAY_TILE_LINE = shell("city_subway_tile_line", MapColor.COLOR_GREEN);
    public static final DeferredHolder<Block, Block> TACTILE = shell("city_tactile", MapColor.COLOR_YELLOW);
    public static final DeferredHolder<Block, Block> SUBWAY_SIGN = reg("city_subway_sign", () -> new Post(hard(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(Tall.UPPER) ? 9 : 0)));
    public static final DeferredHolder<Block, Block> TRAIN_PANEL = shell("city_train_panel", MapColor.METAL);
    public static final DeferredHolder<Block, Block> TRAIN_WINDOW = reg("city_train_window", () -> new net.minecraft.world.level.block.TransparentBlock(hard(MapColor.NONE, SoundType.GLASS).noOcclusion()
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final DeferredHolder<Block, Block> TRAIN_SEAT = piece("city_train_seat", MapColor.COLOR_ORANGE, 0, 0, 0, 5, 16, 16, 16);
    public static final DeferredHolder<Block, Block> RAILING = piece("city_railing", MapColor.METAL, 0, 0, 0, 0, 16, 16, 2);
    public static final DeferredHolder<Block, Block> CANAL_WALL = shell("city_canal_wall", MapColor.STONE);
    public static final DeferredHolder<Block, Block> SIDEWALK_STAIRS = reg("city_sidewalk_stairs", () -> new net.minecraft.world.level.block.StairBlock(CONCRETE_GREY.get().defaultBlockState(),
            hard(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> LOCKER = reg("city_locker", () -> new Tall(hard(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion()));
    public static final DeferredHolder<Block, Block> CHALKBOARD = reg("city_chalkboard", () -> new Parts(hard(MapColor.COLOR_GREEN, SoundType.WOOD).noOcclusion(), 0, 0, 14, 16, 16, 16));
    public static final DeferredHolder<Block, Block> HOSPITAL_BED = reg("city_hospital_bed", () -> new Parts(hard(MapColor.SNOW, SoundType.METAL).noOcclusion(), 0, 0, 0, 16, 11, 16));
    public static final DeferredHolder<Block, Block> IV_STAND = piece("city_iv_stand", MapColor.METAL, 0, 6, 0, 6, 10, 16, 10);
    public static final DeferredHolder<Block, Block> CURTAIN = piece("city_curtain", MapColor.COLOR_LIGHT_GREEN, 0, 0, 0, 7, 16, 16, 9);
    public static final DeferredHolder<Block, Block> WHEELCHAIR = piece("city_wheelchair", MapColor.COLOR_BLACK, 0, 2, 0, 1, 14, 16, 15);
    public static final DeferredHolder<Block, Block> SURGERY_LAMP = piece("city_surgery_lamp", MapColor.SNOW, 13, 2, 6, 2, 14, 16, 14);
    public static final DeferredHolder<Block, Block> RADIO = reg("city_radio", () -> new Radio(hard(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion().lightLevel(s -> 5)));
    public static final DeferredHolder<Block, Block> RADIATION_SIGN = piece("city_radiation_sign", MapColor.COLOR_YELLOW, 0, 2, 0, 6, 14, 16, 10);
    public static final DeferredHolder<Block, Block> FENCE = piece("city_fence", MapColor.METAL, 0, 0, 0, 7, 16, 16, 9);
    public static final DeferredHolder<Block, Block> CONTROL_ROD = shell("city_control_rod", MapColor.METAL);
    public static final DeferredHolder<Block, Block> RED_PANEL = shell("city_red_panel", MapColor.COLOR_RED);
    /** Billboard: one block, drawn 5 x 3 blocks large by {@link CityClient}; AD is only used by the drawing. */
    public static final DeferredHolder<Block, Block> BILLBOARD = reg("city_billboard", () -> new Billboard(hard(MapColor.SNOW, SoundType.METAL).noOcclusion().noCollission()));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<BillboardEntity>> BILLBOARD_ENTITY = ModBlocks.BLOCK_ENTITIES.register("city_billboard",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(BillboardEntity::new, BILLBOARD.get()).build(null));
    /** Only a model holder for {@link CityCar}: part 0 front half, 1 rear half. */
    public static final DeferredHolder<Block, Block> CAR_MODEL = ModBlocks.BLOCKS.register("city_car", () -> new CarModel(hard(MapColor.METAL, SoundType.METAL).noOcclusion().noCollission()));
    // storage
    public static final DeferredHolder<Block, Block> CABINET = reg("city_filing_cabinet", () -> new Storage(soft(MapColor.METAL, SoundType.METAL).noOcclusion()));
    public static final DeferredHolder<Block, Block> SAFE = reg("city_safe", () -> new Storage(hard(MapColor.METAL, SoundType.METAL).noOcclusion()));
    public static final DeferredHolder<net.minecraft.world.level.block.entity.BlockEntityType<?>, net.minecraft.world.level.block.entity.BlockEntityType<StorageEntity>> STORAGE_ENTITY = ModBlocks.BLOCK_ENTITIES.register("city_storage",
            () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(StorageEntity::new, CABINET.get(), SAFE.get(), de.officerooms.megastructure.GrandBlocks.TRUNK.get(), de.officerooms.megastructure.CinePalaceBlocks.BOX.get(), de.officerooms.megastructure.GalleriaBlocks.BOX.get()).build(null));
    // interiors
    public static final DeferredHolder<Block, Block> INNER_WALL = reg("city_inner_wall", () -> new Block(soft(MapColor.SNOW, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> INNER_WALL_GREEN = reg("city_inner_wall_green", () -> new Block(soft(MapColor.COLOR_LIGHT_GREEN, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> LINOLEUM = reg("city_linoleum", () -> new Block(hard(MapColor.SAND, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> TERRAZZO = reg("city_terrazzo", () -> new Block(hard(MapColor.QUARTZ, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> CARPET = reg("city_carpet", () -> new Block(hard(MapColor.COLOR_BLUE, SoundType.WOOL)));
    public static final DeferredHolder<Block, Block> CEILING_LAMP = piece("city_ceiling_lamp", MapColor.SNOW, 12, 2, 14, 2, 14, 16, 14);
    public static final DeferredHolder<Block, Block> STAIRS = reg("city_stairs", () -> new net.minecraft.world.level.block.StairBlock(CONCRETE_GREY.get().defaultBlockState(),
            hard(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> LIFT_PANEL = reg("city_lift_panel", () -> new LiftPanel(hard(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 6)));
    /** The ways in and out: KIND 0 to the city, 1 hotel, 2 cinema, 3 mall, 4 offices. */
    public static final DeferredHolder<Block, Block> PASSAGE = reg("city_passage", () -> new Passage(hard(MapColor.SNOW, SoundType.WOOL).noCollission().noOcclusion()
            .lightLevel(s -> s.getValue(Passage.KIND) == 0 ? 13 : 3)));

    private static Block.Properties leaf(MapColor c) {
        return hard(c, SoundType.GRASS).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false);
    }

    /** A thin pole of two blocks. */
    public static final class Post extends Tall {
        public Post(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Block.box(6, 0, 6, 10, 16, 10);
        }
    }

    public static final class Billboard extends DecorBlock implements net.minecraft.world.level.block.EntityBlock {
        public static final int ADS = 8;
        public static final IntegerProperty AD = IntegerProperty.create("ad", 0, ADS - 1);
        public static final BooleanProperty RIGHT = BooleanProperty.create("right");

        public Billboard(Properties p) {
            super(p, Block.box(0, 0, 0, 16, 16, 4));
            registerDefaultState(defaultBlockState().setValue(AD, 0).setValue(RIGHT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(AD, RIGHT);
        }

        @Override
        public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState s) {
            return net.minecraft.world.level.block.RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return new BillboardEntity(pos, s);
        }
    }

    /** Client side memory of one billboard: which ad it shows and when it was last looked at. */
    public static final class BillboardEntity extends net.minecraft.world.level.block.entity.BlockEntity {
        int ad = -1;
        long seen;

        public BillboardEntity(BlockPos pos, BlockState s) {
            super(BILLBOARD_ENTITY.get(), pos, s);
        }

    }

    public static final class CarModel extends DecorBlock {
        public static final int PAINTS = 5;
        public static final IntegerProperty PAINT = IntegerProperty.create("paint", 0, PAINTS - 1);
        public static final BooleanProperty REAR = BooleanProperty.create("rear");

        public CarModel(Properties p) {
            super(p, Shapes.block());
            registerDefaultState(defaultBlockState().setValue(PAINT, 0).setValue(REAR, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PAINT, REAR);
        }
    }

    /** The radio of Base Beta: the last messages, over and over. */
    public static final class Radio extends DecorBlock {
        private static final String[] LINES = {"\"Base Beta, this is Alpha. Please respond. ... Please respond.\"", "\"... all personnel to the subway. I repeat, do not run. They notice when you run.\"",
                "\"It is twelve o'clock. This is an automated message. It is twelve o'clock.\"", "\"Who hit it? Who hit the dog?\"", "\"We can see the tower from here. There is somebody in the top window.\"",
                "A long hiss. Then somebody breathes in, as if about to speak.", "\"If you hear this, there are still beds. The kitchen is stocked. Nobody is angry with you.\""};

        public Radio(Properties p) {
            super(p, Block.box(1, 0, 3, 15, 11, 13));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                level.playSound(null, pos, CityEvents.RADIO.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1F);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(LINES[level.random.nextInt(LINES.length)])
                        .withStyle(net.minecraft.ChatFormatting.GREEN, net.minecraft.ChatFormatting.ITALIC), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** Several pieces side by side. */
    public static class Parts extends CinemaBlocks.Turned {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);

        public Parts(Properties p, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(p, x0, y0, z0, x1, y1, z1);
            registerDefaultState(defaultBlockState().setValue(PART, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART);
        }
    }

    public static final class StoreSign extends Parts {
        public static final int NAMES = 10;
        public static final IntegerProperty NAME = IntegerProperty.create("name", 0, NAMES - 1);

        public StoreSign(Properties p) {
            super(p, 0, 1, 13, 16, 15, 16);
            registerDefaultState(defaultBlockState().setValue(NAME, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(NAME);
        }
    }

    /** Steam rises from the manholes now and then. Something down there is warm. */
    public static final class Manhole extends Block {
        public Manhole(Properties p) {
            super(p);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(3) == 0) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.3 + r.nextDouble() * 0.4, pos.getY() + 1.05,
                        pos.getZ() + 0.3 + r.nextDouble() * 0.4, 0, 0.02, 0);
            }
        }
    }

    public static final class PhoneBooth extends Tall {
        private static final String[] LINES = {"No dial tone. Someone is breathing on the other end.", "\"The time is twelve o'clock exactly.\"",
                "It rings once. Down the street, another phone starts to ring.", "\"All lines are busy. You are the only caller.\"",
                "You hear a street, footsteps, and a phone being picked up."};

        public PhoneBooth(Properties p) {
            super(p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_ON, net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 0.7F);
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(LINES[level.random.nextInt(LINES.length)])
                        .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** Filing cabinet and safe: 27 slots with a loot table. */
    public static final class Storage extends DecorBlock implements net.minecraft.world.level.block.EntityBlock {
        public Storage(Properties p) {
            super(p, Block.box(1, 0, 1, 15, 16, 15));
        }

        @Override
        public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return new StorageEntity(pos, s);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof StorageEntity e) {
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.3F);
                player.openMenu(e);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void onRemove(BlockState s, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!s.is(next.getBlock()) && level.getBlockEntity(pos) instanceof StorageEntity e) {
                net.minecraft.world.Containers.dropContents(level, pos, e);
            }
            super.onRemove(s, level, pos, next, moving);
        }
    }

    public static final class StorageEntity extends net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity {
        private net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items = net.minecraft.core.NonNullList.withSize(27, net.minecraft.world.item.ItemStack.EMPTY);

        public StorageEntity(BlockPos pos, BlockState s) {
            super(STORAGE_ENTITY.get(), pos, s);
        }

        @Override
        protected net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> l) {
            items = l;
        }

        @Override
        protected net.minecraft.network.chat.Component getDefaultName() {
            return net.minecraft.network.chat.Component.translatable(getBlockState().getBlock().getDescriptionId());
        }

        @Override
        protected net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inv) {
            return net.minecraft.world.inventory.ChestMenu.threeRows(id, inv, this);
        }

        @Override
        public int getContainerSize() {
            return 27;
        }

        @Override
        protected void loadAdditional(net.minecraft.nbt.CompoundTag t, net.minecraft.core.HolderLookup.Provider reg) {
            super.loadAdditional(t, reg);
            items = net.minecraft.core.NonNullList.withSize(27, net.minecraft.world.item.ItemStack.EMPTY);
            if (!tryLoadLootTable(t)) {
                net.minecraft.world.ContainerHelper.loadAllItems(t, items, reg);
            }
        }

        @Override
        protected void saveAdditional(net.minecraft.nbt.CompoundTag t, net.minecraft.core.HolderLookup.Provider reg) {
            super.saveAdditional(t, reg);
            if (!trySaveLootTable(t)) {
                net.minecraft.world.ContainerHelper.saveAllItems(t, items, reg);
            }
        }
    }

    /** Two blocks tall: UPPER. */
    public static class Tall extends DecorBlock {
        public static final BooleanProperty UPPER = BooleanProperty.create("upper");

        public Tall(Properties p) {
            super(p, Shapes.block());
            registerDefaultState(defaultBlockState().setValue(UPPER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(UPPER);
        }
    }

    public static final class Vending extends Tall {
        public Vending(Properties p) {
            super(p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp) {
                CityEvents.vend(sp, s.getValue(UPPER) ? pos.below() : pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** Three lamps that change on their own although nobody drives here. */
    public static final class TrafficLight extends DecorBlock {
        public static final IntegerProperty LAMP = IntegerProperty.create("lamp", 0, 2);

        public TrafficLight(Properties p) {
            super(p, Block.box(5, 0, 5, 11, 16, 11));
            registerDefaultState(defaultBlockState().setValue(LAMP, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(LAMP);
        }

        @Override
        public void randomTick(BlockState s, net.minecraft.server.level.ServerLevel l, BlockPos p, RandomSource r) {
            l.setBlock(p, s.setValue(LAMP, (s.getValue(LAMP) + 1) % 3), 2);
            l.playSound(null, p, net.minecraft.sounds.SoundEvents.STONE_BUTTON_CLICK_OFF, net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.6F);
        }
    }

    /** Green road sign "11" with an arrow to the reader's left or right. */
    public static final class ArrowSign extends DecorBlock {
        public static final BooleanProperty RIGHT = BooleanProperty.create("right");
        public static final BooleanProperty AHEAD = BooleanProperty.create("ahead");

        public ArrowSign(Properties p) {
            super(p, Block.box(2, 0, 2, 14, 16, 14));
            registerDefaultState(defaultBlockState().setValue(RIGHT, false).setValue(AHEAD, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RIGHT, AHEAD);
        }
    }

    public static final class LiftPanel extends CinemaBlocks.Turned {
        public LiftPanel(Properties p) {
            super(p, 4, 2, 14, 12, 14, 16);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp) {
                CityEvents.lift(sp, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static final class Passage extends Block {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 4);

        public Passage(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(KIND, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(KIND);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.block();
        }

        @Override
        public boolean skipRendering(BlockState s, BlockState next, Direction d) {
            return next.is(this) || super.skipRendering(s, next, d);
        }

        @Override
        public void entityInside(BlockState s, Level level, BlockPos pos, Entity e) {
            if (e instanceof ServerPlayer p && !p.isPassenger()) {
                de.officerooms.world.Travel.later(p, () -> CityEvents.passage(p, pos.immutable(), s.getValue(KIND)));
            }
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (s.getValue(KIND) == 0 && r.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.CLOUD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble() * 0.4, pos.getZ() + r.nextDouble(),
                        -0.03 + r.nextDouble() * 0.01, 0, 0);
            }
        }
    }
}
