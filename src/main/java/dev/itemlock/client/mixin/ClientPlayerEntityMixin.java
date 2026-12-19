package dev.itemlock.client.mixin;

import dev.itemlock.client.ItemLockClient;
import dev.itemlock.client.LockState;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
	@Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
	private void itemlock$blockDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
		ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
		if (LockState.isLocked(self.getInventory().getMainHandStack())) {
			ItemLockClient.notifyBlocked();
			cir.setReturnValue(false);
		}
	}
}
