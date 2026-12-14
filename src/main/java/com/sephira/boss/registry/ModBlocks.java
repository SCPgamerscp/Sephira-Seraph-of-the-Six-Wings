package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.block.GoldenAltarBlock;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, SephiraBossMod.MOD_ID);

    public static final RegistryObject<Block> GOLDEN_ALTAR =
            BLOCKS.register("golden_altar", GoldenAltarBlock::new);
}
