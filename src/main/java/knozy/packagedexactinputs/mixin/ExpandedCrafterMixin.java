package knozy.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import com.blakebr0.extendedcrafting.api.TableCraftingInput;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import thelm.packagedauto.api.IPackageRecipeInfo;
import knozy.packagedexactinputs.util.ExactInputs;

/**
 * Same as TableCrafterMixin for the Extended Crafting: Expanded add-ons (Epic and Legendary crafters).
 * They are optional and may read their matrix either way, so the targets are named by string, the
 * mixin is @Pseudo and each substitution is optional.
 */
@Pseudo
@Mixin(targets = {
		"thelm.packagedexexcrafting.block.entity.EpicCrafterBlockEntity",
		"thelm.packagedexexexcrafting.block.entity.LegendaryCrafterBlockEntity"
}, remap = false)
public abstract class ExpandedCrafterMixin {

	@Unique
	private List<ItemStack> pei$slots;

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At("HEAD"), require = 0)
	private void pei$prepare(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = ExactInputs.fillMatrix(recipeInfo, stacks);
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Lcom/blakebr0/extendedcrafting/api/TableCraftingInput;getItem(I)Lnet/minecraft/world/item/ItemStack;"), require = 0)
	private ItemStack pei$substituteTable(TableCraftingInput matrix, int slot, Operation<ItemStack> original) {
		return ExactInputs.slotOr(pei$slots, slot, original.call(matrix, slot));
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/CraftingInput;getItem(I)Lnet/minecraft/world/item/ItemStack;"), require = 0)
	private ItemStack pei$substitute(CraftingInput matrix, int slot, Operation<ItemStack> original) {
		return ExactInputs.slotOr(pei$slots, slot, original.call(matrix, slot));
	}

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At("RETURN"), require = 0)
	private void pei$cleanup(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = null;
	}
}
