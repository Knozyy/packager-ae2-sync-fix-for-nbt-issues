package thelm.packagedexactinputs.util;

import java.lang.reflect.Method;
import java.util.Optional;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import thelm.packagedauto.api.IPackageRecipeInfo;

/**
 * Asks the recipe behind a pattern whether a stored item may stand in for the pattern's item.
 *
 * A pattern stores the example stack JEI showed, which can carry tags the recipe never checks:
 * Iron Jetpacks shows its jetpacks with Throttle:1.0d, while a freshly made jetpack has no Throttle
 * tag at all. Its JetpackTierIngredient only looks at the tier Id, so the recipe takes both.
 *
 * Only NBT-aware ingredients count (Ingredient#isSimple() false). A plain item ingredient takes
 * any NBT, and letting it vouch would let a recipe that wants "a jetpack" eat a creative one.
 */
public final class RecipeIngredients {

	/** Recipe infos of PackagedAuto and its addons expose their recipe as getRecipe(). */
	private static final ClassValue<Optional<Method>> GET_RECIPE = new ClassValue<>() {
		@Override
		protected Optional<Method> computeValue(Class<?> type) {
			try {
				Method method = type.getMethod("getRecipe");
				return Recipe.class.isAssignableFrom(method.getReturnType()) ? Optional.of(method) : Optional.empty();
			}
			catch(NoSuchMethodException | SecurityException e) {
				return Optional.empty();
			}
		}
	};

	private RecipeIngredients() {}

	public static Recipe<?> recipeOf(IPackageRecipeInfo info) {
		if(info == null) {
			return null;
		}
		Optional<Method> method = GET_RECIPE.get(info.getClass());
		if(method.isEmpty()) {
			return null;
		}
		try {
			return (Recipe<?>)method.get().invoke(info);
		}
		catch(ReflectiveOperationException | RuntimeException e) {
			return null;
		}
	}

	/** True if an NBT-aware ingredient of the recipe accepts both the pattern's stack and the offered one. */
	public static boolean accepts(IPackageRecipeInfo info, ItemStack pattern, ItemStack offered) {
		Recipe<?> recipe = recipeOf(info);
		if(recipe == null) {
			return false;
		}
		try {
			for(Ingredient ingredient : recipe.getIngredients()) {
				if(ingredient != null && !ingredient.isEmpty() && !ingredient.isSimple()
						&& ingredient.test(pattern) && ingredient.test(offered)) {
					return true;
				}
			}
		}
		catch(RuntimeException e) {
			Diagnostics.once("could not check recipe {}: {}", recipe.getId(), e.toString());
		}
		return false;
	}
}
