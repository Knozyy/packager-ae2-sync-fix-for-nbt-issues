package knozy.packagedexactinputs.util;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.util.MiscHelper;

/**
 * Per-recipe "use other items" flag, set in the Pattern Encoder. When on, the Packager records
 * the real items it consumes in the package so crafters use them instead of the pattern's copies.
 *
 * On by default. Recipe infos are value objects in PackagedAuto for 1.21 (a recipe decoded from a
 * package equals the one in the encoder), so the recipes turned off are kept as a set of values and
 * saved with the world (overworld data "packagedexactinputs_use_other_items"). Only the server side
 * changes it.
 */
public final class UseOtherItems {

	public static final String DATA_NAME = "packagedexactinputs_use_other_items";

	/** Flag handed from a loaded recipe to the encoder slot that is about to be filled with it. */
	public static final ThreadLocal<Boolean> PENDING = new ThreadLocal<>();

	/**
	 * Set while a Packager matches its slots against a pattern whose recipe has the flag on, so
	 * data-carrying pattern inputs accept items with extra data (see ExactInputs#matches).
	 */
	public static final ThreadLocal<Boolean> LENIENT = ThreadLocal.withInitial(()->false);

	/** Recipes with the flag turned off. */
	private static final Set<IPackageRecipeInfo> OFF = ConcurrentHashMap.newKeySet();

	private static Store store;

	private UseOtherItems() {}

	public static boolean get(IPackageRecipeInfo recipe) {
		return recipe != null && (OFF.isEmpty() || !OFF.contains(recipe));
	}

	public static void set(IPackageRecipeInfo recipe, boolean value) {
		if(recipe == null) {
			return;
		}
		boolean changed = value ? OFF.remove(recipe) : OFF.add(recipe);
		if(changed && store != null) {
			store.setDirty();
		}
	}

	/** Loads the world's flags; called when the overworld loads. */
	public static void load(ServerLevel overworld) {
		OFF.clear();
		store = overworld.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), DATA_NAME);
	}

	/** Flags belong to one world; do not carry them into the next one. */
	public static void unload() {
		OFF.clear();
		store = null;
	}

	public static class Store extends SavedData {

		static Store load(CompoundTag nbt, HolderLookup.Provider registries) {
			Store store = new Store();
			List<IPackageRecipeInfo> recipes = MiscHelper.INSTANCE.loadRecipeList(nbt.getList("off", Tag.TAG_COMPOUND), registries);
			for(IPackageRecipeInfo recipe : recipes) {
				if(recipe != null) {
					OFF.add(recipe);
				}
			}
			return store;
		}

		@Override
		public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
			nbt.put("off", MiscHelper.INSTANCE.saveRecipeList(new ListTag(), List.copyOf(OFF), registries));
			return nbt;
		}
	}
}
