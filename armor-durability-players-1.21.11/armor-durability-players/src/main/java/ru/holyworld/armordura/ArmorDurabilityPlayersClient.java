package ru.holyworld.armordura;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public class ArmorDurabilityPlayersClient implements ClientModInitializer {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET
    };
    private static final String[] SLOT_TAGS = { "H", "C", "L", "B" };
    private static final double MAX_DIST_SQ = 48.0 * 48.0;
    private static final Vector4f CLIP = new Vector4f();

    @Override
    public void onInitializeClient() {
        HudRenderCallback.EVENT.register(this::renderPlayerArmorNumbers);
    }

    public static int percentOf(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.isDamageableItem()) {
            return -1;
        }
        int max = stack.getMaxDamage();
        if (max <= 0) {
            return -1;
        }
        int left = Math.max(0, max - stack.getDamageValue());
        return Math.min(100, Math.round((left * 100.0f) / max));
    }

    public static int colorForPercent(int pct) {
        if (pct > 70) {
            return 0xFFFFFFFF;
        }
        if (pct > 50) {
            return 0xFFFFFF55;
        }
        if (pct > 30) {
            return 0xFFFF9933;
        }
        return 0xFFFF3333;
    }

    private void renderPlayerArmorNumbers(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) {
            return;
        }

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        float tickDelta = deltaTracker.getGameTimeDeltaPartialTick(true);

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();
        Font font = mc.font;

        float fov = mc.options.fov().get().floatValue();
        double fovRad = Math.toRadians(fov);
        float aspect = (float) screenW / (float) Math.max(1, screenH);
        Matrix4f proj = new Matrix4f().perspective((float) fovRad, aspect, 0.05f, 256.0f);
        Matrix4f view = new Matrix4f().rotation(camera.rotation()).invert();
        Matrix4f vp = proj.mul(view);

        for (Player target : mc.level.players()) {
            if (target == mc.player && mc.options.getCameraType().isFirstPerson()) {
                continue;
            }
            if (!target.isAlive() || target.isInvisible()) {
                continue;
            }
            if (target.distanceToSqr(mc.player) > MAX_DIST_SQ) {
                continue;
            }

            boolean hasAny = false;
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                if (percentOf(target.getItemBySlot(slot)) >= 0) {
                    hasAny = true;
                    break;
                }
            }
            if (!hasAny) {
                continue;
            }

            double wx = target.xo + (target.getX() - target.xo) * tickDelta - camPos.x;
            double wy = target.yo + (target.getY() - target.yo) * tickDelta + target.getBbHeight() * 0.56 - camPos.y;
            double wz = target.zo + (target.getZ() - target.zo) * tickDelta - camPos.z;

            CLIP.set((float) wx, (float) wy, (float) wz, 1.0f);
            vp.transform(CLIP);
            if (CLIP.w <= 0.05f) {
                continue;
            }

            float ndcX = CLIP.x / CLIP.w;
            float ndcY = CLIP.y / CLIP.w;
            if (ndcX < -1.1f || ndcX > 1.1f || ndcY < -1.1f || ndcY > 1.1f) {
                continue;
            }

            int sx = (int) ((ndcX * 0.5f + 0.5f) * screenW);
            int sy = (int) ((-ndcY * 0.5f + 0.5f) * screenH);

            int row = 0;
            for (int i = 0; i < ARMOR_SLOTS.length; i++) {
                ItemStack armor = target.getItemBySlot(ARMOR_SLOTS[i]);
                int pct = percentOf(armor);
                if (pct < 0) {
                    continue;
                }
                int color = colorForPercent(pct);
                String label = SLOT_TAGS[i] + " " + pct;
                int y = sy - 18 + row * 9;

                graphics.pose().pushMatrix();
                graphics.pose().translate(sx + 10.0f, (float) y);
                graphics.pose().scale(0.75f, 0.75f);
                graphics.drawString(font, label, 0, 0, color, true);
                graphics.pose().popMatrix();
                row++;
            }
        }
    }
}
