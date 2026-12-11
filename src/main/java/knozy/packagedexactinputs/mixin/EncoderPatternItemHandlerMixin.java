package knozy.packagedexactinputs.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.block.entity.EncoderBlockEntity;
import thelm.packagedauto.inventory.EncoderPatternItemHandler;
import knozy.packagedexactinputs.util.IUseOtherItemsHolder;
import knozy.packagedexactinputs.util.UseOtherItems;

/**
 * Holds the per-pattern flag chosen in the Encoder (saved with the slot, so the client sees it)
 * and applies it to each new recipe the slot builds.
 */
@Mixin(value = EncoderPatternItemHandler.class, remap = false)
public abstract class EncoderPatternItemHandlerMixin implements IUseOtherItemsHolder {

	@Unique
	private static final String PEI_KEY = "UseOtherItems";

	@Shadow
	@Final
	public EncoderBlockEntity blockEntity;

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
			// updateRecipeInfo keeps an equal recipe, so drop it to apply the new flag.
			recipeInfo = null;
		}
	}

	@Inject(method = "load", at = @At("HEAD"))
	private void pei$load(CompoundTag nbt, HolderLookup.Provider registries, CallbackInfo ci) {
		pei$use = !nbt.contains(PEI_KEY) || nbt.getBoolean(PEI_KEY);
	}

	@Inject(method = "save", at = @At("TAIL"))
	private void pei$save(CompoundTag nbt, HolderLookup.Provider registries, CallbackInfo ci) {
		nbt.putBoolean(PEI_KEY, pei$use);
	}

	/** A recipe the slot has not held yet takes the slot's flag (server side only: the flags are the world's). */
	@WrapOperation(method = "updateRecipeInfo", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackageRecipeType;generateRecipeInfoFromStacks(Ljava/util/List;Ljava/util/List;Lnet/minecraft/world/level/Level;)Lthelm/packagedauto/api/IPackageRecipeInfo;"))
	private IPackageRecipeInfo pei$flagRecipe(IPackageRecipeType type, List<ItemStack> input, List<ItemStack> output, Level level, Operation<IPackageRecipeInfo> original) {
		IPackageRecipeInfo info = original.call(type, input, output, level);
		if(level != null && !level.isClientSide && info != null && info.isPackageable()
				&& (recipeInfo == null || !recipeInfo.equals(info))) {
			UseOtherItems.set(info, pei$use);
		}
		return info;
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
