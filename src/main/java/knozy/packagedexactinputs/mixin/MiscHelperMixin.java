package knozy.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.util.MiscHelper;
import knozy.packagedexactinputs.util.ExactInputs;

@Mixin(value = MiscHelper.class, remap = false)
public abstract class MiscHelperMixin {

	/** The Packager's disjoint mode matches through here; accept extra NBT while it is lenient. */
	@WrapOperation(method = "removeExactSet", at = @At(value = "INVOKE", remap = true,
			target = "Lnet/minecraft/world/item/ItemStack;isSameItemSameTags(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z"))
	private boolean pei$partial(ItemStack required, ItemStack offered, Operation<Boolean> original) {
		if(ExactInputs.LENIENT.get()) {
			return ExactInputs.matches(required, offered);
		}
		return original.call(required, offered);
	}
}
