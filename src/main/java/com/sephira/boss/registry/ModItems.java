package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.item.*;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SephiraBossMod.MOD_ID);

    public static final RegistryObject<Item> SERAPHIM_SACRED_FEATHER =
            ITEMS.register("seraphim_sacred_feather", SeraphimSacredFeatherItem::new);

    public static final RegistryObject<Item> LANCE_OF_LONGINUS =
            ITEMS.register("lance_of_longinus", LanceOfLonginusItem::new);

    public static final RegistryObject<Item> SEPHIRA_HALO =
            ITEMS.register("sephira_halo", () -> new SephiraArmorItem(ArmorItem.Type.HELMET));

    public static final RegistryObject<Item> SEPHIRA_WINGS =
            ITEMS.register("sephira_wings", () -> new SephiraArmorItem(ArmorItem.Type.CHESTPLATE));

    public static final RegistryObject<Item> GUF_FRAGMENT =
            ITEMS.register("guf_fragment", () -> new Item(new Item.Properties().rarity(Rarity.RARE).fireResistant()));

    public static final RegistryObject<Item> ELIXIR_OF_GUF =
            ITEMS.register("elixir_of_guf", ElixirOfGufItem::new);

    public static final RegistryObject<Item> SERAPHIM_ALLOY_CATALYST =
            ITEMS.register("seraphim_alloy_catalyst", SeraphimAlloyCatalystItem::new);

    public static final RegistryObject<Item> GOLDEN_ALTAR_ITEM =
            ITEMS.register("golden_altar", () -> new BlockItem(ModBlocks.GOLDEN_ALTAR.get(), new Item.Properties().rarity(Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> SEPHIRA_SPAWN_EGG =
            ITEMS.register("sephira_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.SEPHIRA, 0xFFF7E6, 0xF5B82E, new Item.Properties()));
}
