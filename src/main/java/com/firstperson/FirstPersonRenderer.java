package com.firstperson;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.util.MathHelper;

import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.OpenGlHelper;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class FirstPersonRenderer {

    private static final Minecraft mc = Minecraft.getMinecraft();

    /** 取消原版第一人称右手臂渲染（当配置关闭时） */
    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (!FirstPersonMod.config.enabled) return;
        if (!FirstPersonMod.config.renderVanillaRightArm) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (mc.gameSettings.thirdPersonView != 0) return;
        if (!FirstPersonMod.config.enabled) return;

        EntityPlayerSP player = mc.thePlayer;
        if (player == null || player.isDead) return;
        if (player.isRiding() && !FirstPersonMod.config.renderWhenRiding) return;
        if (player.isPlayerSleeping() && !FirstPersonMod.config.renderWhenSleeping) return;
        if (player.isSneaking() && !FirstPersonMod.config.renderWhenSneaking) return;
        // 背包/GUI 打开时跳过渲染，避免 renderEntitySimple 泄漏 GL 状态或修改模型状态
        if (mc.currentScreen != null) return;

        // ── 防御性重置 GL 状态：确保任何上帧泄漏的状态都被清除 ──
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);

        float pt = event.partialTicks;

        Object raw = mc.getRenderManager().getEntityRenderObject(player);
        if (!(raw instanceof RenderPlayer)) return;
        RenderPlayer renderer = (RenderPlayer) raw;
        ModelPlayer model = renderer.getMainModel();

        // ── 记录并设置各部件显隐（含外层二层皮肤） ──
        boolean h1 = model.bipedHead.isHidden;
        boolean h2 = model.bipedHeadwear.isHidden;
        boolean b = model.bipedBody.isHidden;
        boolean bw = model.bipedBodyWear.isHidden;
        boolean ra = model.bipedRightArm.isHidden;
        boolean raw_ = model.bipedRightArmwear.isHidden;
        boolean la = model.bipedLeftArm.isHidden;
        boolean law_ = model.bipedLeftArmwear.isHidden;
        boolean rl = model.bipedRightLeg.isHidden;
        boolean rlw_ = model.bipedRightLegwear.isHidden;
        boolean ll = model.bipedLeftLeg.isHidden;
        boolean llw_ = model.bipedLeftLegwear.isHidden;

        model.bipedHead.isHidden = true;
        model.bipedHeadwear.isHidden = true;
        model.bipedBody.isHidden = !FirstPersonMod.config.showBody;
        model.bipedBodyWear.isHidden = !FirstPersonMod.config.showBody;
        model.bipedRightArm.isHidden = !FirstPersonMod.config.showRightArm;
        model.bipedRightArmwear.isHidden = !FirstPersonMod.config.showRightArm;
        model.bipedLeftArm.isHidden = !FirstPersonMod.config.showArms;
        model.bipedLeftArmwear.isHidden = !FirstPersonMod.config.showArms;
        model.bipedRightLeg.isHidden = !FirstPersonMod.config.showLegs;
        model.bipedRightLegwear.isHidden = !FirstPersonMod.config.showLegs;
        model.bipedLeftLeg.isHidden = !FirstPersonMod.config.showLegs;
        model.bipedLeftLegwear.isHidden = !FirstPersonMod.config.showLegs;

        // ── 右臂隐藏时，临时清空手持物（阻止 LayerHeldItem 渲染） ──
        ItemStack savedHeld = null;
        if (!FirstPersonMod.config.showRightArm) {
            savedHeld = player.getHeldItem();
            player.setCurrentItemOrArmor(0, null);
        }

        // ── showHelmet：临时清空头盔（阻止 LayerArmor 渲染头盔） ──
        ItemStack savedHelmet = null;
        if (!FirstPersonMod.config.showHelmet && FirstPersonMod.config.showArmor) {
            savedHelmet = player.inventory.armorInventory[3];
            player.setCurrentItemOrArmor(4, null);
        }

        // ── showArmor：临时清空全部护甲（头盔/胸甲/护腿/靴子） ──
        ItemStack[] savedArmor = null;
        if (!FirstPersonMod.config.showArmor) {
            savedArmor = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                savedArmor[i] = player.inventory.armorInventory[i];
                player.setCurrentItemOrArmor(i + 1, null);
            }
        }

        // ── showCape：临时隐藏披风模型部件 ──
        net.minecraft.client.model.ModelRenderer savedCape = null;
        if (!FirstPersonMod.config.showCape) {
            try {
                savedCape = net.minecraftforge.fml.relauncher.ReflectionHelper
                    .getPrivateValue(net.minecraft.client.model.ModelPlayer.class,
                        model, "bipedCape");
                net.minecraft.client.model.ModelRenderer dummy = new net.minecraft.client.model.ModelRenderer(model, 0, 0);
                net.minecraftforge.fml.relauncher.ReflectionHelper
                    .setPrivateValue(net.minecraft.client.model.ModelPlayer.class,
                        model, dummy, "bipedCape");
            } catch (Exception e) {
                // 反射失败就跳过
            }
        }

        try {
            // ── 位置参数：根据状态选择 ──
            boolean sneaking = player.isSneaking();
            boolean riding = player.isRiding();
            double yOff, zOff;
            float scale;
            if (riding) {
                yOff = FirstPersonMod.config.mountBodyYOffset;
                zOff = FirstPersonMod.config.mountBodyZOffset;
                scale = FirstPersonMod.config.mountBodyScale;
            } else if (sneaking) {
                yOff = FirstPersonMod.config.sneakBodyYOffset;
                zOff = FirstPersonMod.config.sneakBodyZOffset;
                scale = FirstPersonMod.config.sneakBodyScale;
            } else {
                yOff = FirstPersonMod.config.bodyYOffset;
                zOff = FirstPersonMod.config.bodyZOffset;
                scale = FirstPersonMod.config.bodyScale;
            }

            float yaw = player.prevRotationYaw + (player.rotationYaw - player.prevRotationYaw) * pt;

            double yawRad = Math.toRadians(180.0F - yaw);
            double worldX = MathHelper.sin((float) yawRad) * zOff;
            double worldZ = MathHelper.cos((float) yawRad) * zOff;
            double worldY = yOff;

            GlStateManager.pushMatrix();
            GlStateManager.translate(worldX, worldY, worldZ);
            GlStateManager.scale(scale, scale, scale);

            // ── 渲染玩家身体 ──
            // 使用 renderEntitySimple（走完整管线），保证多人模式下身体正常渲染。
            // renderEntitySimple 内部会设光照贴图 + 颜色为 (1,1,1,1)，
            // 我们只补一个 enableAlpha 确保 alpha 测试正确 + 方向光补偿亮度。
            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(516, 0.1F);
            RenderHelper.enableStandardItemLighting();
            mc.getRenderManager().renderEntitySimple(player, pt);
            RenderHelper.disableStandardItemLighting();

            // 防御性恢复 GL 状态：确保不泄漏到后续渲染（背包、HUD 等）
            // 注意顺序：先禁用临时开的，再启用被临时关的
            GlStateManager.disableAlpha();
            GlStateManager.alphaFunc(516, 0.1F);
            GlStateManager.disableBlend();
            GlStateManager.blendFunc(770, 771);
            GlStateManager.enableDepth();
            GlStateManager.depthFunc(515);
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.disableColorMaterial();
            GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_FILL);
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

            GlStateManager.popMatrix();
        } finally {
            if (savedHeld != null) {
                player.setCurrentItemOrArmor(0, savedHeld);
            }

            if (savedHelmet != null) {
                player.setCurrentItemOrArmor(4, savedHelmet);
            }

            if (savedArmor != null) {
                for (int i = 0; i < 4; i++) {
                    if (savedArmor[i] != null) {
                        player.setCurrentItemOrArmor(i + 1, savedArmor[i]);
                    }
                }
            }

            // 恢复披风模型部件
            if (savedCape != null) {
                try {
                    net.minecraftforge.fml.relauncher.ReflectionHelper
                        .setPrivateValue(net.minecraft.client.model.ModelPlayer.class,
                            model, savedCape, "bipedCape");
                } catch (Exception e) { }
            }

            model.bipedHead.isHidden = h1;
            model.bipedHeadwear.isHidden = h2;
            model.bipedBody.isHidden = b;
            model.bipedBodyWear.isHidden = bw;
            model.bipedRightArm.isHidden = ra;
            model.bipedRightArmwear.isHidden = raw_;
            model.bipedLeftArm.isHidden = la;
            model.bipedLeftArmwear.isHidden = law_;
            model.bipedRightLeg.isHidden = rl;
            model.bipedRightLegwear.isHidden = rlw_;
            model.bipedLeftLeg.isHidden = ll;
            model.bipedLeftLegwear.isHidden = llw_;
        }  // end finally
    }  // end method
}
