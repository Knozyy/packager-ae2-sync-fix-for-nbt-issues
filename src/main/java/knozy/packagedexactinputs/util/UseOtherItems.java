package knozy.packagedexactinputs.util;

import java.util.Map;

import com.google.common.collect.MapMaker;

import thelm.packagedauto.api.IPackageRecipeInfo;

/**
 * Per-recipe "use other items" flag, set in the Pattern Encoder. When on, the Packager records
 * the real items it consumes in the package so crafters use them instead of the pattern's copies.
 * On by default; a recipe turned off stores false in its NBT under {@link #KEY}. Recipes turned
 * off are kept here by identity because recipe infos are not ours.
 */
public final class UseOtherItems {

	public static final String KEY = "UseOtherItems";

	/** Flag handed from a loaded recipe to the encoder slot that is about to be filled with it. */
	public static final ThreadLocal<Boolean> PENDING = new ThreadLocal<>();

	/**
	 * Set while a Packager matches its slots against a pattern whose recipe has the flag on, so
	 * NBT-carrying pattern inputs accept items with extra NBT (see ExactInputs#matches).
	 */
	public static final ThreadLocal<Boolean> LENIENT = ThreadLocal.withInitial(()->false);

	/** Recipes with the flag turned off. */
	private static final Map<IPackageRecipeInfo, Boolean> OFF = new MapMaker().weakKeys().makeMap();

	private UseOtherItems() {}

	/** The flag a serialized recipe or encoder slot carries; missing means on, so old saves turn on too. */
	public static boolean read(net.minecraft.nbt.CompoundTag nbt) {
		return !nbt.contains(KEY) || nbt.getBoolean(KEY);
	}

	public static boolean get(IPackageRecipeInfo recipe) {
		return recipe != null && !OFF.containsKey(recipe);
	}

	public static void set(IPackageRecipeInfo recipe, boolean value) {
		if(recipe == null) {
			return;
		}
		if(value) {
			OFF.remove(recipe);
		}
		else {
			OFF.put(recipe, Boolean.TRUE);
		}
	}
}
