package thelm.packagedexactinputs.mixin.appeng;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageCraftingMachine;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.blockentity.AEPackagingProviderBlockEntity;
import thelm.packagedauto.integration.appeng.recipe.DirectCraftingPatternDetails;
import thelm.packagedauto.integration.appeng.recipe.PackageCraftingPatternDetails;
import thelm.packagedauto.integration.appeng.recipe.RecipeCraftingPatternDetails;
import thelm.packagedexactinputs.util.AEInputs;
import thelm.packagedexactinputs.util.ExactInputs;
import thelm.packagedexactinputs.util.PendingInputs;
import thelm.packagedexactinputs.util.UseOtherItems;

/**
 * The ME Packaging Provider works without physical packages and always gives machines the pattern's
 * inputs. With "use other items" on:
 * - packaging patterns queue the real items AE2 sent, for the package they stand for;
 * - direct patterns give the machine the real items AE2 sent;
 * - unpackaging patterns give the machine the real items queued for their packages.
 */
@Mixin(value = AEPackagingProviderBlockEntity.class, remap = false)
public abstract class AEPackagingProviderMixin {

	/** Real items for the machine during this push, or null to keep the pattern's inputs. */
	@Unique
	private List<ItemStack> pei$stacks;
	/** Queue entries taken for this push, put back if it does not go through. */
	@Unique
	private List<List<ItemStack>> pei$polled;
	@Unique
	private IPackageRecipeInfo pei$polledRecipe;

	@Inject(method = "pushPattern", at = @At("HEAD"))
	private void pei$prepare(IPatternDetails patternDetails, KeyCounter[] inputHolder, CallbackInfoReturnable<Boolean> cir) {
		pei$stacks = null;
		pei$polled = null;
		pei$polledRecipe = null;
		if(patternDetails instanceof DirectCraftingPatternDetails direct && UseOtherItems.get(direct.recipe)) {
			pei$stacks = ExactInputs.align(direct.recipe.getInputs(), AEInputs.toStacks(inputHolder));
		}
		else if(patternDetails instanceof RecipeCraftingPatternDetails unpack && UseOtherItems.get(unpack.recipe)
				&& unpack.recipe.getRecipeType().hasMachine()) {
			List<List<ItemStack>> parts = PendingInputs.pollAll(unpack.recipe);
			if(parts != null) {
				pei$polled = parts;
				pei$polledRecipe = unpack.recipe;
				pei$stacks = PendingInputs.flatten(unpack.recipe, parts);
			}
		}
	}

	@WrapOperation(method = "pushPattern", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackageCraftingMachine;acceptPackage(Lthelm/packagedauto/api/IPackageRecipeInfo;Ljava/util/List;Lnet/minecraft/core/Direction;Z)Z"))
	private boolean pei$passExactInputs(IPackageCraftingMachine machine, IPackageRecipeInfo recipe, List<ItemStack> stacks, Direction direction, boolean blocking, Operation<Boolean> original) {
		if(pei$stacks != null) {
			stacks = pei$stacks.stream().map(ItemStack::copy).toList();
		}
		return original.call(machine, recipe, stacks, direction, blocking);
	}

	@Inject(method = "pushPattern", at = @At("RETURN"))
	private void pei$finish(IPatternDetails patternDetails, KeyCounter[] inputHolder, CallbackInfoReturnable<Boolean> cir) {
		boolean pushed = cir.getReturnValueZ();
		if(pei$polled != null && !pushed) {
			PendingInputs.pushBackAll(pei$polledRecipe, pei$polled);
		}
		if(pushed && patternDetails instanceof PackageCraftingPatternDetails pkg) {
			IPackagePattern pattern = pkg.pattern;
			if(UseOtherItems.get(pattern.getRecipeInfo())) {
				PendingInputs.push(pattern.getRecipeInfo(), pattern.getIndex(),
						ExactInputs.align(pattern.getInputs(), AEInputs.toStacks(inputHolder)));
			}
		}
		pei$stacks = null;
		pei$polled = null;
		pei$polledRecipe = null;
	}
}
