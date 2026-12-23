package de.officerooms.megastructure;

import de.officerooms.block.ModBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 0.51.0: the blocks of the Deep End (Level 37.1) and the mapping of its plan parts to block states. */
public final class DeepBlocks {

    private DeepBlocks() {
    }

    public static void init() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static Block.Properties tile(MapColor c) {
        return Block.Properties.of().mapColor(c).strength(1.5F, 6F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    public static final DeferredHolder<Block, Block> TILE_WHITE = reg("deep_tile", () -> new Block(tile(MapColor.QUARTZ)));
    public static final DeferredHolder<Block, Block> TILE_BLUE = reg("deep_tile_blue", () -> new Block(tile(MapColor.COLOR_BLUE)));
    public static final DeferredHolder<Block, Block> TILE_YELLOW = reg("deep_tile_yellowed", () -> new Block(tile(MapColor.SAND)));
    public static final DeferredHolder<Block, Block> TILE_GRAY = reg("deep_tile_grey", () -> new Block(tile(MapColor.COLOR_LIGHT_GRAY)));
    public static final DeferredHolder<Block, Block> TILE_CRACKED = reg("deep_tile_cracked", () -> new Block(tile(MapColor.QUARTZ)));
    public static final DeferredHolder<Block, Block> TILE_BROKEN = reg("deep_tile_broken", () -> new Block(tile(MapColor.STONE)));
    public static final DeferredHolder<Block, Block> CONCRETE = reg("deep_concrete", () -> new Block(tile(MapColor.STONE)));
    /** An opening in the wall with a pale, cold glow behind it. */
    public static final DeferredHolder<Block, Block> LAMP = reg("deep_wall_light", () -> new Block(tile(MapColor.COLOR_CYAN).lightLevel(s -> 8)
            .emissiveRendering((s, l, p) -> true)) {
        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(30) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                        SoundSource.AMBIENT, 0.5F, 0.6F + r.nextFloat() * 0.3F, false);
            }
        }
    });
    /** A cold strip of light in the ceiling of the channels. */
    public static final DeferredHolder<Block, Block> STRIP = reg("deep_ceiling_strip", () -> new Block(tile(MapColor.COLOR_CYAN).lightLevel(s -> 5)
            .emissiveRendering((s, l, p) -> true)) {
        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(60) == 0) {
                level.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + r.nextDouble(), pos.getY() - 0.05, pos.getZ() + r.nextDouble(), 0, 0, 0);
            }
        }
    });
    public static final DeferredHolder<Block, Block> STAIRS = reg("deep_tile_stairs", () -> new StairBlock(TILE_GRAY.get().defaultBlockState(),
            tile(MapColor.COLOR_LIGHT_GRAY)));
    public static final DeferredHolder<Block, Block> VAULT_LAMP = reg("deep_filter_lamp", () -> new Block(Block.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN)
            .strength(1.5F).sound(SoundType.GLASS).lightLevel(s -> 11)));

    private static BlockState[] states;

    /** Block state per plan part (lazily, the registry must be complete). */
    public static BlockState[] states() {
        BlockState[] ps = states;
        if (ps == null) {
            ps = new BlockState[DeepEnd.Part.values().length];
            Direction[] dirs = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};
            for (DeepEnd.Part p : DeepEnd.Part.values()) {
                ps[p.ordinal()] = switch (p) {
                    case AIR, OFFICE -> Blocks.AIR.defaultBlockState();
                    case WATER -> Blocks.WATER.defaultBlockState();
                    case TILE_WHITE -> TILE_WHITE.get().defaultBlockState();
                    case TILE_BLUE -> TILE_BLUE.get().defaultBlockState();
                    case TILE_YELLOW -> TILE_YELLOW.get().defaultBlockState();
                    case TILE_GRAY -> TILE_GRAY.get().defaultBlockState();
                    case TILE_CRACKED -> TILE_CRACKED.get().defaultBlockState();
                    case TILE_BROKEN -> TILE_BROKEN.get().defaultBlockState();
                    case CONCRETE, VAULT_WALL -> CONCRETE.get().defaultBlockState();
                    case LAMP -> LAMP.get().defaultBlockState();
                    case STRIP -> STRIP.get().defaultBlockState();
                    case VAULT_LAMP -> VAULT_LAMP.get().defaultBlockState();
                    case REBAR -> Blocks.IRON_BARS.defaultBlockState();
                    case REBAR_WET -> Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.WATERLOGGED, true);
                    case PLANK -> Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, false);
                    case LADDER_E, LADDER_S, LADDER_W, LADDER_N -> PoolBlocks.LADDER.get().defaultBlockState()
                            .setValue(de.officerooms.block.DecorBlock.FACING, dirs[p.ordinal() - DeepEnd.Part.LADDER_E.ordinal()]);
                    case STEP_E, STEP_S, STEP_W, STEP_N -> STAIRS.get().defaultBlockState()
                            .setValue(StairBlock.FACING, dirs[p.ordinal() - DeepEnd.Part.STEP_E.ordinal()])
                            .setValue(BlockStateProperties.WATERLOGGED, false);
                };
            }
            states = ps;
        }
        return ps;
    }
}
