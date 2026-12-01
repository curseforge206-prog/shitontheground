package com.toiletsurvival.block;

import com.toiletsurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.MultifaceSpreader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Macchia marrone persistente che aderisce a pavimento, pareti e soffitto (come il lichene luminoso).
 * Si pulisce rompendola a mano (istantaneo) o con l'acqua; puo' sparire da sola dopo un timer (config).
 */
public class StainBlock extends MultifaceBlock {
    /** true = usa la texture della macchia centrale grande. */
    public static final BooleanProperty BIG = BooleanProperty.create("big");
    private final MultifaceSpreader spreader = new MultifaceSpreader(this);

    public StainBlock(Properties props) {
        super(props);
        this.registerDefaultState(this.defaultBlockState().setValue(BIG, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BIG);
    }

    @Override
    public MultifaceSpreader getSpreader() { return spreader; }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    /** Aggiunge una macchia sulla faccia "face" della cella (face = lato dove sta il blocco di appoggio). */
    public static boolean addFace(ServerLevel level, BlockPos cell, Direction face, boolean big, int lifetimeSeconds) {
        Block stain = ModBlocks.STAIN.get();
        BlockState cur = level.getBlockState(cell);
        boolean isStain = cur.is(stain);
        if (!isStain && !cur.isAir()) return false;
        BlockPos support = cell.relative(face);
        BlockState sup = level.getBlockState(support);
        if (!sup.isFaceSturdy(level, support, face.getOpposite())) return false;
        BooleanProperty prop = MultifaceBlock.getFaceProperty(face);
        BlockState base = isStain ? cur : stain.defaultBlockState();
        if (isStain && base.getValue(prop)) return false;
        BlockState ns = base.setValue(prop, true);
        if (big) ns = ns.setValue(BIG, true);
        level.setBlock(cell, ns, 3);
        if (lifetimeSeconds > 0) level.scheduleTick(cell, stain, lifetimeSeconds * 20);
        return true;
    }
}
