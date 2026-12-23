package de.officerooms.meg;

import de.officerooms.block.ModBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 0.50.0: the blocks of the M.E.G. base: a hypermodern high-security floor with luxurious living quarters. All own
 * designs (assets from tools/gen_0500.py). The structure blocks cannot be mined (the base protects itself, see
 * {@link MegEvents}); furniture keeps normal values so players can furnish their own offices.
 */
public final class MegBlocks {

    private MegBlocks() {
    }

    public static void init() {
    }

    static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> {
            Block blk = r.get();
            if (blk instanceof DoorBlock) {
                return new net.minecraft.world.item.DoubleHighBlockItem(blk, new Item.Properties());
            }
            if (blk instanceof BedBlock) {
                return new net.minecraft.world.item.BedItem(blk, new Item.Properties().stacksTo(1));
            }
            return new BlockItem(blk, new Item.Properties());
        }));
        return r;
    }

    static BlockBehaviour.Properties hard(MapColor c, SoundType s) {
        return Block.Properties.of().mapColor(c).strength(-1F, 3600000F).sound(s).noLootTable();
    }

    static BlockBehaviour.Properties soft(MapColor c, SoundType s, float h) {
        return Block.Properties.of().mapColor(c).strength(h, 6F).sound(s);
    }

    // --- shell and surfaces (unbreakable) ------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> WALL = reg("meg_wall", () -> new Block(hard(MapColor.COLOR_GRAY, SoundType.METAL)));
    public static final DeferredHolder<Block, Block> PANEL = reg("meg_panel", () -> new Block(hard(MapColor.SNOW, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> PANEL_WOOD = reg("meg_panel_wood", () -> new Block(hard(MapColor.COLOR_BROWN, SoundType.WOOD)));
    public static final DeferredHolder<Block, Block> FLOOR = reg("meg_floor", () -> new Block(hard(MapColor.COLOR_BLACK, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> FLOOR_WOOD = reg("meg_floor_wood", () -> new Block(hard(MapColor.WOOD, SoundType.WOOD)));
    public static final DeferredHolder<Block, Block> FLOOR_TILE = reg("meg_floor_tile", () -> new Block(hard(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> RUG = reg("meg_rug", () -> new Block(hard(MapColor.SAND, SoundType.WOOL)));
    public static final DeferredHolder<Block, Block> CEILING = reg("meg_ceiling", () -> new Block(hard(MapColor.SNOW, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> LIGHT = reg("meg_light", () -> new Block(hard(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15)));
    public static final DeferredHolder<Block, Block> LIGHT_WARM = reg("meg_light_warm", () -> new Block(hard(MapColor.SAND, SoundType.GLASS).lightLevel(s -> 15)));
    public static final DeferredHolder<Block, Block> GLASS = reg("meg_glass", () -> new net.minecraft.world.level.block.TransparentBlock(hard(MapColor.NONE, SoundType.GLASS)
            .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredHolder<Block, Block> SURROUND = reg("meg_fireplace_surround", () -> new Block(hard(MapColor.COLOR_BLACK, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> LIVING_WALL = reg("meg_living_wall", () -> new Block(hard(MapColor.PLANT, SoundType.AZALEA_LEAVES)));
    public static final DeferredHolder<Block, Block> SCANNER = reg("meg_scanner", () -> new Shaped(hard(MapColor.COLOR_BLACK, SoundType.METAL).lightLevel(s -> 8).noOcclusion(),
            Block.box(5, 0, 5, 11, 16, 11)));
    public static final DeferredHolder<Block, Block> RIM = reg("meg_stone_rim", () -> new Shaped(hard(MapColor.SAND, SoundType.STONE), Block.box(0, 0, 0, 16, 8, 16)));

    // --- security ------------------------------------------------------------------------------------------------
    public static final IntegerProperty STATUS = IntegerProperty.create("status", 0, 2);
    public static final DeferredHolder<Block, Block> DOOR = reg("meg_door", () -> new DoorBlock(BlockSetType.IRON, hard(MapColor.NONE, SoundType.METAL).noOcclusion()) {
    });
    public static final DeferredHolder<Block, Block> READER = reg("meg_reader", () -> new Reader(hard(MapColor.COLOR_BLACK, SoundType.METAL).noOcclusion()
            .lightLevel(s -> 4)));
    public static final DeferredHolder<Block, Block> CAMERA = reg("meg_camera", () -> new Shaped(hard(MapColor.SNOW, SoundType.METAL).noOcclusion(),
            Block.box(5, 6, 4, 11, 13, 16)));
    public static final DeferredHolder<Block, Block> LOGO = reg("meg_logo", () -> new Shaped(hard(MapColor.COLOR_BLUE, SoundType.METAL).noOcclusion().lightLevel(s -> 6),
            Block.box(0, 2, 15, 16, 14, 16)));
    public static final IntegerProperty PART6 = IntegerProperty.create("part", 0, 5);
    public static final DeferredHolder<Block, Block> ELEVATOR_DOOR = reg("meg_elevator_door", () -> new Parted6(hard(MapColor.METAL, SoundType.METAL)));
    public static final DeferredHolder<Block, Block> ELEVATOR_PANEL = reg("meg_elevator_panel", () -> new ElevatorPanel(hard(MapColor.METAL, SoundType.METAL)
            .noOcclusion().lightLevel(s -> 5)));

    // --- reception, lounge -----------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> COUNTER = reg("meg_reception_counter", () -> new Shaped(soft(MapColor.SNOW, SoundType.WOOD, 2F),
            Shapes.or(Block.box(0, 0, 2, 16, 14, 16), Block.box(0, 14, 0, 16, 16, 16))));
    public static final DeferredHolder<Block, Block> SPOUT = reg("meg_water_spout", () -> new Spout(hard(MapColor.METAL, SoundType.METAL).noOcclusion()));
    public static final IntegerProperty PART3 = IntegerProperty.create("part", 0, 2);
    public static final DeferredHolder<Block, Block> FIREPLACE = reg("meg_fireplace", () -> new Fireplace(hard(MapColor.COLOR_BLACK, SoundType.STONE)
            .noOcclusion().lightLevel(s -> 13)));
    public static final DeferredHolder<Block, Block> DOG_BED = reg("meg_dog_bed", () -> new Shaped(soft(MapColor.COLOR_GRAY, SoundType.WOOL, 0.8F).noOcclusion(),
            Block.box(1, 0, 1, 15, 5, 15)));
    public static final DeferredHolder<Block, Block> FLOOR_LAMP = reg("meg_floor_lamp", () -> new Shaped(soft(MapColor.SNOW, SoundType.METAL, 1F).noOcclusion()
            .lightLevel(s -> 12), Shapes.or(Block.box(5, 0, 5, 11, 1, 11), Block.box(7, 1, 7, 9, 12, 9), Block.box(4, 11, 4, 12, 16, 12))));
    public static final DeferredHolder<Block, Block> PLANTER = reg("meg_planter", () -> new Shaped(soft(MapColor.PLANT, SoundType.AZALEA, 1F).noOcclusion(),
            Block.box(3, 0, 3, 13, 16, 13)));
    public static final DeferredHolder<Block, Block> PENDANT = reg("meg_pendant_lamp", () -> new Shaped(soft(MapColor.GOLD, SoundType.METAL, 1F).noOcclusion()
            .lightLevel(s -> 14), Shapes.or(Block.box(4, 2, 4, 12, 8, 12), Block.box(7.5, 8, 7.5, 8.5, 16, 8.5))));

    // --- kitchen, conference -----------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> COFFEE = reg("meg_coffee_machine", () -> new Coffee(soft(MapColor.METAL, SoundType.METAL, 2F).noOcclusion()));
    public static final DeferredHolder<Block, Block> CONF_TABLE = reg("meg_conference_table", () -> new Parted3(soft(MapColor.COLOR_BROWN, SoundType.WOOD, 2F)
            .noOcclusion(), Block.box(0, 0, 0, 16, 14, 16)));
    public static final DeferredHolder<Block, Block> CHAIR = reg("meg_chair", () -> new Shaped(soft(MapColor.COLOR_BLACK, SoundType.WOOL, 1F).noOcclusion(),
            Shapes.or(Block.box(3, 0, 3, 13, 8, 13), Block.box(3, 8, 11, 13, 18, 13))));
    public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 11);
    public static final DeferredHolder<Block, Block> MAP_WALL = reg("meg_map_wall", () -> new Tiled(hard(MapColor.SAND, SoundType.WOOD).noOcclusion(),
            Block.box(0, 0, 15, 16, 16, 16)));
    public static final IntegerProperty IDX = IntegerProperty.create("artifact", 0, 10);
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final DeferredHolder<Block, Block> VITRINE = reg("meg_vitrine", () -> new Vitrine(hard(MapColor.SNOW, SoundType.GLASS).noOcclusion().lightLevel(s -> 5)));
    public static final DeferredHolder<Block, Block> CHECKLIST = reg("meg_checklist", () -> new Checklist(hard(MapColor.SNOW, SoundType.WOOD).noOcclusion()));

    // --- rest wing, offices ----------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> SLEEP_POD = reg("meg_sleep_pod", () -> new Bed(DyeColor.WHITE, soft(MapColor.SNOW, SoundType.METAL, 1F)
            .noOcclusion().lightLevel(s -> s.getValue(BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD ? 6 : 0)));
    public static final DeferredHolder<Block, Block> EXEC_BED = reg("meg_executive_bed", () -> new Bed(DyeColor.GRAY, soft(MapColor.COLOR_BROWN, SoundType.WOOD, 1F)
            .noOcclusion()));
    public static final DeferredHolder<Block, Block> SHOWER = reg("meg_rain_shower", () -> new Shower(hard(MapColor.METAL, SoundType.METAL).noOcclusion()));
    public static final DeferredHolder<Block, Block> BOOKSHELF = reg("meg_bookshelf", () -> new Block(soft(MapColor.COLOR_BROWN, SoundType.WOOD, 1.5F)));
    public static final DeferredHolder<Block, Block> BENCH = reg("meg_slat_bench", () -> new Shaped(soft(MapColor.WOOD, SoundType.WOOD, 1F).noOcclusion(),
            Block.box(0, 0, 3, 16, 7, 13)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VitrineEntity>> VITRINE_BE = ModBlocks.BLOCK_ENTITIES.register("meg_vitrine",
            () -> BlockEntityType.Builder.of(VitrineEntity::new, VITRINE.get()).build(null));
    // =================================================================================================================

    /** Rotates a shape given for facing north (front toward -z) to the other directions. */
    static VoxelShape rot(VoxelShape north, Direction d) {
        VoxelShape[] out = {Shapes.empty()};
        int turns = switch (d) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        north.forAllBoxes((x0, y0, z0, x1, y1, z1) -> {
            double ax0 = x0;
            double az0 = z0;
            double ax1 = x1;
            double az1 = z1;
            for (int t = 0; t < turns; t++) {
                double nx0 = 1 - az1;
                double nx1 = 1 - az0;
                double nz0 = ax0;
                double nz1 = ax1;
                ax0 = nx0;
                ax1 = nx1;
                az0 = nz0;
                az1 = nz1;
            }
            out[0] = Shapes.or(out[0], Shapes.box(ax0, y0, az0, ax1, y1, az1));
        });
        return out[0];
    }

    /** A furniture piece that faces a direction (the model's front looks north). */
    public static class Shaped extends HorizontalDirectionalBlock {
        private final VoxelShape[] shapes = new VoxelShape[4];

        @Override
        protected com.mojang.serialization.MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return null; // not used at runtime (no datagen)
        }

        public Shaped(Properties p, VoxelShape north) {
            super(p);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                shapes[d.get2DDataValue()] = rot(north, d);
            }
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes[s.getValue(FACING).get2DDataValue()];
        }
    }

    /** A piece of a larger whole: elevator doors (6 parts), the conference table (3), the map wall (12 tiles). */
    public static class Parted6 extends Shaped {
        public Parted6(Properties p) {
            super(p, Shapes.block());
            registerDefaultState(defaultBlockState().setValue(PART6, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART6);
        }
    }

    public static class Parted3 extends Shaped {
        public Parted3(Properties p, VoxelShape north) {
            super(p, north);
            registerDefaultState(defaultBlockState().setValue(PART3, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART3);
        }
    }

    public static class Tiled extends Shaped {
        public Tiled(Properties p, VoxelShape north) {
            super(p, north);
            registerDefaultState(defaultBlockState().setValue(TILE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(TILE);
        }
    }

    /** The card reader beside a glass door: a blue light, green when it opens, red when it refuses. */
    public static class Reader extends Shaped {
        public Reader(Properties p) {
            super(p, Block.box(5, 3, 14, 11, 13, 16));
            registerDefaultState(defaultBlockState().setValue(STATUS, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(STATUS);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                MegEvents.swipe(sp, (ServerLevel) level, pos, s);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (s.getValue(STATUS) != 0) {
                level.setBlock(pos, s.setValue(STATUS, 0), 3);
            }
            MegEvents.closeDoorsNear(level, pos);
        }
    }

    /** The call panel of the base's elevator: down into the Office Rooms. */
    public static class ElevatorPanel extends Shaped {
        public ElevatorPanel(Properties p) {
            super(p, Block.box(5, 3, 15, 11, 13, 16));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                MegEvents.rideDown(sp);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** A steel lip in the living wall; water runs from it into the basin below. */
    public static class Spout extends Shaped {
        public Spout(Properties p) {
            super(p, Block.box(5, 9, 11, 11, 12, 16));
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            Direction f = s.getValue(FACING);
            double x = pos.getX() + 0.5 + f.getStepX() * 0.3;
            double z = pos.getZ() + 0.5 + f.getStepZ() * 0.3;
            for (int i = 0; i < 3; i++) {
                level.addParticle(ParticleTypes.FALLING_WATER, x + (r.nextDouble() - 0.5) * 0.3, pos.getY() + 0.55, z + (r.nextDouble() - 0.5) * 0.3, 0, 0, 0);
            }
            if (r.nextInt(5) == 0) {
                level.playLocalSound(x, pos.getY(), z, MegSounds.FOUNTAIN.get(), SoundSource.BLOCKS, 0.35F, 0.9F + r.nextFloat() * 0.2F, false);
            }
        }
    }

    /** A long, low gas fire behind glass: three parts wide, flames along the whole width. */
    public static class Fireplace extends Shaped {
        public Fireplace(Properties p) {
            super(p, Block.box(0, 0, 4, 16, 16, 16));
            registerDefaultState(defaultBlockState().setValue(PART3, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(PART3);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            Direction f = s.getValue(FACING);
            double cx = pos.getX() + 0.5 - f.getStepX() * 0.1;
            double cz = pos.getZ() + 0.5 - f.getStepZ() * 0.1;
            for (int i = 0; i < 2; i++) {
                double t = r.nextDouble() - 0.5;
                double x = cx + (f.getAxis() == Direction.Axis.Z ? t : 0);
                double z = cz + (f.getAxis() == Direction.Axis.X ? t : 0);
                level.addParticle(r.nextInt(3) == 0 ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, x, pos.getY() + 0.25, z, 0, 0.01, 0);
            }
            if (s.getValue(PART3) == 1 && r.nextInt(3) == 0) {
                level.playLocalSound(cx, pos.getY() + 0.3, cz, MegSounds.FIRE.get(), SoundSource.BLOCKS, 0.5F, 0.9F + r.nextFloat() * 0.2F, false);
            }
        }
    }

    /** The espresso machine: something fresh for each person once a day. */
    public static class Coffee extends Shaped {
        public Coffee(Properties p) {
            super(p, Block.box(3, 0, 4, 13, 12, 14));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                MegEvents.coffee(sp, (ServerLevel) level, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** A glass case for one of the ten artifacts: it lights up with a replica once the artifact has been found. */
    public static class Vitrine extends Shaped implements EntityBlock {
        public Vitrine(Properties p) {
            super(p, Shapes.or(Block.box(2, 0, 2, 14, 9, 14), Block.box(3, 9, 3, 13, 16, 13)));
            registerDefaultState(defaultBlockState().setValue(IDX, 0).setValue(FILLED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(IDX, FILLED);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return new VitrineEntity(pos, s);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                MegEvents.describeVitrine(player, s);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class VitrineEntity extends BlockEntity {
        public VitrineEntity(BlockPos pos, BlockState s) {
            super(VITRINE_BE.get(), pos, s);
        }
    }

    /** The whiteboard in the conference room: which places are still missing. */
    public static class Checklist extends Shaped {
        public Checklist(Properties p) {
            super(p, Block.box(0, 1, 14, 16, 15, 16));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                MegEvents.checklist(sp);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** A rain shower in the ceiling of the spa: standing under it washes off what ails you. */
    public static class Shower extends Block {
        private static final VoxelShape SHAPE = Block.box(3, 14, 3, 13, 16, 13);

        public Shower(Properties p) {
            super(p);
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPE;
        }

        @Override
        public void onPlace(BlockState s, Level level, BlockPos pos, BlockState old, boolean moving) {
            level.scheduleTick(pos, this, 10);
        }

        @Override
        public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            AABB box = new AABB(pos.getX() - 0.2, pos.getY() - 4, pos.getZ() - 0.2, pos.getX() + 1.2, pos.getY(), pos.getZ() + 1.2);
            for (Player p : level.getEntitiesOfClass(Player.class, box)) {
                for (MobEffectInstance e : java.util.List.copyOf(p.getActiveEffects())) {
                    if (e.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
                        p.removeEffect(e.getEffect());
                    }
                }
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false, true));
                p.clearFire();
                if (r.nextInt(3) == 0) {
                    level.playSound(null, pos, MegSounds.SHOWER.get(), SoundSource.BLOCKS, 0.6F, 1F);
                }
            }
            level.scheduleTick(pos, this, 10);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            for (int i = 0; i < 6; i++) {
                level.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + 0.25 + r.nextDouble() * 0.5, pos.getY() + 0.8,
                        pos.getZ() + 0.25 + r.nextDouble() * 0.5, 0, 0, 0);
            }
        }
    }

    /** Sleep pod and executive bed: own models instead of the vanilla bed renderer. */
    public static class Bed extends BedBlock {
        public Bed(DyeColor c, Properties p) {
            super(c, p);
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
            return null;                                                    // no vanilla bed renderer
        }
    }
}
