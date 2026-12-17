package de.officerooms.world;

import de.officerooms.core.OfficeRoomsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

/**
 * 0.47.1: there is no Peaceful in the Office Rooms. On Peaceful every monster despawns and nothing can hurt you, which
 * turns the mod into an empty building. While a player is in one of the mod's dimensions and the difficulty is
 * Peaceful, it is raised to the configured minimum (Easy by default) and everyone is told. Can be switched off in the
 * config ({@code [general] allowPeaceful}).
 */
public final class NoPeace {

    private NoPeace() {
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(NoPeace::onTick);
    }

    private static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 40 != 0 || OfficeRoomsConfig.ALLOW_PEACEFUL.get() || server.getWorldData().getDifficulty() != Difficulty.PEACEFUL) {
            return;
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level().dimension().location().getNamespace().equals("office_rooms")) {
                Difficulty to = OfficeRoomsConfig.PEACEFUL_REPLACEMENT.get();
                server.setDifficulty(to, true);
                server.getPlayerList().broadcastSystemMessage(Component.literal("The Office Rooms do not know peace. Difficulty set to "
                        + to.getDisplayName().getString() + ".").withStyle(ChatFormatting.DARK_RED), false);
                return;
            }
        }
    }
}
