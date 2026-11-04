package thelm.packagedexactinputs.util;

import java.util.Map;

import com.google.common.collect.MapMaker;

import thelm.packagedauto.api.IPackageRecipeInfo;

/**
 * Per-recipe "use other items" flag, set in the Pattern Encoder. When on, the Packager records
 * the real items it consumes in the package so crafters use them instead of the pattern's copies.
 * Stored in the recipe NBT under {@link #KEY}; kept here by identity because recipe infos are not ours.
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

	private static final Map<IPackageRecipeInfo, Boolean> FLAGS = new MapMaker().weakKeys().makeMap();

	private UseOtherItems() {}

	public static boolean get(IPackageRecipeInfo recipe) {
		return recipe != null && FLAGS.containsKey(recipe);
	}

	public static void set(IPackageRecipeInfo recipe, boolean value) {
		if(recipe == null) {
			return;
		}
		if(value) {
			FLAGS.put(recipe, Boolean.TRUE);
		}
		else {
			FLAGS.remove(recipe);
		}
	}
}
