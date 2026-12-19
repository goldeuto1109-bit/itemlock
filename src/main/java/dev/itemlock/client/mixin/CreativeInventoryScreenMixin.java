package dev.itemlock.client.mixin;

import dev.itemlock.client.ItemLockClient;
import dev.itemlock.client.LockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creative-mode inventory: stops locked items from being deleted/thrown. Reconstructed from the 1.21.11 build. */
@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeInventoryScreenMixin {
	@Shadow private Slot deleteItemSlot;
	@Shadow protected abstract boolean isInventoryTabSelected();

	@Inject(method = "onMouseClick", at = @At("HEAD"), cancellable = true)
	private void itemlock$blockCreativeDelete(@Nullable Slot slot, int slotId, int button, SlotActionType actionType, CallbackInfo ci) {
		HandledScreen<?> self = (HandledScreen<?>) (Object) this;
		ItemStack cursor = self.getScreenHandler().getCursorStack();
		boolean block = false;

		if (slot != null) {
			if (slot == this.deleteItemSlot && actionType != SlotActionType.QUICK_CRAFT && LockState.isLocked(cursor)) {
				block = true; // dropping a locked cursor stack on the trash slot
			} else if (slot == this.deleteItemSlot && actionType == SlotActionType.QUICK_MOVE && hasLockedItem()) {
				block = true; // shift-click trash slot wipes the whole inventory
			} else if (actionType == SlotActionType.THROW && LockState.isLocked(slot.getStack())) {
				block = true;
			} else if (actionType == SlotActionType.PICKUP && !isInventoryTabSelected()
				&& !(slot.inventory instanceof PlayerInventory) && LockState.isLocked(cursor)) {
				block = true; // clicking the creative palette with a locked cursor would delete it
			}
		}

		if (block) {
			ItemLockClient.notifyBlocked();
			ci.cancel();
		}
	}

	private static boolean hasLockedItem() {
		var player = MinecraftClient.getInstance().player;
		if (player == null) return false;
		var inv = player.getInventory();
		for (int i = 0; i < inv.size(); i++) {
			if (LockState.isLocked(inv.getStack(i))) return true;
		}
		return false;
	}
}
