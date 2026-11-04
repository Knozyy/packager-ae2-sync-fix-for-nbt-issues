package thelm.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.util.MiscHelper;
import thelm.packagedexactinputs.util.ExactInputs;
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

	/**
	 * load() rebuilds the recipe's patterns, and each pattern snapshots the recipe into its package
	 * item. The flag must be on before that, or AE2 decodes those packages into recipes without it.
	 */
	@WrapOperation(method = "loadRecipe", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackageRecipeInfo;load(Lnet/minecraft/nbt/CompoundTag;)V"))
	private void pei$flagBeforeLoad(IPackageRecipeInfo recipe, CompoundTag nbt, Operation<Void> original) {
		if(nbt.getBoolean(UseOtherItems.KEY)) {
			UseOtherItems.set(recipe, true);
		}
		original.call(recipe, nbt);
	}

	@Inject(method = "loadRecipe", at = @At("RETURN"))
	private void pei$loadFlag(CompoundTag nbt, CallbackInfoReturnable<IPackageRecipeInfo> cir) {
		IPackageRecipeInfo recipe = cir.getReturnValue();
		if(recipe != null && nbt.getBoolean(UseOtherItems.KEY)) {
			UseOtherItems.set(recipe, true);
		}
	}

	/** The Packager's disjoint mode matches through here; accept extra NBT while it is lenient. */
	@WrapOperation(method = "removeExactSet", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameTags(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean pei$partial(ItemStack required, ItemStack offered, Operation<Boolean> original) {
		if(UseOtherItems.LENIENT.get()) {
			return ExactInputs.matches(required, offered);
		}
		return original.call(required, offered);
	}
}
