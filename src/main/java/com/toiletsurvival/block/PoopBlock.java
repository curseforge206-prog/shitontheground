package com.toiletsurvival.block;

import com.toiletsurvival.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Pezzo solido (5 taglie: Very Small ... Very Large). decal=true aggiunge la macchia centrale sotto. */
public class PoopBlock extends Block {
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 1, 5);
    public static final BooleanProperty DECAL = BooleanProperty.create("decal");

    public PoopBlock(Properties props) {
        super(props);
        this.registerDefaultState(this.stateDefinition.any().setValue(SIZE, 1).setValue(DECAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZE, DECAL);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        int s = state.getValue(SIZE);
        double half = 2.0 + s * 0.9;
        return Block.box(8 - half, 0, 8 - half, 8 + half, 2 + s * 1.8, 8 + half);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (dir == Direction.DOWN && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.removeBlock(pos, false);
    }

    public static boolean place(ServerLevel level, BlockPos cell, int size, boolean decal, int lifetimeSeconds) {
        BlockState cur = level.getBlockState(cell);
        boolean ok = cur.isAir() || cur.is(ModBlocks.STAIN.get()) || (cur.canBeReplaced() && cur.getFluidState().isEmpty());
        if (!ok) return false;
        BlockPos below = cell.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;
        Block poop = ModBlocks.POOP.get();
        level.setBlock(cell, poop.defaultBlockState().setValue(SIZE, Math.max(1, Math.min(5, size))).setValue(DECAL, decal), 3);
        if (lifetimeSeconds > 0) level.scheduleTick(cell, poop, lifetimeSeconds * 20);
        return true;
    }
}
