package knozy.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.util.MiscHelper;
import knozy.packagedexactinputs.util.ExactInputs;
import knozy.packagedexactinputs.util.UseOtherItems;

/** The Packager's disjoint mode matches through removeExactSet; accept extra data while it is lenient. */
@Mixin(value = MiscHelper.class, remap = false)
public abstract class MiscHelperMixin {

	@WrapOperation(method = "removeExactSet", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameComponents(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean pei$partial(ItemStack required, ItemStack offered, Operation<Boolean> original) {
		if(UseOtherItems.LENIENT.get()) {
			return ExactInputs.matches(required, offered);
		}
		return original.call(required, offered);
	}
}
