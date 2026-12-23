package de.officerooms.megastructure;

import de.officerooms.block.DecorBlock;
import de.officerooms.room.OfficePlanner;
import de.officerooms.dimension.OfficeRoomsDimension;
import de.officerooms.worldgen.OfficeChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * 0.56.0: the shop window dummies of the mall. They are blocks and never leave their place, but now and then one near a
 * player turns its face to him. Only while no player can see it.
 */
public final class MannequinEvents {

    private MannequinEvents() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(MannequinEvents::onPlayerTick);
    }

    private static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.level().getGameTime() % 30 != 11
                || p.level().dimension() != OfficeRoomsDimension.LEVEL_KEY || p.isSpectator()) {
            return;
        }
        ServerLevel level = p.serverLevel();
        if (!(level.getChunkSource().getGenerator() instanceof OfficeChunkGenerator gen)) {
            return;
        }
        OfficePlanner pl = gen.sampler(level.getChunkSource().randomState(), level).planner();
        Mall.Site s = pl.mall.at(p.getBlockX(), p.getBlockY(), p.getBlockZ());
        if (s == null || !s.isGrand) {
            return;
        }
        int bx = s.rx * pl.regionBlocks, bz = s.rz * pl.regionBlocks;
        turn(level, p, s, bx, bz, s.grand().mannequins);
        turn(level, p, s, bx, bz, s.grand().shopDummies);
    }

    private static void turn(ServerLevel level, ServerPlayer p, Mall.Site s, int bx, int bz, java.util.Collection<int[]> dummies) {
        for (int[] m : dummies) {
            double dx = bx + m[0] + 0.5 - p.getX(), dz = bz + m[2] + 0.5 - p.getZ();
            if (dx * dx + dz * dz > 18 * 18 || Math.abs(s.yBase + m[1] - p.getY()) > 6 || level.random.nextInt(3) != 0) {
                continue;
            }
            BlockPos pos = new BlockPos(bx + m[0], s.yBase + m[1], bz + m[2]);
            BlockState lo = level.getBlockState(pos);
            if (!lo.is(GalleriaBlocks.MANNEQUIN.get())) {
                continue;
            }
            Direction to = Direction.getNearest(-dx, 0, -dz);
            if (to.getAxis().isVertical() || lo.getValue(DecorBlock.FACING) == to || seen(level, pos)) {
                continue;
            }
            BlockState hi = level.getBlockState(pos.above());
            level.setBlock(pos, lo.setValue(DecorBlock.FACING, to), 2);
            if (hi.is(GalleriaBlocks.MANNEQUIN.get())) {
                level.setBlock(pos.above(), hi.setValue(DecorBlock.FACING, to), 2);
            }
        }
    }

    /** Whether any player has the dummy in front of him with nothing solid in between. */
    private static boolean seen(ServerLevel level, BlockPos pos) {
        Vec3 c = Vec3.atCenterOf(pos).add(0, 0.6, 0);
        for (ServerPlayer q : level.players()) {
            Vec3 v = c.subtract(q.getEyePosition());
            double d = v.length();
            if (d > 64) {
                continue;
            }
            if (d < 2 || v.scale(1 / d).dot(q.getViewVector(1F)) > 0.25) {
                HitResult h = level.clip(new ClipContext(q.getEyePosition(), c, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, q));
                if (h.getType() == HitResult.Type.MISS || h.getLocation().distanceToSqr(c) < 1.5) {
                    return true;
                }
            }
        }
        return false;
    }
}
