package de.officerooms.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.49.0: escalators (grooved metal steps, glass balustrade with a handrail) for the new ways between storeys. Own designs, gen_0490.py. */
public final class Vertical {

    private Vertical() {
    }

    public static void init() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static BlockBehaviour.Properties metal() {
        return Block.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(2F, 6F).sound(SoundType.METAL);
    }

    public static final DeferredHolder<Block, Block> ESC_PLATE = reg("escalator_plate", () -> new Block(metal()));
    public static final DeferredHolder<Block, Block> ESC_STEP = reg("escalator_step", () -> new StairBlock(ESC_PLATE.get().defaultBlockState(), metal()));
    public static final DeferredHolder<Block, Block> BALUSTRADE = reg("escalator_balustrade", () -> new Balustrade(Block.Properties.of()
            .mapColor(MapColor.NONE).strength(1F, 6F).sound(SoundType.GLASS).noOcclusion()
            .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));

    /** A glass panel standing along an axis, with a black handrail on top. */
    public static final class Balustrade extends Block {
        private static final VoxelShape X = Block.box(0, 0, 7, 16, 16, 9);
        private static final VoxelShape Z = Block.box(7, 0, 0, 9, 16, 16);

        public Balustrade(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(BlockStateProperties.HORIZONTAL_AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, c.getHorizontalDirection().getClockWise().getAxis());
        }

        @Override
        public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(BlockStateProperties.HORIZONTAL_AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
            return true;
        }

        @Override
        public float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) {
            return 1F;
        }
    }
}
