package com.toiletsurvival.registry;

import com.toiletsurvival.ToiletSurvival;
import com.toiletsurvival.block.PoopBlock;
import com.toiletsurvival.block.StainBlock;
import com.toiletsurvival.block.ToiletBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ToiletSurvival.MOD_ID);

    public static final RegistryObject<Block> TOILET = BLOCKS.register("toilet", () -> new ToiletBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5f).sound(SoundType.STONE).noOcclusion()));

    public static final RegistryObject<Block> STAIN = BLOCKS.register("stain", () -> new StainBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).noCollission().instabreak().noOcclusion()
                    .replaceable().sound(SoundType.SLIME_BLOCK).pushReaction(PushReaction.DESTROY)));

    public static final RegistryObject<Block> POOP = BLOCKS.register("poop", () -> new PoopBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).noCollission().instabreak().noOcclusion()
                    .replaceable().sound(SoundType.SLIME_BLOCK).pushReaction(PushReaction.DESTROY)));
}
