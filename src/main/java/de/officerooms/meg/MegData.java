package de.officerooms.meg;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 0.50.0: what the world remembers about the M.E.G. base: whether it is built (and in which version), who owns the
 * four corner offices, which artifacts have been found by anyone, when each person last had a coffee, and the room
 * the quartermaster is in.
 */
public class MegData extends SavedData {

    public static final int VERSION = 3;               // 0.51.0: eleventh vitrine (the Deep End), 0.52.0: twelfth (Level 11)
    public int built;
    public final UUID[] owners = new UUID[4];
    public final Set<String> found = new HashSet<>();
    public final Map<UUID, Long> coffee = new HashMap<>();
    public int traderRoom = -1;
    public long traderDay = -1;
    public UUID dog;
    public UUID trader;

    public static MegData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(MegData::new, (tag, reg) -> MegData.load(tag), null), "office_rooms_meg");
    }

    static MegData load(CompoundTag t) {
        MegData d = new MegData();
        d.built = t.getInt("Built");
        for (int i = 0; i < 4; i++) {
            if (t.hasUUID("Owner" + i)) {
                d.owners[i] = t.getUUID("Owner" + i);
            }
        }
        ListTag f = t.getList("Found", 8);
        for (int i = 0; i < f.size(); i++) {
            d.found.add(f.getString(i));
        }
        CompoundTag c = t.getCompound("Coffee");
        for (String k : c.getAllKeys()) {
            d.coffee.put(UUID.fromString(k), c.getLong(k));
        }
        d.traderRoom = t.contains("TraderRoom") ? t.getInt("TraderRoom") : -1;
        d.traderDay = t.contains("TraderDay") ? t.getLong("TraderDay") : -1;
        if (t.hasUUID("Dog")) {
            d.dog = t.getUUID("Dog");
        }
        if (t.hasUUID("Trader")) {
            d.trader = t.getUUID("Trader");
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t, net.minecraft.core.HolderLookup.Provider reg) {
        t.putInt("Built", built);
        for (int i = 0; i < 4; i++) {
            if (owners[i] != null) {
                t.putUUID("Owner" + i, owners[i]);
            }
        }
        ListTag f = new ListTag();
        for (String s : found) {
            f.add(StringTag.valueOf(s));
        }
        t.put("Found", f);
        CompoundTag c = new CompoundTag();
        coffee.forEach((k, v) -> c.putLong(k.toString(), v));
        t.put("Coffee", c);
        t.putInt("TraderRoom", traderRoom);
        t.putLong("TraderDay", traderDay);
        if (dog != null) {
            t.putUUID("Dog", dog);
        }
        if (trader != null) {
            t.putUUID("Trader", trader);
        }
        return t;
    }

    public int officeOf(UUID id) {
        for (int i = 0; i < 4; i++) {
            if (id.equals(owners[i])) {
                return i;
            }
        }
        return -1;
    }
}
