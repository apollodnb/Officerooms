package de.officerooms.item;

import de.officerooms.core.OfficeRoomsIds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * 0.51.0: the key recipes take any artifacts. Key Blank: five different artifacts. Underside Key: the Key Blank and five
 * different artifacts. However many artifacts there are, you need ten in all (and the blank in between).
 */
public final class ArtifactRecipes {

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, OfficeRoomsIds.MOD_ID);
    public static final RegistryObject<RecipeSerializer<Blank>> BLANK = SERIALIZERS.register("any_key_blank",
            () -> new SimpleCraftingRecipeSerializer<>(Blank::new));
    public static final RegistryObject<RecipeSerializer<Key>> KEY = SERIALIZERS.register("any_underside_key",
            () -> new SimpleCraftingRecipeSerializer<>(Key::new));

    private ArtifactRecipes() {
    }

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }

    /** All artifacts, including the Ticket Stub (registered with the cinema items): item tag office_rooms:artifacts. */
    public static final net.minecraft.tags.TagKey<Item> ARTIFACTS = net.minecraft.tags.ItemTags.create(new ResourceLocation(OfficeRoomsIds.MOD_ID, "artifacts"));

    static boolean artifact(ItemStack s) {
        return s.is(ARTIFACTS);
    }

    /** Number of distinct artifacts if the grid holds only those plus {@code blanks} key blanks, else -1. */
    static int distinct(CraftingContainer c, int blanks) {
        Set<Item> seen = new HashSet<>();
        int b = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(UndersideItems.KEY_BLANK.get())) {
                b++;
            } else if (!artifact(s) || !seen.add(s.getItem())) {
                return -1;
            }
        }
        return b == blanks ? seen.size() : -1;
    }

    public static final class Blank extends CustomRecipe {
        public Blank(ResourceLocation id, CraftingBookCategory cat) {
            super(id, cat);
        }

        @Override
        public boolean matches(CraftingContainer c, Level l) {
            return distinct(c, 0) == 5;
        }

        @Override
        public ItemStack assemble(CraftingContainer c, RegistryAccess r) {
            return new ItemStack(UndersideItems.KEY_BLANK.get());
        }

        @Override
        public boolean canCraftInDimensions(int w, int h) {
            return w * h >= 5;
        }

        @Override
        public ItemStack getResultItem(RegistryAccess r) {
            return new ItemStack(UndersideItems.KEY_BLANK.get());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return BLANK.get();
        }
    }

    public static final class Key extends CustomRecipe {
        public Key(ResourceLocation id, CraftingBookCategory cat) {
            super(id, cat);
        }

        @Override
        public boolean matches(CraftingContainer c, Level l) {
            return distinct(c, 1) == 5;
        }

        @Override
        public ItemStack assemble(CraftingContainer c, RegistryAccess r) {
            return new ItemStack(UndersideItems.UNDERSIDE_KEY.get());
        }

        @Override
        public boolean canCraftInDimensions(int w, int h) {
            return w * h >= 6;
        }

        @Override
        public ItemStack getResultItem(RegistryAccess r) {
            return new ItemStack(UndersideItems.UNDERSIDE_KEY.get());
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return KEY.get();
        }
    }
}
