package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SephiraBossMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> SEPHIRA_TAB =
            CREATIVE_TABS.register("sephira_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sephira_boss"))
                    .icon(() -> new ItemStack(ModItems.SERAPHIM_SACRED_FEATHER.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.SERAPHIM_SACRED_FEATHER.get());
                        output.accept(ModItems.GOLDEN_ALTAR_ITEM.get());
                        output.accept(ModItems.LANCE_OF_LONGINUS.get());
                        output.accept(ModItems.SEPHIRA_HALO.get());
                        output.accept(ModItems.SEPHIRA_WINGS.get());
                        output.accept(ModItems.GUF_FRAGMENT.get());
                        output.accept(ModItems.ELIXIR_OF_GUF.get());
                        output.accept(ModItems.SERAPHIM_ALLOY_CATALYST.get());
                        output.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.SERAPHIC_AEGIS_I.get()));
                        output.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.SERAPHIC_AEGIS_II.get()));
                        output.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.SERAPHIC_AEGIS_III.get()));
                        output.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.SERAPHIC_MIGHT_I.get()));
                        output.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.SERAPHIC_MIGHT_II.get()));
                        output.accept(PotionUtils.setPotion(new ItemStack(Items.POTION), ModPotions.SERAPHIC_MIGHT_III.get()));
                        output.accept(ModItems.SEPHIRA_SPAWN_EGG.get());
                    })
                    .build());
}
