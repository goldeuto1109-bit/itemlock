package dev.itemlock.client.mixin;

import dev.itemlock.client.ItemLockClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void itemlock$blockLockedClick(int syncId, int slotId, int button, SlotActionType actionType, PlayerEntity player, CallbackInfo ci) {
		if (player.currentScreenHandler.syncId != syncId) return;
		if (ItemLockClient.isClickBlocked(player.currentScreenHandler, slotId, button, actionType, player)) {
			ItemLockClient.notifyBlocked();
			ci.cancel();
		}
	}
}
