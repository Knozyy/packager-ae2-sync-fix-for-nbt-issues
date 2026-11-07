package knozy.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageCraftingMachine;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.entity.UnpackagerBlockEntity;
import knozy.packagedexactinputs.util.IActualInputsTracker;

@Mixin(value = UnpackagerBlockEntity.class, remap = false)
public abstract class UnpackagerBlockEntityMixin {

	/**
	 * The Unpackager normally hands machines the pattern's inputs. When every received package
	 * carried its real items, hand those over instead.
	 */
	@WrapOperation(method = "emptyTrackers", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackageCraftingMachine;acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;Z)Z"))
	private boolean pei$passExactInputs(IPackageCraftingMachine machine, IPackageRecipeInfo recipe, List<ItemStack> stacks, Direction direction, boolean blocking, Operation<Boolean> original) {
		UnpackagerBlockEntity self = (UnpackagerBlockEntity)(Object)this;
		for(UnpackagerBlockEntity.PackageTracker tracker : self.trackers) {
			if(tracker.recipe == recipe) {
				List<ItemStack> exact = ((IActualInputsTracker)tracker).pei$collect();
				if(exact != null) {
					stacks = exact;
				}
				break;
			}
		}
		return original.call(machine, recipe, stacks, direction, blocking);
	}
}
