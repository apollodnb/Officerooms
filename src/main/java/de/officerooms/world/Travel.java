package de.officerooms.world;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;

/**
 * 0.57.0: walk-in portals. A block notices a player ("entity inside") while the server is still working on that
 * player's movement packet; when the packet is finished, the server sets the position from the packet once more. A
 * teleport in between therefore ended at the new level but at the OLD coordinates, often high up in the air. Everything
 * a player walks into goes through {@link #later}: the journey starts right after the packet.
 */
public final class Travel {

    private static final Set<UUID> PENDING = ConcurrentHashMap.newKeySet();

    private Travel() {
    }

    public static void later(ServerPlayer p, Runnable journey) {
        if (!PENDING.add(p.getUUID())) {
            return;
        }
        p.server.tell(new TickTask(p.server.getTickCount(), () -> {
            PENDING.remove(p.getUUID());
            if (p.isAlive() && !p.hasDisconnected() && !p.isPassenger()) {
                journey.run();
            }
        }));
    }
}
