package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.recipe.SimpleInput;
import thelm.packagedauto.util.MiscHelper;
import knozy.packagedexactinputs.util.ExactInputs;
import knozy.packagedexactinputs.util.InputMemory;
import knozy.packagedexactinputs.util.RecipeIngredients;

/**
 * AE2 only lets a pattern input use a stored item whose key passes isValid, and PackagedAuto
 * demands the exact components there, so crafting plans said "Missing" for a jetpack with an extra Hover
 * flag or a factory with upgrades. Accept a stack of the same item when it carries at least the
 * pattern's data ("weak components", ExactInputs#matches), or when a data-aware ingredient of the
 * pattern's recipe takes it (RecipeIngredients). Packages stay exact: their data is the recipe
 * itself, and a partial match could take another recipe's package.
 *
 * AE2 asks this for every stored variant of the item on every dispatch attempt, so a craft waiting
 * for a machine repeats the same questions each tick. The answers are kept for a while (InputMemory).
 */
@Mixin(value = SimpleInput.class, remap = false)
public abstract class SimpleInputMixin {

	@Shadow
	@Final
	private IPackageRecipeInfo recipe;

	@Shadow
	@Final
	private GenericStack[] template;

	/** Volatile: AE2 plans on its own threads while the server thread dispatches. */
	@Unique
	private volatile InputMemory pei$memory;

	@Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
	private void pei$partial(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(!(input instanceof AEItemKey offered) || !(template[0].what() instanceof AEItemKey wanted)) {
			return;
		}
		if(offered.getItem() != wanted.getItem() || MiscHelper.INSTANCE.isPackage(wanted.getReadOnlyStack())) {
			return;
		}
		if(offered.equals(wanted)) {
			cir.setReturnValue(true);
			return;
		}
		// No level (AEInputs#withValidVariants) means no clock to expire answers with.
		InputMemory memory = null;
		if(level != null) {
			memory = InputMemory.at(pei$memory, level.getGameTime());
			pei$memory = memory;
			Boolean known = memory.answers().get(offered);
			if(known != null) {
				cir.setReturnValue(known);
				return;
			}
		}
		boolean answer = ExactInputs.matches(wanted.getReadOnlyStack(), offered.getReadOnlyStack())
				|| RecipeIngredients.accepts(recipe, wanted.toStack(), offered.toStack());
		if(memory != null) {
			memory.answers().put(offered, answer);
		}
		cir.setReturnValue(answer);
	}
}
