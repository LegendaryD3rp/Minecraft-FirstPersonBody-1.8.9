package com.firstperson;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.ArrayList;
import java.util.List;

public class FirstPersonGuiConfig extends GuiConfig {

    public FirstPersonGuiConfig(GuiScreen parent) {
        super(
            parent,
            buildConfigElements(),
            FirstPersonMod.MODID,
            false,
            false,
            "First Person Body - 配置"
        );
    }

    @Override
    public void onGuiClosed() {
        super.onGuiClosed();
        if (FirstPersonMod.config != null) {
            FirstPersonMod.config.save();
        }
    }

    private static List<IConfigElement> buildConfigElements() {
        List<IConfigElement> elements = new ArrayList<IConfigElement>();

        if (FirstPersonMod.config == null || FirstPersonMod.config.config == null) {
            return elements;
        }

        elements.add(new ConfigElement(FirstPersonMod.config.config.getCategory("general")));
        elements.add(new ConfigElement(FirstPersonMod.config.config.getCategory("body_parts")));
        elements.add(new ConfigElement(FirstPersonMod.config.config.getCategory("position")));
        elements.add(new ConfigElement(FirstPersonMod.config.config.getCategory("sneak_position")));
        elements.add(new ConfigElement(FirstPersonMod.config.config.getCategory("mount_position")));
        elements.add(new ConfigElement(FirstPersonMod.config.config.getCategory("behavior")));

        return elements;
    }
}
