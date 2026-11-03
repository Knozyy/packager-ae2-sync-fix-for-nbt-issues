package thelm.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedexactinputs.util.ExactInputs;
import thelm.packagedexcrafting.block.entity.*;
import thelm.packagedexcrafting.recipe.IEnderPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.IFluxPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.ITablePackageRecipeInfo;

/**
 * Fills the crafter's matrix from the real items instead of the pattern's copies.
 * Every targeted class declares the same acceptPackage and reads the matrix through Container#getItem.
 */
@Mixin({
		BasicCrafterBlockEntity.class, AdvancedCrafterBlockEntity.class, EliteCrafterBlockEntity.class,
		UltimateCrafterBlockEntity.class, EnderCrafterBlockEntity.class, FluxCrafterBlockEntity.class
})
public abstract class TableCrafterMixin {

	@Unique
	private List<ItemStack> pei$slots;

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At("HEAD"), remap = false)
	private void pei$prepare(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		Container matrix = null;
		if(recipeInfo instanceof ITablePackageRecipeInfo r) {
			matrix = r.getMatrix();
		}
		else if(recipeInfo instanceof IEnderPackageRecipeInfo r) {
			matrix = r.getMatrix();
		}
		else if(recipeInfo instanceof IFluxPackageRecipeInfo r) {
			matrix = r.getMatrix();
		}
		pei$slots = matrix == null ? null : ExactInputs.fillSlots(matrix, stacks);
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;getItem(I)Lnet/minecraft/world/item/ItemStack;"), remap = false)
	private ItemStack pei$substitute(Container container, int slot, Operation<ItemStack> original) {
		ItemStack stack = original.call(container, slot);
		if(pei$slots != null && slot < pei$slots.size() && !stack.isEmpty()) {
			return pei$slots.get(slot);
		}
		return stack;
	}

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At("RETURN"), remap = false)
	private void pei$cleanup(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = null;
	}
}
