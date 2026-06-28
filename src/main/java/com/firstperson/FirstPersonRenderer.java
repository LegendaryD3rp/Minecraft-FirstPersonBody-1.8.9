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
import net.minecraftforge.fml.common.gameevent.TickEvent;

import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.OpenGlHelper;

@SideOnly(Side.CLIENT)
public class FirstPersonRenderer {

    private static final Minecraft mc = Minecraft.getMinecraft();

    // ── 手持物临时清空/恢复状态 ──
    // renderItemInFirstPerson 在 RenderHandEvent 之前执行，
    // 所以不能在 onRenderHand 里拦截，必须提前在帧开始时清空。
    private boolean needItemRestore = false;
    private ItemStack savedItemStack = null;
    private int savedItemSlot = -1;

    /** 帧开始时：如需隐藏原版第一人称手持物，提前清空 */
    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        if (!FirstPersonMod.config.enabled) return;
        if (mc.thePlayer == null || needItemRestore) return;

        boolean needHide = !FirstPersonMod.config.renderVanillaRightArm
                        || FirstPersonMod.config.hideFirstPersonItem;
        if (!needHide) return;

        ItemStack held = mc.thePlayer.getHeldItem();
        if (held != null) {
            savedItemStack = held;
            savedItemSlot = mc.thePlayer.inventory.currentItem;
            // 直接赋 null，不走 setCurrentItemOrArmor（避免触发 Forge LivingEquipmentChangeEvent 及连锁反应）
            mc.thePlayer.inventory.mainInventory[savedItemSlot] = null;
            needItemRestore = true;
        }
    }

    /** 取消原版第一人称右手臂渲染（当配置关闭时） */
    @SubscribeEvent
    public void onRenderHand(RenderHandEvent event) {
        if (!FirstPersonMod.config.enabled) return;
        if (!FirstPersonMod.config.renderVanillaRightArm) {
            event.setCanceled(true);
        }
    }

    /** 恢复手持物 + 渲染身体 */
    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        // ── 优先恢复手持物（早于身体渲染，这样 LayerHeldItem 能看到）──
        tryRestoreHeldItem();

        if (mc.gameSettings.thirdPersonView != 0) return;
        if (!FirstPersonMod.config.enabled) return;

        EntityPlayerSP player = mc.thePlayer;
        if (player == null || player.isDead) return;
        if (player.isRiding() && !FirstPersonMod.config.renderWhenRiding) return;
        if (player.isPlayerSleeping() && !FirstPersonMod.config.renderWhenSleeping) return;
        if (player.isSneaking() && !FirstPersonMod.config.renderWhenSneaking) return;

        // ── 防御性重置 GL 状态 ──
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

        // ── 记录并设置各部件显隐 ──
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
            player.inventory.mainInventory[player.inventory.currentItem] = null;
        }

        // ── showHelmet ──
        ItemStack savedHelmet = null;
        if (!FirstPersonMod.config.showHelmet && FirstPersonMod.config.showArmor) {
            savedHelmet = player.inventory.armorInventory[3];
            player.setCurrentItemOrArmor(4, null);
        }

        // ── showArmor ──
        ItemStack[] savedArmor = null;
        if (!FirstPersonMod.config.showArmor) {
            savedArmor = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                savedArmor[i] = player.inventory.armorInventory[i];
                player.setCurrentItemOrArmor(i + 1, null);
            }
        }

        // ── showCape ──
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
            } catch (Exception e) { }
        }

        try {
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

            GlStateManager.pushMatrix();
            GlStateManager.translate(worldX, yOff, worldZ);
            GlStateManager.scale(scale, scale, scale);

            GlStateManager.enableAlpha();
            GlStateManager.alphaFunc(516, 0.1F);
            RenderHelper.enableStandardItemLighting();
            mc.getRenderManager().renderEntitySimple(player, pt);
            RenderHelper.disableStandardItemLighting();

            // 防御性恢复 GL 状态
            GlStateManager.disableAlpha();
            GlStateManager.disableBlend();
            GlStateManager.enableDepth();
            GlStateManager.depthMask(true);
            GlStateManager.enableCull();
            GlStateManager.enableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

            GlStateManager.popMatrix();
        } finally {
            if (savedHeld != null) {
                player.inventory.mainInventory[player.inventory.currentItem] = savedHeld;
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
        }
    }

    /** 尝试恢复手持物（线程安全地检查） */
    private void tryRestoreHeldItem() {
        if (!needItemRestore) return;
        if (mc.thePlayer == null || savedItemStack == null) {
            needItemRestore = false;
            savedItemStack = null;
            return;
        }
        if (mc.thePlayer.inventory.currentItem == savedItemSlot) {
            // 直接赋值，不走 setCurrentItemOrArmor（避免触发 Forge 事件）
            mc.thePlayer.inventory.mainInventory[savedItemSlot] = savedItemStack;
        }
        needItemRestore = false;
        savedItemStack = null;
        savedItemSlot = -1;
    }
}
