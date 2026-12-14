package com.sephira.boss.worldgen;

import com.sephira.boss.registry.ModBlocks;
import com.sephira.boss.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * 雲上の至聖所 (Sanctuary Above the Clouds) — Procedural Floating White-Marble & Gold Sky Temple at Y = 186!
 * Features a 31x31 circular celestial arena, golden star floor inlay, 8 gilded quartz pillars with
 * overhead golden halo ring arches, and the central Golden Altar pedestal.
 */
public class SanctuaryPiece extends StructurePiece {
    private static final int RADIUS = 15;
    private static final int HEIGHT = 22;

    public SanctuaryPiece(BlockPos center) {
        super(ModStructures.SANCTUARY_PIECE.get(), 0, new BoundingBox(
                center.getX() - RADIUS - 2, center.getY() - 5, center.getZ() - RADIUS - 2,
                center.getX() + RADIUS + 2, center.getY() + HEIGHT + 2, center.getZ() + RADIUS + 2
        ));
    }

    public SanctuaryPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.SANCTUARY_PIECE.get(), tag);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
    }

    @Override
    public void postProcess(
            WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot
    ) {
        int cx = (this.boundingBox.minX() + this.boundingBox.maxX()) / 2;
        int cy = this.boundingBox.minY() + 5; // Arena floor Y = ~186!
        int cz = (this.boundingBox.minZ() + this.boundingBox.maxZ()) / 2;

        BlockState marble = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        BlockState pillar = Blocks.QUARTZ_PILLAR.defaultBlockState();
        BlockState chiseled = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
        BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();
        BlockState glow = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState glass = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
        BlockState altar = ModBlocks.GOLDEN_ALTAR.get().defaultBlockState();

        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        // 1. Sculpted Floating Inverted-Dome Cloud Pedestal & Circular White-Gold Arena Floor
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double dist = Math.hypot(dx, dz);
                if (dist > RADIUS + 0.35D) continue;

                int wx = cx + dx;
                int wz = cz + dz;

                // Underside tapered cloud-temple hull (y = cy - 4 .. cy - 1)
                int depth = (int) Math.max(1, Math.round((1.0D - dist / (RADIUS + 1.0D)) * 4.2D));
                for (int dy = -depth; dy < 0; dy++) {
                    BlockState under = (dy == -depth && dist > RADIUS - 3.5) ? gold : marble;
                    placeIfInBox(level, box, mpos.set(wx, cy + dy, wz), under);
                }

                // Arena top floor with sacred golden octagram/cross & concentric rim inlay!
                boolean isOuterRim = dist >= RADIUS - 1.1D;
                boolean isInnerRing = Math.abs(dist - 8.5D) < 0.7D;
                boolean isCrossAxis = (Math.abs(dx) == 0 || Math.abs(dz) == 0) && dist <= RADIUS - 1.0D;
                boolean isDiagStar = Math.abs(Math.abs(dx) - Math.abs(dz)) == 0 && dist <= 9.0D;
                BlockState floorState;
                if (isOuterRim || isInnerRing) {
                    floorState = gold;
                } else if (isCrossAxis) {
                    floorState = (Math.abs(dx) % 3 == 0 && Math.abs(dz) % 3 == 0) ? glow : gold;
                } else if (isDiagStar) {
                    floorState = glass;
                } else {
                    floorState = ((dx + dz) & 1) == 0 ? marble : chiseled;
                }
                placeIfInBox(level, box, mpos.set(wx, cy, wz), floorState);
            }
        }

        // 2. 8 Towering Corinthian Marble & Gold Sky Columns around perimeter (R = 13)
        for (int i = 0; i < 8; i++) {
            double ang = (Math.PI * 2.0D * i) / 8.0D;
            int px = cx + (int) Math.round(Math.cos(ang) * 13.0D);
            int pz = cz + (int) Math.round(Math.sin(ang) * 13.0D);

            placeIfInBox(level, box, mpos.set(px, cy + 1, pz), gold);
            for (int h = 2; h <= 11; h++) {
                placeIfInBox(level, box, mpos.set(px, cy + h, pz), (h == 6 ? chiseled : pillar));
            }
            placeIfInBox(level, box, mpos.set(px, cy + 12, pz), gold);
            placeIfInBox(level, box, mpos.set(px, cy + 13, pz), glow);
            placeIfInBox(level, box, mpos.set(px, cy + 14, pz), gold);
        }

        // 3. Floating Overhead Golden Halo Ring Arch connecting the 8 Sky Columns (y = cy + 13)
        for (int dx = -14; dx <= 14; dx++) {
            for (int dz = -14; dz <= 14; dz++) {
                double dist = Math.hypot(dx, dz);
                if (Math.abs(dist - 13.0D) < 0.65D) {
                    placeIfInBox(level, box, mpos.set(cx + dx, cy + 13, cz + dz), gold);
                }
            }
        }

        // 4. Central Raised Sacred Dais & Golden Altar (sephira_boss:golden_altar)!
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                BlockState dais = (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) ? gold : marble;
                placeIfInBox(level, box, mpos.set(cx + dx, cy + 1, cz + dz), dais);
            }
        }
        placeIfInBox(level, box, mpos.set(cx, cy + 2, cz), altar);
    }

    private void placeIfInBox(WorldGenLevel level, BoundingBox box, BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, 2);
        }
    }
}
