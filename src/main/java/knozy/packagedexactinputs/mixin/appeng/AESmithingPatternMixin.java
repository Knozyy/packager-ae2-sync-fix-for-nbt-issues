package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.crafting.pattern.AESmithingTablePattern;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Same as AECraftingPatternMixin, for AE2 smithing table patterns: without "Allow Substitutions"
 * they only take the exact stack. For a stack of the same item, accept it if the smithing recipe
 * still matches and makes exactly the pattern's output. The Molecular Assembler checks the same
 * isItemValid.
 */
@Mixin(value = AESmithingTablePattern.class, remap = false)
public abstract class AESmithingPatternMixin {

	@Shadow
	@Final
	private SmithingRecipe recipe;

	@Shadow
	@Final
	private ItemStack output;

	@Shadow
	@Final
	private AEItemKey template;

	@Shadow
	@Final
	private AEItemKey base;

	@Shadow
	@Final
	private AEItemKey addition;

	@Inject(method = "isItemValid", at = @At("RETURN"), cancellable = true)
	private void pei$sameItemByRecipe(int gridSlot, AEItemKey key, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() || key == null || level == null || recipe == null) {
			return;
		}
		AEItemKey wanted = gridSlot == 3 ? template : gridSlot == 4 ? base : gridSlot == 5 ? addition : null;
		if(wanted == null || wanted.getItem() != key.getItem()) {
			return;
		}
		boolean ok;
		try {
			SmithingRecipeInput test = new SmithingRecipeInput(
					(gridSlot == 3 ? key : template).toStack(),
					(gridSlot == 4 ? key : base).toStack(),
					(gridSlot == 5 ? key : addition).toStack());
			ok = recipe.matches(test, level) && ItemStack.matches(output, recipe.assemble(test, level.registryAccess()));
		}
		catch(RuntimeException e) {
			ok = false;
		}
		if(ok) {
			cir.setReturnValue(true);
		}
	}
}
