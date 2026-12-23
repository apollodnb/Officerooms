package de.officerooms.block;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 0.47.0: walls, ceilings and atmosphere of the office (content version 6): wallpapers per department zone with a
 * wainscot and stained variants, broken drop ceilings (stained tiles that drip, missing tiles with ducts, sagging
 * tiles), exposed ceilings for high rooms, acoustic panels, coffered ceilings, soffits, interior office glass (clear
 * and frosted), bare concrete, and a warm ceiling light. Own designs, drawn in {@code tools/gen_0470.py}.
 */
public final class Atmos {

    private Atmos() {
    }

    private static DeferredHolder<Block, Block> reg(String name, Supplier<Block> b) {
        DeferredHolder<Block, Block> r = ModBlocks.BLOCKS.register(name, b);
        ModBlocks.DECOR_ITEMS.add(ModBlocks.ITEMS.register(name, () -> new BlockItem(r.get(), new Item.Properties())));
        return r;
    }

    private static BlockBehaviour.Properties props(MapColor c, SoundType st) {
        return Block.Properties.of().mapColor(c).strength(1.5F, 6F).sound(st);
    }

    private static DeferredHolder<Block, Block> cube(String name, MapColor c, SoundType st) {
        return reg(name, () -> new Block(props(c, st)));
    }

    /** A water-stained ceiling tile: now and then a drop falls from it. */
    public static class Drip extends Block {
        public Drip(Properties p) {
            super(p);
        }

        @Override
        public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource rnd) {
            if (rnd.nextInt(14) == 0 && level.getBlockState(pos.below()).isAir()) {
                level.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.2 + rnd.nextDouble() * 0.6, pos.getY() - 0.05,
                        pos.getZ() + 0.2 + rnd.nextDouble() * 0.6, 0, 0, 0);
            }
        }
    }

    // --- walls -------------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> WP_GREYBLUE = cube("wallpaper_greyblue", MapColor.COLOR_LIGHT_BLUE, SoundType.STONE);
    public static final DeferredHolder<Block, Block> WP_MINT = cube("wallpaper_mint", MapColor.COLOR_LIGHT_GREEN, SoundType.STONE);
    public static final DeferredHolder<Block, Block> WP_PINSTRIPE = cube("wallpaper_pinstripe", MapColor.SAND, SoundType.STONE);
    public static final DeferredHolder<Block, Block> WP_GREYBLUE_STAINED = cube("wallpaper_greyblue_stained", MapColor.COLOR_LIGHT_BLUE, SoundType.STONE);
    public static final DeferredHolder<Block, Block> WP_MINT_STAINED = cube("wallpaper_mint_stained", MapColor.COLOR_LIGHT_GREEN, SoundType.STONE);
    public static final DeferredHolder<Block, Block> WP_PINSTRIPE_STAINED = cube("wallpaper_pinstripe_stained", MapColor.SAND, SoundType.STONE);
    public static final DeferredHolder<Block, Block> WAINSCOT = cube("office_wainscot", MapColor.WOOD, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> WALL_STAINED = cube("office_wall_stained", MapColor.QUARTZ, SoundType.STONE);
    public static final DeferredHolder<Block, Block> CONCRETE = cube("office_concrete", MapColor.COLOR_GRAY, SoundType.STONE);

    // --- ceilings ----------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> CEIL_STAINED = reg("ceiling_stained", () -> new Drip(props(MapColor.QUARTZ, SoundType.STONE)));
    public static final DeferredHolder<Block, Block> CEIL_OPEN = cube("ceiling_open", MapColor.COLOR_BLACK, SoundType.STONE);
    public static final DeferredHolder<Block, Block> CEIL_SAGGING = cube("ceiling_sagging", MapColor.QUARTZ, SoundType.STONE);
    public static final DeferredHolder<Block, Block> CEIL_EXPOSED = cube("ceiling_exposed", MapColor.COLOR_GRAY, SoundType.STONE);
    public static final DeferredHolder<Block, Block> CEIL_ACOUSTIC = cube("ceiling_acoustic", MapColor.COLOR_GRAY, SoundType.WOOL);
    public static final DeferredHolder<Block, Block> CEIL_COFFERED = cube("ceiling_coffered", MapColor.WOOD, SoundType.WOOD);
    public static final DeferredHolder<Block, Block> SOFFIT = cube("office_soffit", MapColor.QUARTZ, SoundType.STONE);

    // --- glass -------------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> GLASS = reg("office_glass", () -> new Block(props(MapColor.NONE, SoundType.GLASS)
            .strength(0.6F).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));
    public static final DeferredHolder<Block, Block> GLASS_FROSTED = reg("office_glass_frosted", () -> new Block(props(MapColor.SNOW, SoundType.GLASS)
            .strength(0.6F).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));

    // --- lights ------------------------------------------------------------------------------------------------------
    public static final DeferredHolder<Block, Block> CEILING_PANEL_WARM = ModBlocks.BLOCKS.register("ceiling_panel_warm",
            () -> new CeilingLightBlock(Block.Properties.of().mapColor(MapColor.SNOW).strength(0.3F).sound(SoundType.GLASS).noOcclusion()
                    .noCollission().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).isViewBlocking((s, l, p) -> false)
                    .lightLevel(CeilingLightBlock::lightLevel), false));

    public static void init() {
        ModBlocks.ITEMS.register("ceiling_panel_warm", () -> new BlockItem(CEILING_PANEL_WARM.get(), new Item.Properties()));
    }

    /** Whether the block is a generated office wall (quartz or one of the 0.47 wall coverings). */
    public static boolean isOfficeWall(BlockState s) {
        return s.is(net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK) || s.is(WP_GREYBLUE.get()) || s.is(WP_MINT.get()) || s.is(WP_PINSTRIPE.get())
                || s.is(WP_GREYBLUE_STAINED.get()) || s.is(WP_MINT_STAINED.get()) || s.is(WP_PINSTRIPE_STAINED.get()) || s.is(WAINSCOT.get())
                || s.is(WALL_STAINED.get()) || s.is(OfficeDetails.WALL_SPLIT.get());
    }

    /** Whether the block is a generated office ceiling tile (or one of its 0.47 variants). */
    public static boolean isOfficeCeiling(BlockState s) {
        return s.is(net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ) || s.is(CEIL_STAINED.get()) || s.is(CEIL_SAGGING.get());
    }

    /**
     * Wall block of a department zone (0 grey … 5 beige, see {@code Zones}); {@code low} = the lowest wall block
     * above the floor (the wainscot height), {@code stained} = an aged spot.
     */
    public static BlockState wall(int zone, boolean low, boolean stained) {
        return switch (zone) {
            case 1, 4 -> (stained ? WP_GREYBLUE_STAINED : WP_GREYBLUE).get().defaultBlockState();
            case 2 -> (stained ? WP_MINT_STAINED : WP_MINT).get().defaultBlockState();
            case 3 -> low ? WAINSCOT.get().defaultBlockState() : (stained ? WP_PINSTRIPE_STAINED : WP_PINSTRIPE).get().defaultBlockState();
            case 5 -> low && !stained ? WAINSCOT.get().defaultBlockState() : (stained ? WP_PINSTRIPE_STAINED : WP_PINSTRIPE).get().defaultBlockState();
            default -> stained ? WALL_STAINED.get().defaultBlockState() : net.minecraft.world.level.block.Blocks.QUARTZ_BLOCK.defaultBlockState();
        };
    }
}
