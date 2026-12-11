package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.world.level.Level;
import knozy.packagedexactinputs.util.AEInputs;

/**
 * AE2's own processing patterns (Pattern Provider) only take the exact components they were encoded with.
 * Give them the same "weak components" rule as PackagedAuto patterns: a stored stack of the same item that
 * carries at least the pattern's data. The machine gets the real item and its own recipe decides.
 * (AE2 crafting patterns already have this through "Allow Substitutions", checked by the recipe.)
 * AEProcessingPatternMixin makes the push hand these stacks over as well.
 */
@Mixin(targets = "appeng.crafting.pattern.AEProcessingPattern$Input", remap = false)
public abstract class AEProcessingInputMixin {

	@Shadow
	@Final
	private GenericStack[] template;

	@Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
	private void pei$weakNbt(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(AEInputs.isWeakVariant(template[0].what(), input)) {
			cir.setReturnValue(true);
		}
	}
}
