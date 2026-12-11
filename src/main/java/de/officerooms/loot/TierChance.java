package de.officerooms.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.officerooms.core.OfficeRoomsConfig;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * Loot-Bedingung {@code office_rooms:tier_chance}: Ein Pool (eine Qualitätsstufe) wird mit der Chance
 * gewürfelt, die in {@code office_rooms-common.toml} unter {@code [loot]} für Raumtyp und Stufe
 * eingetragen ist. Damit stehen alle Loot-Wahrscheinlichkeiten zentral an einer Stelle.
 */
public record TierChance(String room, String tier) implements LootItemCondition {

    public static final MapCodec<TierChance> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("room").forGetter(TierChance::room),
            Codec.STRING.fieldOf("tier").forGetter(TierChance::tier)).apply(i, TierChance::new));

    @Override
    public LootItemConditionType getType() {
        return ModLoot.TIER_CHANCE.get();
    }

    @Override
    public boolean test(LootContext ctx) {
        return ctx.getRandom().nextDouble() < OfficeRoomsConfig.lootChance(room, tier);
    }
}
