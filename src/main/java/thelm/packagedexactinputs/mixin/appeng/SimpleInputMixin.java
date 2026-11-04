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
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.recipe.SimpleInput;
import thelm.packagedexactinputs.util.UseOtherItems;

/**
 * AE2 only lets a pattern input use a stored item whose key passes isValid, and PackagedAuto
 * demands the exact NBT there. That is why crafting plans said "Missing" for a jetpack with an
 * extra Hover tag or a factory with upgrades. With "use other items" on, accept any stack of the
 * same item that carries at least the pattern's NBT.
 */
@Mixin(value = SimpleInput.class, remap = false)
public abstract class SimpleInputMixin {

	@Shadow
	@Final
	private IPackageRecipeInfo recipe;

	@Shadow
	@Final
	private GenericStack[] template;

	@Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
	private void pei$partial(AEKey input, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(UseOtherItems.get(recipe) && input instanceof AEItemKey offered && template[0].what() instanceof AEItemKey wanted) {
			cir.setReturnValue(offered.getItem() == wanted.getItem() &&
					(wanted.getTag() == null || NbtUtils.compareNbt(wanted.getTag(), offered.getTag(), true)));
		}
	}
}
