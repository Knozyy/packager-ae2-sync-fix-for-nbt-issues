package knozy.packagedexactinputs.mixin.appeng;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import appeng.api.stacks.KeyCounter;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagerBlockEntity;
import knozy.packagedexactinputs.util.AEInputs;
import knozy.packagedexactinputs.util.ExactInputs;
import knozy.packagedexactinputs.util.UseOtherItems;

/**
 * The ME Packager fills its slots with copies of the pattern's inputs and drops what AE2 actually
 * sent. With "use other items" on, fill them with the real items instead (also for its extensions).
 */
@Mixin(value = AEPackagerBlockEntity.class, remap = false)
public abstract class AEPackagerMixin {

	@WrapOperation(method = "pushPattern", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackagePattern;getInputs()Ljava/util/List;"))
	private List<ItemStack> pei$realInputs(IPackagePattern pattern, Operation<List<ItemStack>> original,
			@Local(argsOnly = true) KeyCounter[] inputHolder) {
		List<ItemStack> inputs = original.call(pattern);
		if(UseOtherItems.get(pattern.getRecipeInfo())) {
			return ExactInputs.align(inputs, AEInputs.toStacks(inputHolder));
		}
		return inputs;
	}
}
