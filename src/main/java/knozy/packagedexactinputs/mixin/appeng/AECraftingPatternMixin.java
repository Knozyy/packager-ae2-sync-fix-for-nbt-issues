package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AECraftingPattern;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.Level;
import knozy.packagedexactinputs.util.ExactInputs;

/**
 * AE2 crafting patterns only take the exact stack they were encoded with (or, with "Allow
 * Substitutions", one that crafts exactly the stored output), both in the plan and in the Molecular
 * Assembler. A pattern made from JEI keeps tags like Iron Jetpacks' Throttle:1.0d that a real
 * jetpack does not have, so the plan says "Missing".
 *
 * For a stored stack of the same item, run the recipe: put it in the slot, and accept it if the
 * recipe still matches AND crafts the pattern's output, or that output with extra NBT (a Mekanism
 * machine with upgrades gives a factory with those upgrades). The Assembler checks the same thing,
 * so an accepted item can never jam it.
 */
@Mixin(value = AECraftingPattern.class, remap = false)
public abstract class AECraftingPatternMixin {

	@Shadow
	@Final
	public boolean canSubstitute;

	@Shadow
	@Final
	private CraftingRecipe recipe;

	@Shadow
	@Final
	private CraftingContainer testFrame;

	@Shadow
	@Final
	private GenericStack[] sparseInputs;

	@Shadow
	@Final
	private ItemStack output;

	/**
	 * The Molecular Assembler's result. AE2 hands out the pattern's stored output without running the
	 * recipe, which would wipe whatever the recipe carries over from the real inputs (the upgrades
	 * of a Mekanism machine). Run the recipe on what is actually in the grid and hand that out when
	 * it is the pattern's output plus extra NBT; CraftingCpuLogicMixin makes the job count it.
	 */
	@Inject(method = "assemble", at = @At("RETURN"), cancellable = true)
	private void pei$realOutput(Container container, Level level, CallbackInfoReturnable<ItemStack> cir) {
		// Only the plain branch returns the stored output itself; special recipes already ran.
		if(cir.getReturnValue() != output || output.isEmpty() || level == null || recipe == null
				|| !(container instanceof CraftingContainer grid)) {
			return;
		}
		try {
			if(!recipe.matches(grid, level)) {
				return;
			}
			ItemStack made = recipe.assemble(grid, level.registryAccess());
			if(!ItemStack.matches(output, made) && ExactInputs.sameOrRicher(output, made)) {
				cir.setReturnValue(made);
			}
		}
		catch(RuntimeException e) {
			// Keep the pattern's output.
		}
	}

	@Inject(method = "isItemValid", at = @At("RETURN"), cancellable = true)
	private void pei$sameItemByRecipe(int slot, AEItemKey key, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() || key == null || level == null || recipe == null
				|| slot < 0 || slot >= sparseInputs.length || sparseInputs[slot] == null
				|| !(sparseInputs[slot].what() instanceof AEItemKey wanted) || wanted.getItem() != key.getItem()) {
			return;
		}
		boolean ok;
		synchronized(testFrame) {
			ItemStack previous = testFrame.removeItemNoUpdate(slot);
			try {
				testFrame.setItem(slot, key.toStack());
				ok = recipe.matches(testFrame, level)
						&& ExactInputs.sameOrRicher(output, recipe.assemble(testFrame, level.registryAccess()));
			}
			catch(RuntimeException e) {
				ok = false;
			}
			finally {
				testFrame.setItem(slot, previous);
			}
		}
		if(ok) {
			cir.setReturnValue(true);
		}
	}
}
