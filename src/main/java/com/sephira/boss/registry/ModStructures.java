package com.sephira.boss.registry;

import com.sephira.boss.SephiraBossMod;
import com.sephira.boss.worldgen.SanctuaryPiece;
import com.sephira.boss.worldgen.SanctuaryStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModStructures {
    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, SephiraBossMod.MOD_ID);

    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, SephiraBossMod.MOD_ID);

    public static final RegistryObject<StructureType<SanctuaryStructure>> SANCTUARY_TYPE =
            STRUCTURE_TYPES.register("sanctuary", () -> () -> SanctuaryStructure.CODEC);

    public static final RegistryObject<StructurePieceType> SANCTUARY_PIECE =
            STRUCTURE_PIECES.register("sanctuary_piece", () -> SanctuaryPiece::new);
}
