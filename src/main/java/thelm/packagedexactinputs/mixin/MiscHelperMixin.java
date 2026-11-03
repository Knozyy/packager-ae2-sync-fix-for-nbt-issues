package thelm.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.nbt.CompoundTag;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.util.MiscHelper;
import thelm.packagedexactinputs.util.UseOtherItems;

/** Saves and loads the "use other items" flag next to every serialized recipe. */
@Mixin(value = MiscHelper.class, remap = false)
public abstract class MiscHelperMixin {

	@Inject(method = "saveRecipe", at = @At("RETURN"))
	private void pei$saveFlag(CompoundTag nbt, IPackageRecipeInfo recipe, CallbackInfoReturnable<CompoundTag> cir) {
		if(UseOtherItems.get(recipe)) {
			cir.getReturnValue().putBoolean(UseOtherItems.KEY, true);
		}
	}

	@Inject(method = "loadRecipe", at = @At("RETURN"))
	private void pei$loadFlag(CompoundTag nbt, CallbackInfoReturnable<IPackageRecipeInfo> cir) {
		IPackageRecipeInfo recipe = cir.getReturnValue();
		if(recipe != null && nbt.getBoolean(UseOtherItems.KEY)) {
			UseOtherItems.set(recipe, true);
		}
	}
}
