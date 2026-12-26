package ru.holyworld.armordura.mixin;

import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.Equippable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import ru.holyworld.armordura.ArmorDurabilityPlayersClient;

@Mixin(EquipmentLayerRenderer.class)
public class EquipmentLayerDurabilityMixin {

    @ModifyVariable(
        method = "renderLayers",
        at = @At("HEAD"),
        argsOnly = true,
        ordinal = 0
    )
    private int adp$tintArmorByDurability(
        int color,
        Object layerType,
        ResourceKey<EquipmentAsset> assetKey,
        Object model,
        ItemStack stack
    ) {
        if (stack == null || stack.isEmpty() || !stack.isDamageableItem()) {
            return color;
        }
        Equippable eq = stack.get(DataComponents.EQUIPPABLE);
        if (eq == null) {
            return color;
        }
        int pct = ArmorDurabilityPlayersClient.percentOf(stack);
        if (pct < 0 || pct > 70) {
            return color;
        }
        return ArmorDurabilityPlayersClient.colorForPercent(pct);
    }
}
