package dev.itemlock.client.mixin;

import dev.itemlock.client.ItemLockClient;
import dev.itemlock.client.LockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin {
	private static final int OUTLINE = 0xFFFFAA00;

	@Inject(method = "drawSlot", at = @At("TAIL"))
	private void itemlock$drawLockOutline(DrawContext context, Slot slot, CallbackInfo ci) {
		if (ItemLockClient.isPlayerSlot(slot) && LockState.isLocked(slot.getStack())) {
			int x = slot.x, y = slot.y;
			context.fill(x, y, x + 16, y + 1, OUTLINE);
			context.fill(x, y + 15, x + 16, y + 16, OUTLINE);
			context.fill(x, y + 1, x + 1, y + 15, OUTLINE);
			context.fill(x + 15, y + 1, x + 16, y + 15, OUTLINE);
		}
	}
}
