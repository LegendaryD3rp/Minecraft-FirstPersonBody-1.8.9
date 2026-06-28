package com.firstperson;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

public class FirstPersonConfig {

    final Configuration config;

    // ── General ──
    public boolean enabled = true;

    // ── Body Parts ──
    public boolean showBody = true;
    public boolean showArms = true;
    public boolean showRightArm = false;
    public boolean showLegs = true;
    public int bodyOpacity = 255;

    // ── Position ──
    public double bodyYOffset = 0;
    public double bodyZOffset = 0.35;
    public float bodyScale = 1.0F;

    // ── Sneak Position ──
    public double sneakBodyYOffset = 0;
    public double sneakBodyZOffset = 0.5;
    public float sneakBodyScale = 1.0F;

    // ── Mount Position ──
    public double mountBodyYOffset = 0;
    public double mountBodyZOffset = 0.5;
    public float mountBodyScale = 1.0F;

    // ── Behavior ──
    public boolean renderWhenSneaking = true;
    public boolean renderWhenRiding = false;
    public boolean renderWhenSleeping = false;
    public boolean showHeldItem = false;          // (暂未使用)
    public boolean hideFirstPersonItem = false;   // 隐藏原版第一人称手持物品（保留手臂显示）
    public boolean showCape = true;
    public boolean showHelmet = true;
    public boolean showArmor = true;
    public boolean renderVanillaRightArm = true;  // 默认开启，关掉则原版右手持物消失

    public FirstPersonConfig(Configuration config) {
        this.config = config;
        // 构造函数：从文件加载
        config.load();
        readFieldsFromConfig();
        if (config.hasChanged()) config.save();
    }

    /** 读取配置到字段。不从文件读，只从 Configuration 对象（内存）读。 */
    private void readFieldsFromConfig() {
        String cat;

        cat = "general";
        enabled = config.getBoolean("enabled", cat, true,
                "是否启用第一人称身体显示");

        cat = "body_parts";
        showBody = config.getBoolean("showBody", cat, true, "显示躯干");
        showArms = config.getBoolean("showArms", cat, true, "显示手臂");
        showRightArm = config.getBoolean("showRightArm", cat, false, "显示右手臂");
        showLegs = config.getBoolean("showLegs", cat, true, "显示腿部");

        Property p = config.get(cat, "bodyOpacity", 255);
        p.comment = "身体透明度 (0=透明, 255=不透明)";
        bodyOpacity = Math.min(255, Math.max(0, p.getInt()));

        cat = "behavior";
        renderWhenSneaking = config.getBoolean("renderWhenSneaking", cat, true, "潜行时显示身体");
        renderWhenRiding = config.getBoolean("renderWhenRiding", cat, false, "骑乘时显示身体");
        renderWhenSleeping = config.getBoolean("renderWhenSleeping", cat, false, "睡觉时显示身体");
        showCape = config.getBoolean("showCape", cat, true, "显示披风");
        hideFirstPersonItem = config.getBoolean("hideFirstPersonItem", cat, false, "隐藏原版第一人称手持物品（保留手臂）");
        showHelmet = config.getBoolean("showHelmet", cat, true, "显示头盔（隐藏自定义/附魔头盔不遮挡视线）");
        showArmor = config.getBoolean("showArmor", cat, true, "显示全身护甲（关闭后头盔/胸甲/护腿/靴子均不渲染）");
        renderVanillaRightArm = config.getBoolean("renderVanillaRightArm", cat, true,
                "渲染原版第一人称右手臂。关掉后原版右手持物消失，只靠本模组渲染右臂");

        cat = "position";
        bodyYOffset = config.getFloat("bodyYOffset", cat, 0, -2.0F, 2.0F,
                "身体垂直偏移 (默认0)");
        bodyZOffset = config.getFloat("bodyZOffset", cat, 0.3F, -2.0F, 2.0F,
                "身体前后偏移 (正=远离相机, 默认0.3)");
        bodyScale = config.getFloat("bodyScale", cat, 1.0F, 0.3F, 2.0F,
                "身体缩放 (默认1.0)");

        cat = "sneak_position";
        sneakBodyYOffset = config.getFloat("sneakBodyYOffset", cat, 0, -2.0F, 2.0F,
                "潜行时垂直偏移 (默认0)");
        sneakBodyZOffset = config.getFloat("sneakBodyZOffset", cat, 0.5F, -2.0F, 2.0F,
                "潜行时前后偏移 (默认0.5)");
        sneakBodyScale = config.getFloat("sneakBodyScale", cat, 1.0F, 0.3F, 2.0F,
                "潜行时身体缩放 (默认1.0)");

        cat = "mount_position";
        mountBodyYOffset = config.getFloat("mountBodyYOffset", cat, 0, -2.0F, 2.0F,
                "骑乘时垂直偏移 (默认0)");
        mountBodyZOffset = config.getFloat("mountBodyZOffset", cat, 0.5F, -2.0F, 2.0F,
                "骑乘时前后偏移 (默认0.5)");
        mountBodyScale = config.getFloat("mountBodyScale", cat, 1.0F, 0.3F, 2.0F,
                "骑乘时身体缩放 (默认1.0)");
    }

    /** 持久化配置到磁盘，并同步字段。不重新读文件。 */
    public void save() {
        config.save();                       // 持久化到磁盘（含 GUI 修改的更改）
        readFieldsFromConfig();              // 从内存 Configuration 对象读取字段
    }
}
