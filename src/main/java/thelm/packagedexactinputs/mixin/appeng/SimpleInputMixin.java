package thelm.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageItem;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.recipe.SimpleInput;
import thelm.packagedexactinputs.util.Diagnostics;
import thelm.packagedexactinputs.util.ExactInputs;
import thelm.packagedexactinputs.util.RecipeIngredients;

/**
 * AE2 only lets a pattern input use a stored item whose key passes isValid, and PackagedAuto
 * demands the exact NBT there. That is why crafting plans said "Missing" for a jetpack with an
 * extra Hover tag or a factory with upgrades. Accept any stack of the same item that carries at
 * least the pattern's NBT ("weak NBT"), for every pattern. Packages stay exact: their NBT is the
 * recipe itself, and a partial match could take another recipe's package.
 */
@Mixin(value = SimpleInput.class, remap = false)
public abstract class SimpleInputMixin {

	@Shadow
	@Final
	private IPackageRecipeInfo recipe;

	@Shadow
	@Final
	private GenericStack[] template;

	@Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
	private void pei$partial(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(!(input instanceof AEItemKey offered) || !(template[0].what() instanceof AEItemKey wanted)) {
			return;
		}
		if(offered.getItem() != wanted.getItem() || wanted.getItem() instanceof IPackageItem) {
			return;
		}
		if(offered.equals(wanted)) {
			cir.setReturnValue(true);
			return;
		}
		String why;
		if(ExactInputs.hasPatternNbt(wanted.getTag(), offered.getTag())) {
			why = "has the pattern's NBT";
		}
		else if(RecipeIngredients.accepts(recipe, wanted.toStack(), offered.toStack())) {
			why = "the recipe's ingredient takes it";
		}
		else {
			why = null;
		}
		Diagnostics.once("isValid {} for {}: pattern NBT {} / stored NBT {}{}",
				why != null ? "ACCEPTS" : "rejects", wanted.getId(), wanted.getTag(), offered.getTag(),
				why != null ? " (" + why + ")" : "");
		cir.setReturnValue(why != null);
	}
}
