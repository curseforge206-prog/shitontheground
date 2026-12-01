package com.toiletsurvival.registry;

import com.toiletsurvival.ToiletSurvival;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ToiletSurvival.MOD_ID);

    public static final RegistryObject<Item> TOILET = ITEMS.register("toilet",
            () -> new BlockItem(ModBlocks.TOILET.get(), new Item.Properties()));
}
