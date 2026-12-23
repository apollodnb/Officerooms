package de.officerooms.megastructure;

import de.officerooms.block.DecorBlock;
import de.officerooms.block.ModBlocks;
import de.officerooms.city.CityBlocks;
import de.officerooms.compat.FurnitureBuilder;
import de.officerooms.core.ModSounds;
import de.officerooms.megastructure.GrandMall.P;
import de.officerooms.room.OfficePlanner;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.56.0: blocks of the rebuilt mall (own designs, drawn by tools/gen_0560.py), their states and the decoration pass. */
public final class GalleriaBlocks {

    private GalleriaBlocks() {
    }

    public static void init() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register("galleria_" + name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register("galleria_" + name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static Block.Properties wood() {
        return Block.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.6F, 4F).sound(SoundType.WOOD);
    }

    private static Block.Properties stone() {
        return Block.Properties.of().mapColor(MapColor.QUARTZ).strength(2F, 6F).sound(SoundType.STONE);
    }

    private static Block.Properties wool() {
        return Block.Properties.of().mapColor(MapColor.COLOR_PINK).strength(1F, 3F).sound(SoundType.WOOL);
    }

    private static Block.Properties metal() {
        return Block.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 6F).sound(SoundType.METAL);
    }

    private static DeferredHolder<Block, Block> cube(String name, Supplier<Block.Properties> p, int light) {
        return reg(name, () -> new Block(p.get().lightLevel(s -> light)));
    }

    private static DeferredHolder<Block, Block> piece(String name, Supplier<Block.Properties> p, int light, double... b) {
        return reg(name, () -> new CinemaBlocks.Turned(p.get().noOcclusion().lightLevel(s -> light), b[0], b[1], b[2], b[3], b[4], b[5]));
    }

    @SuppressWarnings("unchecked")
    private static DeferredHolder<Block, Block>[] four(String prefix, Supplier<Block.Properties> p, String... names) {
        DeferredHolder<Block, Block>[] a = new DeferredHolder[names.length];
        for (int i = 0; i < a.length; i++) {
            a[i] = cube(prefix + names[i], p, 0);
        }
        return a;
    }

