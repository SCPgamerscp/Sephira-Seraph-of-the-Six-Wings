package com.sephira.boss.recipe;

import com.sephira.boss.registry.ModItems;
import com.sephira.boss.registry.ModPotions;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;

/**
 * 醸造台レシピ登録クラス：
 * 1. 熾天の守護ポーション（99%乗算軽減＋回復力5倍×Lv）：
 *    - 奇妙なポーション + 熾天の金鉄触媒 → 熾天の守護ポーション I
 *    - Lv1 → Lv2 → Lv3（グロウストーンダスト または 熾天の金鉄触媒 で最大Lv3）
 *    - 各レベル + レッドストーン → 延長版（8分）
 * 2. 熾天の剛力ポーション（攻撃力5倍×Lv・近接/弓矢/魔法すべて対応）：
 *    - 水入り瓶（または力のポーション） + 熾天の金鉄触媒 → 熾天の剛力ポーション I
 *    - Lv1 → Lv2 → Lv3（グロウストーンダスト または 熾天の金鉄触媒 で最大Lv3）
 *    - 各レベル + レッドストーン → 延長版（8分）
 */
public final class SephiraBrewingRecipes {
    private SephiraBrewingRecipes() {}

    public static void register() {
        Item catalyst = ModItems.SERAPHIM_ALLOY_CATALYST.get();

        // --- 熾天の守護ポーション (99%乗算軽減 + 回復力5倍×Lv) ---
        addPotionMix(Potions.AWKWARD, catalyst, ModPotions.SERAPHIC_AEGIS_I.get());
        for (Item upgrader : new Item[]{Items.GLOWSTONE_DUST, catalyst}) {
            addPotionMix(ModPotions.SERAPHIC_AEGIS_I.get(), upgrader, ModPotions.SERAPHIC_AEGIS_II.get());
            addPotionMix(ModPotions.SERAPHIC_AEGIS_I_LONG.get(), upgrader, ModPotions.SERAPHIC_AEGIS_II.get());
            addPotionMix(ModPotions.SERAPHIC_AEGIS_II.get(), upgrader, ModPotions.SERAPHIC_AEGIS_III.get());
            addPotionMix(ModPotions.SERAPHIC_AEGIS_II_LONG.get(), upgrader, ModPotions.SERAPHIC_AEGIS_III.get());
        }
        addPotionMix(ModPotions.SERAPHIC_AEGIS_I.get(), Items.REDSTONE, ModPotions.SERAPHIC_AEGIS_I_LONG.get());
        addPotionMix(ModPotions.SERAPHIC_AEGIS_II.get(), Items.REDSTONE, ModPotions.SERAPHIC_AEGIS_II_LONG.get());
        addPotionMix(ModPotions.SERAPHIC_AEGIS_III.get(), Items.REDSTONE, ModPotions.SERAPHIC_AEGIS_III_LONG.get());

        // --- 熾天の剛力ポーション (攻撃力5倍×Lv・近接/弓矢/魔法対応) ---
        addPotionMix(Potions.WATER, catalyst, ModPotions.SERAPHIC_MIGHT_I.get());
        addPotionMix(Potions.STRENGTH, catalyst, ModPotions.SERAPHIC_MIGHT_I.get());
        addPotionMix(Potions.LONG_STRENGTH, catalyst, ModPotions.SERAPHIC_MIGHT_I.get());
        addPotionMix(Potions.STRONG_STRENGTH, catalyst, ModPotions.SERAPHIC_MIGHT_I.get());
        for (Item upgrader : new Item[]{Items.GLOWSTONE_DUST, catalyst}) {
            addPotionMix(ModPotions.SERAPHIC_MIGHT_I.get(), upgrader, ModPotions.SERAPHIC_MIGHT_II.get());
            addPotionMix(ModPotions.SERAPHIC_MIGHT_I_LONG.get(), upgrader, ModPotions.SERAPHIC_MIGHT_II.get());
            addPotionMix(ModPotions.SERAPHIC_MIGHT_II.get(), upgrader, ModPotions.SERAPHIC_MIGHT_III.get());
            addPotionMix(ModPotions.SERAPHIC_MIGHT_II_LONG.get(), upgrader, ModPotions.SERAPHIC_MIGHT_III.get());
        }
        addPotionMix(ModPotions.SERAPHIC_MIGHT_I.get(), Items.REDSTONE, ModPotions.SERAPHIC_MIGHT_I_LONG.get());
        addPotionMix(ModPotions.SERAPHIC_MIGHT_II.get(), Items.REDSTONE, ModPotions.SERAPHIC_MIGHT_II_LONG.get());
        addPotionMix(ModPotions.SERAPHIC_MIGHT_III.get(), Items.REDSTONE, ModPotions.SERAPHIC_MIGHT_III_LONG.get());
    }

    private static void addPotionMix(Potion inputPotion, Item ingredient, Potion outputPotion) {
        BrewingRecipeRegistry.addRecipe(new PotionUpgradeRecipe(inputPotion, ingredient, outputPotion));
    }

    private static final class PotionUpgradeRecipe implements IBrewingRecipe {
        private final Potion inputPotion;
        private final Item ingredient;
        private final Potion outputPotion;

        private PotionUpgradeRecipe(Potion inputPotion, Item ingredient, Potion outputPotion) {
            this.inputPotion = inputPotion;
            this.ingredient = ingredient;
            this.outputPotion = outputPotion;
        }

        private static boolean isPotionBottle(ItemStack stack) {
            return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
        }

        @Override
        public boolean isInput(ItemStack input) {
            return isPotionBottle(input) && PotionUtils.getPotion(input) == this.inputPotion;
        }

        @Override
        public boolean isIngredient(ItemStack ingredientStack) {
            return ingredientStack.is(this.ingredient);
        }

        @Override
        public ItemStack getOutput(ItemStack input, ItemStack ingredientStack) {
            if (!isInput(input) || !isIngredient(ingredientStack)) {
                return ItemStack.EMPTY;
            }
            ItemStack result = new ItemStack(input.getItem());
            PotionUtils.setPotion(result, this.outputPotion);
            return result;
        }
    }
}
