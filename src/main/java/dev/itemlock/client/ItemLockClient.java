package dev.itemlock.client;

import dev.itemlock.client.mixin.HandledScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.BundleItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class ItemLockClient implements ClientModInitializer {
	public static final KeyBinding TOGGLE_LOCK = KeyBindingHelper.registerKeyBinding(
		new KeyBinding("key.itemlock.lock_key", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_Q, "category.itemlock"));

	@Override
	public void onInitializeClient() {
		LockState.load();

		ItemTooltipCallback.EVENT.register((stack, context, lines) -> {
			if (LockState.isLocked(stack)) {
				lines.add(Math.min(1, lines.size()), Text.translatable("tooltip.itemlock.locked").formatted(Formatting.GOLD));
			}
		});

		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof HandledScreen<?>)) return;
			ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> {
				// Not our key, Ctrl held (vanilla Ctrl+Q), or typing in a text field -> let vanilla handle it
				if (!TOGGLE_LOCK.matchesKey(key, scancode) || Screen.hasControlDown() || isTyping(s)) return true;
				return !toggleHoveredSlot(s, Screen.hasShiftDown());
			});
		});

		// Block placing locked items into item frames / armor stands / allays
		UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			boolean holder = entity instanceof ItemFrameEntity || entity instanceof ArmorStandEntity || entity instanceof AllayEntity;
			if (world.isClient && holder && LockState.isLocked(player.getStackInHand(hand))) {
				notifyBlocked();
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
	}

	public static boolean isPlayerSlot(Slot slot) {
		return slot.inventory instanceof PlayerInventory;
	}

	private static boolean isBundle(ItemStack stack) {
		return stack.getItem() instanceof BundleItem;
	}

	/** Reconstructed from the 1.21.11 build. */
	public static boolean isClickBlocked(ScreenHandler handler, int slotId, int button, SlotActionType type, PlayerEntity player) {
		ItemStack cursor = handler.getCursorStack();
		if (slotId == -999) {
			return type == SlotActionType.PICKUP && LockState.isLocked(cursor);
		}
		if (slotId < 0 || slotId >= handler.slots.size()) return false;

		Slot slot = handler.getSlot(slotId);
		ItemStack slotStack = slot.getStack();
		boolean playerSlot = isPlayerSlot(slot);

		return switch (type) {
			// Q on a slot
			case THROW -> LockState.isLocked(slotStack);
			case PICKUP -> (!playerSlot && LockState.isLocked(cursor))
				|| (LockState.isLocked(cursor) && isBundle(slotStack))
				|| (LockState.isLocked(slotStack) && isBundle(cursor));
			// Shift-click from inventory into a container
			case QUICK_MOVE -> playerSlot && !(handler instanceof PlayerScreenHandler) && LockState.isLocked(slotStack);
			// Number key / F swap with a container slot
			case SWAP -> {
				PlayerInventory inv = player.getInventory();
				yield !playerSlot && button >= 0 && button < inv.size() && LockState.isLocked(inv.getStack(button));
			}
			// Drag-splitting a locked cursor stack across container slots
			case QUICK_CRAFT -> ScreenHandler.unpackQuickCraftStage(button) == 1 && !playerSlot && LockState.isLocked(cursor);
			default -> false;
		};
	}

	public static void notifyBlocked() {
		message(Text.translatable("message.itemlock.blocked").formatted(Formatting.RED));
	}

	private static void message(Text text) {
		PlayerEntity player = MinecraftClient.getInstance().player;
		if (player != null) player.sendMessage(text, true);
	}

	private static boolean isTyping(Screen screen) {
		Element focused = screen.getFocused();
		return focused instanceof TextFieldWidget field && field.isFocused();
	}

	private static boolean toggleHoveredSlot(Screen screen, boolean shift) {
		Slot slot = ((HandledScreenAccessor) screen).itemlock$getFocusedSlot();
		if (slot == null || !slot.hasStack()) return false;
		ItemStack stack = slot.getStack();

		if (shift) {
			boolean on = LockState.toggleAutoLock(stack);
			message(Text.translatable(on ? "message.itemlock.auto_added" : "message.itemlock.auto_removed", stack.getName())
				.formatted(on ? Formatting.GOLD : Formatting.GRAY));
		} else if (LockState.isAutoLocked(stack)) {
			message(Text.translatable("message.itemlock.auto_unlock_denied", stack.getName()).formatted(Formatting.YELLOW));
		} else {
			boolean on = LockState.toggleLock(stack);
			message(Text.translatable(on ? "message.itemlock.locked" : "message.itemlock.unlocked", stack.getName())
				.formatted(on ? Formatting.GOLD : Formatting.GRAY));
		}
		return true;
	}
}
