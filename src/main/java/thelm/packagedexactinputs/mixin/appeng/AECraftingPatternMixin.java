package thelm.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AECraftingPattern;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.Level;
import thelm.packagedexactinputs.util.Diagnostics;

/**
 * AE2 crafting patterns encoded without "Allow Substitutions" only take the exact stack they were
 * encoded with, both in the plan and in the Molecular Assembler. A pattern made from JEI keeps tags
 * like Iron Jetpacks' Throttle:1.0d that a real jetpack does not have, so the plan says "Missing".
 *
 * For a stored stack of the same item, run AE2's own substitution check anyway: put it in the slot,
 * and accept it only if the recipe still matches AND crafts exactly the pattern's output. The
 * Assembler checks the same thing, so an accepted item can never jam it or change the result.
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

	@Inject(method = "isItemValid", at = @At("RETURN"), cancellable = true)
	private void pei$sameItemByRecipe(int slot, AEItemKey key, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() || canSubstitute || key == null || level == null || recipe == null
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
						&& ItemStack.matches(output, recipe.assemble(testFrame, level.registryAccess()));
			}
			catch(RuntimeException e) {
				ok = false;
			}
			finally {
				testFrame.setItem(slot, previous);
			}
		}
		Diagnostics.once("AE2 crafting pattern {} for {}: pattern NBT {} / stored NBT {}",
				ok ? "ACCEPTS (recipe makes the same output)" : "rejects (recipe or output differs)",
				wanted.getId(), wanted.getTag(), key.getTag());
		if(ok) {
			cir.setReturnValue(true);
		}
	}
}
