package dev.itemlock.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LockState {
	private static final Logger LOGGER = LoggerFactory.getLogger("itemlock");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("itemlock.json");

	private static final Set<String> lockedItems = new HashSet<>();
	private static final Set<String> autoLockItems = new HashSet<>();
	private static final Set<String> lockedItemIds = new HashSet<>();

	static class Data {
		List<String> locked;
		List<String> autoLock;
	}

	private LockState() {}

	public static void load() {
		if (Files.exists(FILE)) {
			try {
				Data data = GSON.fromJson(Files.readString(FILE), Data.class);
				if (data != null) {
					if (data.locked != null) lockedItems.addAll(data.locked);
					if (data.autoLock != null) autoLockItems.addAll(data.autoLock);
				}
			} catch (IOException | RuntimeException e) {
				LOGGER.error("Failed to read {}", FILE, e);
			}
		}
		rebuildLockedIds();
	}

	private static void save() {
		Data data = new Data();
		data.locked = new ArrayList<>(lockedItems);
		data.autoLock = new ArrayList<>(autoLockItems);
		try {
			Files.writeString(FILE, GSON.toJson(data));
		} catch (IOException e) {
			LOGGER.error("Failed to write {}", FILE, e);
		}
	}

	private static void rebuildLockedIds() {
		lockedItemIds.clear();
		for (String s : lockedItems) {
			lockedItemIds.add(s.substring(0, s.indexOf('|')));
		}
	}

	public static boolean isLocked(ItemStack stack) {
		if (stack.isEmpty()) return false;
		String id = itemId(stack);
		if (autoLockItems.contains(id)) return true;
		return lockedItemIds.contains(id) && lockedItems.contains(fingerprint(stack));
	}

	public static boolean isAutoLocked(ItemStack stack) {
		return !stack.isEmpty() && autoLockItems.contains(itemId(stack));
	}

	public static boolean toggleLock(ItemStack stack) {
		String fp = fingerprint(stack);
		boolean nowLocked = !lockedItems.remove(fp);
		if (nowLocked) lockedItems.add(fp);
		rebuildLockedIds();
		save();
		return nowLocked;
	}

	public static boolean toggleAutoLock(ItemStack stack) {
		String id = itemId(stack);
		boolean nowLocked = !autoLockItems.remove(id);
		if (nowLocked) autoLockItems.add(id);
		save();
		return nowLocked;
	}

	private static String itemId(ItemStack stack) {
		return Registries.ITEM.getId(stack.getItem()).toString();
	}

	/** item id + NBT (durability/repair cost excluded). Format: "id|nbt". NbtCompound#toString sorts keys, so it is stable. */
	private static String fingerprint(ItemStack stack) {
		String nbtString = "";
		NbtCompound nbt = stack.getNbt();
		if (nbt != null) {
			NbtCompound copy = nbt.copy();
			copy.remove("Damage");
			copy.remove("RepairCost");
			if (!copy.isEmpty()) nbtString = copy.toString();
		}
		return itemId(stack) + "|" + nbtString;
	}
}
