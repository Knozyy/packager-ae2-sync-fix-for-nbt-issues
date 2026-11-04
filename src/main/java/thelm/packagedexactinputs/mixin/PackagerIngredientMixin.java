package thelm.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.PartialNBTIngredient;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedexactinputs.util.UseOtherItems;

/** The Packager matches NBT pattern inputs strictly; with "use other items" on, match them partially. */
@Mixin(value = PackagerBlockEntity.class, remap = false)
public abstract class PackagerIngredientMixin {

	@Inject(method = "getIngredient", at = @At("HEAD"), cancellable = true)
	private static void pei$partial(ItemStack stack, CallbackInfoReturnable<Ingredient> cir) {
		if(UseOtherItems.LENIENT.get() && stack.hasTag()) {
			cir.setReturnValue(PartialNBTIngredient.of(stack.getItem(), stack.getTag()));
		}
	}
}
