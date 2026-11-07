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
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;
import thelm.packagedexactinputs.util.Diagnostics;

/**
 * AE2's own processing patterns (Pattern Provider) only take the exact NBT they were encoded with.
 * Give them the same "weak NBT" rule as PackagedAuto patterns: a stored stack of the same item that
 * carries at least the pattern's NBT. The machine gets the real item and its own recipe decides.
 * (AE2 crafting patterns already have this through "Allow Substitutions", checked by the recipe.)
 */
@Mixin(targets = "appeng.crafting.pattern.AEProcessingPattern$Input", remap = false)
public abstract class AEProcessingInputMixin {

	@Shadow
	@Final
	private GenericStack[] template;

	@Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
	private void pei$weakNbt(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(!(input instanceof AEItemKey offered) || !(template[0].what() instanceof AEItemKey wanted)
				|| offered.getItem() != wanted.getItem() || offered.equals(wanted)) {
			return;
		}
		boolean ok = wanted.getTag() == null || NbtUtils.compareNbt(wanted.getTag(), offered.getTag(), true);
		Diagnostics.once("AE2 processing pattern isValid {} for {}: pattern NBT {} / stored NBT {}",
				ok ? "ACCEPTS" : "rejects", wanted.getId(), wanted.getTag(), offered.getTag());
		if(ok) {
			cir.setReturnValue(true);
		}
	}
}
