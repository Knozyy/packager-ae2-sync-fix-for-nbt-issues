package thelm.packagedexactinputs.mixin.appeng;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.entity.UnpackagerBlockEntity;
import thelm.packagedauto.integration.appeng.blockentity.AEUnpackagerBlockEntity;
import thelm.packagedexactinputs.util.IActualInputsTracker;
import thelm.packagedexactinputs.util.PendingInputs;
import thelm.packagedexactinputs.util.UseOtherItems;

/**
 * The ME Unpackager never receives the packages themselves: AE2 consumes them and only tells it the
 * recipe. Hand its tracker the real items that were queued when those packages were made.
 */
@Mixin(value = AEUnpackagerBlockEntity.class, remap = false)
public abstract class AEUnpackagerMixin {

	@WrapOperation(method = "pushPattern", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/block/entity/UnpackagerBlockEntity$PackageTracker;fillRecipe(Lthelm/packagedauto/api/IPackageRecipeInfo;)V"))
	private void pei$fill(UnpackagerBlockEntity.PackageTracker tracker, IPackageRecipeInfo recipe, Operation<Void> original) {
		original.call(tracker, recipe);
		if(!UseOtherItems.get(recipe)) {
			return;
		}
		List<List<ItemStack>> parts = PendingInputs.pollAll(recipe);
		if(parts != null) {
			for(int i = 0; i < parts.size(); ++i) {
				if(parts.get(i) != null) {
					((IActualInputsTracker)tracker).pei$getActual().put(i, parts.get(i));
				}
			}
		}
	}
}
