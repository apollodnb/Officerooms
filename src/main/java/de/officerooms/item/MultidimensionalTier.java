package de.officerooms.item;

import de.officerooms.core.OfficeRoomsIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * Werkzeugstufe „Multidimensional“: etwa 20 % über Netherite.
 *
 * <pre>
 *              Netherite   Multidimensional
 * Haltbarkeit   2031        2437
 * Abbautempo    9,0         10,8
 * Schadensbonus 4,0         4,6
 * Verzauberbar  15          18
 * </pre>
 *
 * Abbaustufe 4 (wie Netherite) und im Forge-Stufenregister oberhalb von Netherite einsortiert.
 * Reparatur im Amboss mit Glitched Ingots.
 */
public final class MultidimensionalTier {

    public static final net.neoforged.neoforge.common.SimpleTier TIER = new net.neoforged.neoforge.common.SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL,
            2437, 10.8F, 4.6F, 18, () -> Ingredient.of(ModItems.GLITCHED_INGOT.get()));

    private MultidimensionalTier() {
    }

    public static void register() {
        // 1.21.1: tiers are ordered by their incorrect-block tags, nothing to register
    }
}
