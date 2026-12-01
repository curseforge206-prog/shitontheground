package com.toiletsurvival;

import com.toiletsurvival.network.ToiletNetwork;
import com.toiletsurvival.integration.HemodynamicsBridge;
import com.toiletsurvival.registry.ModBlocks;
import com.toiletsurvival.registry.ModItems;
import com.toiletsurvival.registry.ModSounds;
import com.toiletsurvival.server.ModCommands;
import com.toiletsurvival.server.ServerGameHandler;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(ToiletSurvival.MOD_ID)
public class ToiletSurvival {
    public static final String MOD_ID = "toiletsurvival";

    public ToiletSurvival() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        ModSounds.SOUNDS.register(bus);
        bus.addListener(this::addCreative);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ToiletConfig.SPEC);
        ToiletNetwork.register();
        HemodynamicsBridge.initialize();
        MinecraftForge.EVENT_BUS.register(ServerGameHandler.class);
        MinecraftForge.EVENT_BUS.register(ModCommands.class);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(ModItems.TOILET);
    }
}
