package knozy.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.inventory.EncoderPatternItemHandler;
import knozy.packagedexactinputs.util.IUseOtherItemsHolder;
import knozy.packagedexactinputs.util.UseOtherItems;

/** Holds the per-pattern flag chosen in the Encoder and applies it to the recipe it builds. */
@Mixin(value = EncoderPatternItemHandler.class, remap = false)
public abstract class EncoderPatternItemHandlerMixin implements IUseOtherItemsHolder {

	@Shadow
	public IPackageRecipeInfo recipeInfo;

	@Unique
	private boolean pei$use = true;

	@Override
	public boolean pei$get() {
		return pei$use;
	}

	@Override
	public void pei$set(boolean value) {
		if(value != pei$use) {
			pei$use = value;
			// updateRecipeInfo keeps an equal recipe, so drop it to rebuild with the new flag.
			recipeInfo = null;
		}
	}

	@Inject(method = "load", at = @At("HEAD"))
	private void pei$load(CompoundTag nbt, CallbackInfo ci) {
		pei$use = UseOtherItems.read(nbt);
	}

	@Inject(method = "save", at = @At("TAIL"))
	private void pei$save(CompoundTag nbt, CallbackInfo ci) {
		nbt.putBoolean(UseOtherItems.KEY, pei$use);
	}

	/** The flag must be on the recipe before it builds its patterns, which snapshot it into the package items. */
	@WrapOperation(method = "updateRecipeInfo", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackageRecipeInfo;generateFromStacks(Ljava/util/List;Ljava/util/List;Lnet/minecraft/world/level/Level;)V"))
	private void pei$flagRecipe(IPackageRecipeInfo info, List<ItemStack> input, List<ItemStack> output, Level level, Operation<Void> original) {
		UseOtherItems.set(info, pei$use);
		original.call(info, input, output, level);
	}

	/** Loading a saved recipe into the slot restores its flag; clearing the slot resets it to on. */
	@Inject(method = "setRecipe", at = @At("HEAD"))
	private void pei$setRecipe(Int2ObjectMap<ItemStack> map, CallbackInfo ci) {
		Boolean pending = UseOtherItems.PENDING.get();
		UseOtherItems.PENDING.remove();
		if(map == null) {
			pei$set(true);
		}
		else if(pending != null) {
			pei$set(pending);
		}
	}
}
