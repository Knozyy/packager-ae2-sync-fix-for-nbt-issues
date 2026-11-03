package thelm.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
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

/**
 * Same as TableCrafterMixin for the Extended Crafting: Expanded add-ons (Epic and Legendary crafters).
 * They are optional, so the targets are named by string and the mixin is @Pseudo.
 */
@Pseudo
@Mixin(targets = {
		"thelm.packagedexexcrafting.block.entity.EpicCrafterBlockEntity",
		"thelm.packagedexexexcrafting.block.entity.LegendaryCrafterBlockEntity"
})
public abstract class ExpandedCrafterMixin {

	@Unique
	private List<ItemStack> pei$slots;

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At("HEAD"), remap = false)
	private void pei$prepare(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = ExactInputs.fillMatrix(recipeInfo, stacks);
	}

	@WrapOperation(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;getItem(I)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack pei$substitute(Container container, int slot, Operation<ItemStack> original) {
		return ExactInputs.slotOr(pei$slots, slot, original.call(container, slot));
	}

	@Inject(method = "acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;)Z",
			at = @At("RETURN"), remap = false)
	private void pei$cleanup(IPackageRecipeInfo recipeInfo, List<ItemStack> stacks, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		pei$slots = null;
	}
}
