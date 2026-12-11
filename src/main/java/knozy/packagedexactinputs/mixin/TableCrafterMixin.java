package knozy.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.blakebr0.extendedcrafting.api.TableCraftingInput;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import knozy.packagedexactinputs.util.ExactInputs;
import thelm.packagedexcrafting.block.entity.*;

/**
 * Fills the crafter's matrix from the real items instead of the pattern's copies.
 * The table crafters read their matrix through TableCraftingInput#getItem.
 */
@Mixin(value = {BasicCrafterBlockEntity.class, AdvancedCrafterBlockEntity.class, EliteCrafterBlockEntity.class, UltimateCrafterBlockEntity.class}, remap = false)
public abstract class TableCrafterMixin {

	@Unique
	private List<ItemStack> pei$slots;

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"))
	private void pei$prepare(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = ExactInputs.fillMatrix(recipeInfo, stacks);
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Lcom/blakebr0/extendedcrafting/api/TableCraftingInput;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack pei$substitute(TableCraftingInput matrix, int slot, Operation<ItemStack> original) {
		return ExactInputs.slotOr(pei$slots, slot, original.call(matrix, slot));
	}

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z", at = @At("RETURN"))
	private void pei$cleanup(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = null;
	}
}
