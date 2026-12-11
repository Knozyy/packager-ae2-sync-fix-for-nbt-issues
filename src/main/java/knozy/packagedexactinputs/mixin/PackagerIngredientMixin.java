package knozy.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import knozy.packagedexactinputs.util.UseOtherItems;
import knozy.packagedexactinputs.util.WeakComponentIngredient;

/**
 * The Packager (and its extension, which uses the same method) matches data-carrying pattern inputs
 * strictly; with "use other items" on, match them by ExactInputs#matches instead.
 */
@Mixin(value = PackagerBlockEntity.class, remap = false)
public abstract class PackagerIngredientMixin {

	@Inject(method = "getIngredient", at = @At("HEAD"), cancellable = true)
	private static void pei$partial(ItemStack stack, CallbackInfoReturnable<Ingredient> cir) {
		if(UseOtherItems.LENIENT.get() && !stack.isComponentsPatchEmpty()) {
			cir.setReturnValue(new WeakComponentIngredient(stack).toVanilla());
		}
	}
}
