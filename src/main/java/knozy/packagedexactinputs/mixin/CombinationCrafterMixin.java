package knozy.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import knozy.packagedexactinputs.util.ExactInputs;
import thelm.packagedexcrafting.block.entity.CombinationCrafterBlockEntity;
import thelm.packagedexcrafting.recipe.ICombinationPackageRecipeInfo;

/** Same idea as TableCrafterMixin, for the core item and the pedestal items. */
@Mixin(value = CombinationCrafterBlockEntity.class, remap = false)
public abstract class CombinationCrafterMixin {

	@Unique
	private List<ItemStack> pei$core;
	@Unique
	private List<ItemStack> pei$pedestals;

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"))
	private void pei$prepare(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$core = pei$pedestals = null;
		if(recipeInfo instanceof ICombinationPackageRecipeInfo r) {
			// One pool for both so a single real stack is never used twice.
			List<ItemStack> wanted = new java.util.ArrayList<>();
			wanted.add(r.getCoreInput());
			wanted.addAll(r.getPedestalInputs());
			List<ItemStack> filled = ExactInputs.fillList(wanted, stacks);
			pei$core = filled.subList(0, 1);
			pei$pedestals = filled.subList(1, filled.size());
		}
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Lthelm/packagedexcrafting/recipe/ICombinationPackageRecipeInfo;getCoreInput()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack pei$core(ICombinationPackageRecipeInfo recipe, Operation<ItemStack> original) {
		ItemStack stack = original.call(recipe);
		return pei$core != null && !stack.isEmpty() ? pei$core.get(0) : stack;
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
	private Object pei$pedestal(List<?> list, int index, Operation<Object> original) {
		Object value = original.call(list, index);
		if(pei$pedestals != null && list.size() == pei$pedestals.size() && value instanceof ItemStack stack && !stack.isEmpty()) {
			return pei$pedestals.get(index);
		}
		return value;
	}

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z", at = @At("RETURN"))
	private void pei$cleanup(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$core = pei$pedestals = null;
	}
}
