package de.officerooms.block;

import de.officerooms.research.ResearchMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 0.12.0: exchanges Research Files for permanent upgrades (see {@link ResearchMenu}). */
public class ResearchTableBlock extends DecorBlock {

    public ResearchTableBlock(Properties props, VoxelShape shape) {
        super(props, shape);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack heldStack, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (level.isClientSide) {
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        player.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ResearchMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                Component.translatable("container.office_rooms.research_table")));
        return net.minecraft.world.ItemInteractionResult.CONSUME;
    }
}