    public static final DeferredHolder<Block, Block> FL_CREAM = cube("floor_cream", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> FL_TERRA = cube("floor_terracotta", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> FL_TEAL = cube("floor_teal", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> FL_CRACK = cube("floor_cracked", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> EDGE = cube("gallery_edge", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> PLASTER = cube("plaster", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> PILASTER = cube("pilaster", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> CORNICE = cube("cornice", GalleriaBlocks::stone, 0);
    static final DeferredHolder<Block, Block>[] FASCIA = four("fascia_", GalleriaBlocks::metal, "brown", "teal", "rose", "mustard");
    public static final DeferredHolder<Block, Block> NEON_TEAL = cube("neon_teal", GalleriaBlocks::metal, 9);
    public static final DeferredHolder<Block, Block> NEON_PINK = cube("neon_pink", GalleriaBlocks::metal, 9);
    public static final DeferredHolder<Block, Block> NEON_OFF = cube("neon_off", GalleriaBlocks::metal, 0);
    public static final DeferredHolder<Block, Block> VAULT = cube("roof_rib", GalleriaBlocks::metal, 0);
    public static final DeferredHolder<Block, Block> PANEL = cube("escalator_panel", GalleriaBlocks::metal, 0);
    public static final DeferredHolder<Block, Block> STEP_BODY = cube("stone_block", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> STEP = reg("stone_stairs", () -> new StairBlock(Blocks.STONE.defaultBlockState(), stone()));
    static final DeferredHolder<Block, Block>[] STORE = four("store_wall_", GalleriaBlocks::wood, "rose", "walnut", "navy", "green");
    public static final DeferredHolder<Block, Block> PARQUET = cube("store_parquet", GalleriaBlocks::wood, 0);
    public static final DeferredHolder<Block, Block> ROSE = cube("store_carpet_rose", GalleriaBlocks::wool, 0);
    public static final DeferredHolder<Block, Block> NAVY = cube("store_carpet_navy", GalleriaBlocks::wool, 0);
    public static final DeferredHolder<Block, Block> WHITE = cube("store_tile", GalleriaBlocks::stone, 0);
    public static final DeferredHolder<Block, Block> TURF = cube("artificial_turf", GalleriaBlocks::wool, 0);
    public static final DeferredHolder<Block, Block> SNOW = cube("cotton_snow", GalleriaBlocks::wool, 0);
    static final DeferredHolder<Block, Block>[] SHOW = four("showroom_wall_", GalleriaBlocks::wood, "leaf", "stripe", "dots", "winter");
    public static final DeferredHolder<Block, Block> STAINED = cube("stained_glass", GalleriaBlocks::stone, 8);
    public static final DeferredHolder<Block, Block> PODIUM = cube("podium", GalleriaBlocks::wood, 0);
    public static final DeferredHolder<Block, Block> CORE = cube("carousel_mirror", GalleriaBlocks::metal, 4);
    public static final DeferredHolder<Block, Block> CANOPY_RED = cube("carousel_roof_red", GalleriaBlocks::wood, 0);
    public static final DeferredHolder<Block, Block> CANOPY_CREAM = cube("carousel_roof_cream", GalleriaBlocks::wood, 0);
    // pieces
    public static final DeferredHolder<Block, Block> BOARDS = piece("carousel_boards", GalleriaBlocks::wood, 0, 0, 0, 0, 16, 8, 16);
    public static final DeferredHolder<Block, Block> AWNING_RED = piece("awning_red", () -> wool().noCollission(), 0, 0, 2, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> AWNING_TEAL = piece("awning_teal", () -> wool().noCollission(), 0, 0, 2, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> RAIL = piece("glass_rail", GalleriaBlocks::metal, 0, 0, 0, 0, 16, 16, 3);
    public static final DeferredHolder<Block, Block> COLUMN = piece("column", GalleriaBlocks::stone, 0, 1, 0, 1, 15, 16, 15);
    public static final DeferredHolder<Block, Block> COLUMN_BASE = piece("column_base", GalleriaBlocks::stone, 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> COLUMN_CAP = piece("column_cap", GalleriaBlocks::stone, 8, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> VITRINE = piece("display_case", GalleriaBlocks::wood, 6, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> ADVERT = reg("advert", () -> new Choice(metal().noCollission().noOcclusion().lightLevel(s -> 11), "motif", 0, -4, 13, 16, 20, 16));
    public static final DeferredHolder<Block, Block> DEPT_SIGN = reg("dept_sign", () -> new Sign(metal().noCollission().noOcclusion().lightLevel(s -> 7)));
    public static final DeferredHolder<Block, Block> PRICE = piece("price_tag", () -> metal().noCollission(), 0, 4, 0, 4, 12, 14, 12);
    public static final DeferredHolder<Block, Block> MANNEQUIN = reg("mannequin", () -> new Mannequin(stone().noOcclusion()));
    public static final DeferredHolder<Block, Block> BOX = reg("stock_box", () -> new CityBlocks.Storage(wood().noOcclusion()));
    public static final DeferredHolder<Block, Block> PALM_TRUNK = piece("palm_trunk", GalleriaBlocks::wood, 0, 5, 0, 5, 11, 16, 11);
    public static final DeferredHolder<Block, Block> PALM_CROWN = piece("palm_crown", () -> wood().noCollission(), 0, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> CLOCK = piece("clock", () -> metal().noCollission(), 7, 0, 0, 0, 16, 16, 16);
    public static final DeferredHolder<Block, Block> HORSE = reg("horse", () -> new Horse(wood().noOcclusion()));
    public static final DeferredHolder<Block, Block> CAROUSEL = reg("carousel", () -> new Carousel(metal().noOcclusion()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CarouselEntity>> CAROUSEL_ENTITY = ModBlocks.BLOCK_ENTITIES.register("galleria_carousel",
            () -> BlockEntityType.Builder.of(CarouselEntity::new, CAROUSEL.get()).build(null));
    public static final DeferredHolder<Block, Block> CAMERA = piece("camera", () -> metal().noCollission(), 0, 5, 4, 3, 11, 16, 13);
    public static final DeferredHolder<Block, Block> CONSOLE = reg("console", () -> new Console(metal().noOcclusion().lightLevel(s -> 6)));
    public static final DeferredHolder<Block, Block> GUMBALL = piece("gumball_machine", GalleriaBlocks::metal, 0, 4, 0, 4, 12, 16, 12);
    public static final DeferredHolder<Block, Block> PAYPHONE = piece("payphone", GalleriaBlocks::metal, 3, 1, 0, 6, 15, 16, 16);
    public static final DeferredHolder<Block, Block> PHOTO = reg("photo_booth", () -> new GrandBlocks.Tall(metal().noOcclusion().lightLevel(s -> s.getValue(GrandBlocks.Tall.UPPER) ? 8 : 0), 0, 0, 16, 16));
    public static final DeferredHolder<Block, Block> TREE = reg("xmas_tree", () -> new GrandBlocks.Tall(wood().noOcclusion().lightLevel(s -> 7), 1, 1, 15, 15));
    public static final DeferredHolder<Block, Block> FLAMINGO = piece("flamingo", GalleriaBlocks::wood, 0, 4, 0, 2, 12, 16, 14);
    public static final DeferredHolder<Block, Block> FENCE = piece("picket_fence", GalleriaBlocks::wood, 0, 0, 0, 6, 16, 16, 10);
    public static final DeferredHolder<Block, Block> CAGE = piece("pet_cage", GalleriaBlocks::metal, 0, 0, 0, 1, 16, 15, 15);

    // --- block classes ----------------------------------------------------------------------------------------------------

    /** Light box on a wall: motif 0..5. */
    public static final class Choice extends CinemaBlocks.Turned {
        public static final IntegerProperty MOTIF = IntegerProperty.create("motif", 0, 5);

        public Choice(Properties p, String name, double x0, double y0, double z0, double x1, double y1, double z1) {
            super(p, x0, 0, z0, x1, 16, z1);
            registerDefaultState(defaultBlockState().setValue(MOTIF, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(MOTIF);
        }
    }

    /** Hanging department sign, readable from both sides. */
    public static final class Sign extends CinemaBlocks.Turned {
        public static final IntegerProperty TEXT = IntegerProperty.create("text", 0, 11);

        public Sign(Properties p) {
            super(p, 0, 3, 7, 16, 16, 9);
            registerDefaultState(defaultBlockState().setValue(TEXT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(TEXT);
        }
    }

    /** Shop window dummy, two blocks tall, eight outfits. See {@link MannequinEvents} for what it does when nobody looks. */
    public static final class Mannequin extends CinemaBlocks.Turned {
        /** Solid for players; monsters shove their way between the dummies (Aranea is wider than the aisles). */
        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getCollisionShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos pos,
                net.minecraft.world.phys.shapes.CollisionContext c) {
            return c instanceof net.minecraft.world.phys.shapes.EntityCollisionContext e && e.getEntity() instanceof net.minecraft.world.entity.Mob
                    ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getCollisionShape(s, l, pos, c);
        }

        public static final BooleanProperty UPPER = GrandBlocks.Tall.UPPER;
        public static final IntegerProperty OUTFIT = IntegerProperty.create("outfit", 0, 7);

        public Mannequin(Properties p) {
            super(p, 4, 0, 4, 12, 16, 12);
            registerDefaultState(defaultBlockState().setValue(UPPER, false).setValue(OUTFIT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(UPPER, OUTFIT);
        }

        @Override
        public BlockState updateShape(BlockState s, Direction d, BlockState other, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos from) {
            boolean up = s.getValue(UPPER);
            if (d == (up ? Direction.DOWN : Direction.UP) && !other.is(this)) {
                return Blocks.AIR.defaultBlockState();                       // half a dummy does not stand
            }
            return super.updateShape(s, d, other, level, pos, from);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState s, net.minecraft.world.entity.LivingEntity who, net.minecraft.world.item.ItemStack stack) {
            if (level.getBlockState(pos.above()).canBeReplaced()) {
                level.setBlock(pos.above(), s.setValue(UPPER, true), 3);
            }
        }
    }

    public static final class Horse extends CinemaBlocks.Turned {
        public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 3);

        public Horse(Properties p) {
            super(p, 4, 0, 0, 12, 16, 16);
            registerDefaultState(defaultBlockState().setValue(COLOR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(COLOR);
        }
    }

    /** Middle of the carousel. The horses are drawn by its renderer. */
    public static final class Carousel extends DecorBlock implements EntityBlock {
        private static long next;

        public Carousel(Properties p) {
            super(p, net.minecraft.world.phys.shapes.Shapes.block());
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return new CarouselEntity(pos, s);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource rnd) {
            long now = System.currentTimeMillis();
            if (now < next || !(level.getBlockEntity(pos) instanceof CarouselEntity e) || e.speed < 0.08F) {
                return;
            }
            next = now + 30000;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 4, pos.getZ() + 0.5, ModSounds.MALL_MUZAK.get(), SoundSource.BLOCKS, 1.6F, 0.62F, false);
        }
    }

    /** Client side state of the carousel: it turns while nobody is close and stops when somebody comes. */
    public static final class CarouselEntity extends BlockEntity {
        public float angle;
        public float speed;
        public long last;

        public CarouselEntity(BlockPos pos, BlockState s) {
            super(CAROUSEL_ENTITY.get(), pos, s);
        }

    }

    /** The guard's console: shows the pictures of the cameras. */
    public static final class Console extends CinemaBlocks.Turned {
        public Console(Properties p) {
            super(p, 0, 0, 0, 16, 22, 16);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide) {
                de.officerooms.client.CameraScreen.open(pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    // --- states -------------------------------------------------------------------------------------------------------------

    private static final Direction[] DIRS = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

    private static BlockState f(DeferredHolder<Block, Block> b, Direction d) {
        return b.get().defaultBlockState().setValue(DecorBlock.FACING, d);
    }

    private static BlockState[] states;

    /** State for a voxel code of {@link GrandMall}. */
    public static BlockState state(int code) {
        BlockState[] a = states;
        if (a == null) {
            a = new BlockState[GrandMall.ALL.length * 4];
            for (int i = 0; i < a.length; i++) {
                a[i] = make(GrandMall.ALL[i >> 2], DIRS[i & 3]);
            }
            states = a;
        }
        return a[code];
    }

    private static BlockState make(P p, Direction d) {
        return switch (p) {
            case THING -> Blocks.AIR.defaultBlockState();
            case GLOW -> Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, 13);
            case FL_CREAM, TILE, TILE_B, TILE_C -> FL_CREAM.get().defaultBlockState();
            case FL_TERRA -> FL_TERRA.get().defaultBlockState();
            case FL_TEAL -> FL_TEAL.get().defaultBlockState();
            case FL_CRACK -> FL_CRACK.get().defaultBlockState();
            case EDGE -> EDGE.get().defaultBlockState();
            case PLASTER -> PLASTER.get().defaultBlockState();
            case PILASTER -> PILASTER.get().defaultBlockState();
            case CORNICE -> CORNICE.get().defaultBlockState();
            case FASCIA_0, FASCIA_1, FASCIA_2, FASCIA_3 -> FASCIA[p.ordinal() - P.FASCIA_0.ordinal()].get().defaultBlockState();
            case AWNING_0 -> f(AWNING_RED, d);
            case AWNING_1 -> f(AWNING_TEAL, d);
            case NEON_TEAL -> NEON_TEAL.get().defaultBlockState();
            case NEON_PINK -> NEON_PINK.get().defaultBlockState();
            case NEON_OFF -> NEON_OFF.get().defaultBlockState();
            case RAIL, RAIL_OLD -> f(RAIL, d);
            case COLUMN, PILLAR -> f(COLUMN, d);
            case COLUMN_BASE -> f(COLUMN_BASE, d);
            case COLUMN_CAP -> f(COLUMN_CAP, d);
            case ESCALATOR -> MallBlocks.ESCALATOR.get().defaultBlockState().setValue(StairBlock.FACING, d);
            case PANEL -> PANEL.get().defaultBlockState();
            case STEP -> STEP.get().defaultBlockState().setValue(StairBlock.FACING, d);
            case STEP_BODY -> STEP_BODY.get().defaultBlockState();
            case ADVERT -> f(ADVERT, d);
            case VAULT -> VAULT.get().defaultBlockState();
            case STORE_0, STORE_1, STORE_2, STORE_3 -> STORE[p.ordinal() - P.STORE_0.ordinal()].get().defaultBlockState();
            case PARQUET -> PARQUET.get().defaultBlockState();
            case ROSE -> ROSE.get().defaultBlockState();
            case NAVY -> NAVY.get().defaultBlockState();
            case WHITE -> WHITE.get().defaultBlockState();
            case TURF -> TURF.get().defaultBlockState();
            case SNOW -> SNOW.get().defaultBlockState();
            case SHOW_0, SHOW_1, SHOW_2, SHOW_3 -> SHOW[p.ordinal() - P.SHOW_0.ordinal()].get().defaultBlockState();
            case STAINED -> STAINED.get().defaultBlockState();
            case PODIUM -> PODIUM.get().defaultBlockState();
            case VITRINE -> f(VITRINE, d);
            case BOARDS -> f(BOARDS, d);
            case CORE -> CORE.get().defaultBlockState();
            case CANOPY_RED -> CANOPY_RED.get().defaultBlockState();
            case CANOPY_CREAM -> CANOPY_CREAM.get().defaultBlockState();
            case BULBS -> CinePalaceBlocks.BULBS.get().defaultBlockState();
            case ROD -> f(CinePalaceBlocks.ROD, d);
            case GLOBE -> f(CinePalaceBlocks.GLOBE, d);
            default -> MallBlocks.state(Mall.Part.valueOf(p.name()));
        };
    }

    // --- decoration -----------------------------------------------------------------------------------------------------------

    static void decorate(OfficePlanner p, GrandMall g, WorldGenLevel level, ChunkAccess chunk, int baseX, int baseZ, int yBase) {
        for (GrandMall.Extra e : g.extras()) {
            int x = baseX + e.x(), z = baseZ + e.z();
            if (!MegaDecorator.chunkHas(chunk, x, z)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, yBase + e.y(), z);
            Direction d = DIRS[e.dir()];
            if (e.id().startsWith("loot:")) {
                GrandBlocks.storage(p, level, pos, f(BOX, d), e.id().substring(5));
                continue;
            }
            BlockState s = null;
            if (e.rf() != null) {
                s = FurnitureBuilder.refurbished(e.rf(), d);
                if (s != null && e.rf().endsWith("_sofa") && e.id().equals("home_sofa")) {
                    int k = e.props().charAt(5) - '0';
                    s = CityBlocks.with(s, "shape", k == 0 ? "right" : k == 1 ? "middle" : "left");
                }
            }
            if (s == null) {
                s = CityBlocks.named(e.id(), d, e.props().isEmpty() ? null : e.props());
            }
            level.setBlock(pos, s, 2);
        }
    }
}
