package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.pattern.AESmithingTablePattern;
import net.minecraft.world.level.Level;

/** The plan side of AESmithingPatternMixin, like AECraftingInputMixin for crafting patterns. */
@Mixin(targets = "appeng.crafting.pattern.AESmithingTablePattern$Input", remap = false)
public abstract class AESmithingInputMixin {

	@Shadow
	@Final
	private int gridSlot;

	@Shadow
	@Final
	private GenericStack[] possibleInputs;

	/** The enclosing pattern (javac's synthetic outer-instance field). */
	@Shadow
	@Final
	AESmithingTablePattern this$0;

	@Inject(method = "isValid", at = @At("RETURN"), cancellable = true)
	private void pei$sameItemByRecipe(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() || !(input instanceof AEItemKey key) || possibleInputs.length == 0
				|| !(possibleInputs[0].what() instanceof AEItemKey wanted) || wanted.getItem() != key.getItem()) {
			return;
		}
		if(this$0.isItemValid(gridSlot, key, level)) {
			cir.setReturnValue(true);
		}
	}
}
