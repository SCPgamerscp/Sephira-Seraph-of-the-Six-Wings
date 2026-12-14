package com.sephira.boss.worldgen;

import com.mojang.serialization.Codec;
import com.sephira.boss.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Overworld Sky Structure spawning the "Sanctuary Above the Clouds" at Y = 186 (180..200 per spec).
 */
public class SanctuaryStructure extends Structure {
    public static final Codec<SanctuaryStructure> CODEC = simpleCodec(SanctuaryStructure::new);

    public SanctuaryStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX();
        int z = ctx.chunkPos().getMiddleBlockZ();
        int y = 186; // High above the clouds (Y = 180..200)!
        BlockPos center = new BlockPos(x, y, z);
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(new SanctuaryPiece(center))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.SANCTUARY_TYPE.get();
    }
}
