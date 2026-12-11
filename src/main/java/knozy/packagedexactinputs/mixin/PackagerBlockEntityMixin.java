package knozy.packagedexactinputs.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.block.entity.BaseBlockEntity;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedauto.block.entity.PackagerExtensionBlockEntity;
import thelm.packagedauto.util.MiscHelper;
import knozy.packagedexactinputs.util.ExactInputs;
import knozy.packagedexactinputs.util.PendingInputs;
import knozy.packagedexactinputs.util.UseOtherItems;

/**
 * Covers the Packager and the Packager Extension (and their AE2 subclasses): both share the same
 * slot layout and logic.
 */
@Mixin(value = {PackagerBlockEntity.class, PackagerExtensionBlockEntity.class}, remap = false)
public abstract class PackagerBlockEntityMixin {

	// remap = false is required here: a mixin with two targets may not have remappable members, and
	// without it Mixin drops this whole mixin at startup ("Found a remappable @Shadow annotation").
	@Shadow(remap = false)
	public IPackagePattern currentPattern;

	@Unique
	private List<ItemStack> pei$before;

	/**
	 * Every place that matches the slots against a pattern reads that pattern's inputs first.
	 * When its recipe has "use other items" on, make the matching that follows accept extra data.
	 */
	@WrapOperation(method = {"isInputValid", "getPattern", "finishProcess"}, at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackagePattern;getInputs()Ljava/util/List;"))
	private List<ItemStack> pei$lenient(IPackagePattern pattern, Operation<List<ItemStack>> original) {
		UseOtherItems.LENIENT.set(UseOtherItems.get(pattern.getRecipeInfo()));
		return original.call(pattern);
	}

	@Inject(method = {"isInputValid", "getPattern", "finishProcess"}, at = @At("RETURN"))
	private void pei$strict(CallbackInfo ci) {
		UseOtherItems.LENIENT.set(false);
	}

	@Inject(method = "finishProcess", at = @At("HEAD"))
	private void pei$snapshot(CallbackInfo ci) {
		BaseBlockEntity self = (BaseBlockEntity)(Object)this;
		pei$before = new ArrayList<>();
		for(ItemStack stack : self.getItemHandler().getStacks().subList(0, 9)) {
			pei$before.add(stack.copy());
		}
	}

	@Inject(method = "finishProcess", at = @At("TAIL"))
	private void pei$record(CallbackInfo ci) {
		BaseBlockEntity self = (BaseBlockEntity)(Object)this;
		List<ItemStack> before = pei$before;
		pei$before = null;
		IPackagePattern pattern = currentPattern;
		if(before == null || pattern == null || !UseOtherItems.get(pattern.getRecipeInfo())) {
			return;
		}
		List<ItemStack> after = self.getItemHandler().getStacks().subList(0, 9);
		List<ItemStack> consumed = ExactInputs.consumed(before, after, pattern.getInputs());
		if(consumed.isEmpty()) {
			return;
		}
		if(pei$isAE()) {
			// The package goes into an AE2 network, which must see it with its plain components.
			PendingInputs.push(pattern.getRecipeInfo(), pattern.getIndex(), consumed);
			return;
		}
		ItemStack output = self.getItemHandler().getStackInSlot(9);
		// canStart only allows an empty output slot, so a single fresh package is expected here.
		if(output.isEmpty() || output.getCount() != 1 || !MiscHelper.INSTANCE.isPackage(output) || self.getLevel() == null) {
			return;
		}
		ExactInputs.write(output, consumed, self.getLevel().registryAccess());
	}

	/**
	 * Packages that carry different real items must not merge into one stack,
	 * so with "use other items" on, only start a new package when the output slot is empty.
	 * AE2 packagers keep the real items aside instead, so their packages may stack.
	 */
	@Inject(method = "canStart", at = @At("RETURN"), cancellable = true)
	private void pei$noStacking(CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() && currentPattern != null && UseOtherItems.get(currentPattern.getRecipeInfo()) && !pei$isAE()) {
			BaseBlockEntity self = (BaseBlockEntity)(Object)this;
			if(!self.getItemHandler().getStackInSlot(9).isEmpty()) {
				cir.setReturnValue(false);
			}
		}
	}

	@Unique
	private boolean pei$isAE() {
		// By name, so this works without AE2 installed.
		return getClass().getName().startsWith("thelm.packagedauto.integration.appeng.");
	}
}
