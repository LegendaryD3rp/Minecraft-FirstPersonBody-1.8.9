package com.firstperson;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.common.network.NetworkCheckHandler;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.Logger;

@Mod(modid = FirstPersonMod.MODID, version = FirstPersonMod.VERSION,
     clientSideOnly = true,
     guiFactory = "com.firstperson.ModGuiFactory")
public class FirstPersonMod {

    public static final String MODID = "firstpersonbody";
    public static final String VERSION = "1.0.0";

    public static Logger logger;
    public static FirstPersonConfig config;

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        config = new FirstPersonConfig(new Configuration(event.getSuggestedConfigurationFile()));
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new FirstPersonRenderer());
        logger.info("First Person Body 已加载");
    }
}
