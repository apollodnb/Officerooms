package de.officerooms.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.RegistryObject;

/**
 * 0.57.0: the offices in more detail (content version 15): walls that have a colour of their own on each side (so every
 * room keeps one wall colour), windows with blinds that open and close, room signs beside the doors and sector signs.
 * The furniture-like pieces are in {@link RoomDecorBlocks}. Own designs, drawn in {@code tools/gen_0570.py}.
 */
public final class OfficeDetails {

    private OfficeDetails() {
    }

    private static RegistryObject<Block> reg(String name, Supplier<Block> b) {
        RegistryObject<Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    /** Surface numbers: 0 quartz, 1 grey-blue, 2 mint, 3 pinstripe, 4 wainscot, 5 restroom tiles. {@code a} looks north or west. */
    public static final class SplitWall extends Block {
        public static final IntegerProperty A = IntegerProperty.create("a", 0, 5);
        public static final IntegerProperty B = IntegerProperty.create("b", 0, 5);
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

        public SplitWall(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(A, 1).setValue(B, 3).setValue(AXIS, Direction.Axis.Z));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(A, B, AXIS);
        }
    }

    /** Glass with a blind behind it; a click turns the slats of the whole window. */
    public static final class Blinds extends Block {
        public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

        public Blinds(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(OPEN, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(OPEN);
        }

        @Override
        public boolean skipRendering(BlockState s, BlockState next, Direction d) {
            return next.is(this) || super.skipRendering(s, next, d);
        }

        @Override
        public InteractionResult use(BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide) {
                turn(level, pos, !s.getValue(OPEN), 48);
                level.playSound(null, pos, SoundEvents.BAMBOO_WOOD_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        private int turn(Level level, BlockPos pos, boolean open, int left) {
            BlockState s = level.getBlockState(pos);
            if (left <= 0 || !s.is(this) || s.getValue(OPEN) == open) {
                return left;
            }
            level.setBlock(pos, s.setValue(OPEN, open), 2);
            left--;
            for (Direction d : Direction.values()) {
                left = turn(level, pos.relative(d), open, left);
            }
            return left;
        }
    }

    /** What is behind the door beside it, and in which sector. */
    public static final class RoomSign extends de.officerooms.megastructure.CinemaBlocks.Turned {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 11);
        public static final IntegerProperty SECTOR = IntegerProperty.create("sector", 0, 3);

        public RoomSign(Properties p) {
            super(p, 1, 4, 15, 15, 14, 16);
            registerDefaultState(defaultBlockState().setValue(KIND, 1).setValue(SECTOR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(KIND, SECTOR);
        }
    }

    public static final class SectorSign extends de.officerooms.megastructure.CinemaBlocks.Turned {
        public SectorSign(Properties p) {
            super(p, 0, 0, 15, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(RoomSign.SECTOR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RoomSign.SECTOR);
        }
    }

    public static final RegistryObject<Block> WALL_SPLIT = reg("office_wall_split", () -> new SplitWall(Block.Properties.of().mapColor(MapColor.QUARTZ)
            .strength(1.5F, 6F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> BLINDS = reg("office_glass_blinds", () -> new Blinds(Block.Properties.of().mapColor(MapColor.SNOW)
            .strength(0.6F, 6F).sound(SoundType.GLASS).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final RegistryObject<Block> ROOM_SIGN = reg("office_room_sign", () -> new RoomSign(Block.Properties.of().mapColor(MapColor.SNOW)
            .strength(0.6F).sound(SoundType.METAL).noOcclusion().noCollission()));
    public static final RegistryObject<Block> SECTOR_SIGN = reg("office_sector_sign", () -> new SectorSign(Block.Properties.of().mapColor(MapColor.SNOW)
            .strength(0.6F).sound(SoundType.METAL).noOcclusion().noCollission()));

    public static void init() {
    }

    public static BlockState split(Direction.Axis axis, int a, int b) {
        return WALL_SPLIT.get().defaultBlockState().setValue(SplitWall.AXIS, axis).setValue(SplitWall.A, a).setValue(SplitWall.B, b);
    }

    /** What the office wall {@code s} looks like seen from side {@code d}. */
    public static int surface(BlockState s, Direction d) {
        if (s.is(WALL_SPLIT.get())) {
            boolean first = d == Direction.NORTH || d == Direction.WEST;
            return s.getValue(SplitWall.AXIS) != d.getAxis() || first ? s.getValue(SplitWall.A) : s.getValue(SplitWall.B);
        }
        return s.is(Atmos.WP_GREYBLUE.get()) || s.is(Atmos.WP_GREYBLUE_STAINED.get()) ? 1 : s.is(Atmos.WP_MINT.get()) || s.is(Atmos.WP_MINT_STAINED.get()) ? 2
                : s.is(Atmos.WP_PINSTRIPE.get()) || s.is(Atmos.WP_PINSTRIPE_STAINED.get()) ? 3 : s.is(Atmos.WAINSCOT.get()) ? 4 : 0;
    }

    /** The wall {@code s} with restroom tiles on side {@code d} only; the room behind it keeps its own colour. */
    public static BlockState tiled(BlockState s, Direction d) {
        int other = surface(s, d.getOpposite());
        boolean first = d == Direction.NORTH || d == Direction.WEST;
        return split(d.getAxis(), first ? 5 : other, first ? other : 5);
    }

    public static BlockState blinds(boolean open) {
        return BLINDS.get().defaultBlockState().setValue(Blinds.OPEN, open);
    }

    /** Decor numbers from {@code Decor.SIGN} on: 16 per sector, the last one of each sector is its sector sign. */
    public static BlockState sign(int code, Direction front) {
        int sector = code >> 4 & 3, kind = code & 15;
        return kind == 15 ? SECTOR_SIGN.get().defaultBlockState().setValue(DecorBlock.FACING, front).setValue(RoomSign.SECTOR, sector)
                : ROOM_SIGN.get().defaultBlockState().setValue(DecorBlock.FACING, front).setValue(RoomSign.SECTOR, sector).setValue(RoomSign.KIND, Math.min(kind, 11));
    }
}
