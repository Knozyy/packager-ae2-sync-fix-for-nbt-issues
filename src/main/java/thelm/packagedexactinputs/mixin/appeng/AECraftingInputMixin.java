package thelm.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AECraftingPattern;
import net.minecraft.world.level.Level;

/**
 * The plan side of AECraftingPatternMixin: without "Allow Substitutions" the input only asks for
 * the exact key. For another stack of the same item, ask the pattern's isItemValid, which now runs
 * the recipe check (same recipe, same output).
 */
@Mixin(targets = "appeng.crafting.pattern.AECraftingPattern$Input", remap = false)
public abstract class AECraftingInputMixin {

	@Shadow
	@Final
	private int slot;

	@Shadow
	@Final
	private GenericStack[] possibleInputs;

	/** The enclosing pattern (javac's synthetic outer-instance field). */
	@Shadow
	@Final
	AECraftingPattern this$0;

	@Inject(method = "isValid", at = @At("RETURN"), cancellable = true)
	private void pei$sameItemByRecipe(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() || !(input instanceof AEItemKey key) || possibleInputs.length == 0
				|| !(possibleInputs[0].what() instanceof AEItemKey wanted) || wanted.getItem() != key.getItem()) {
			return;
		}
		if(this$0.isItemValid(slot, key, level)) {
			cir.setReturnValue(true);
		}
	}
}
