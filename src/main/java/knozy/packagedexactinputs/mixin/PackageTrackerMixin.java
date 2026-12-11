package knozy.packagedexactinputs.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.block.entity.UnpackagerBlockEntity;
import thelm.packagedauto.component.PackagedAutoDataComponents;
import knozy.packagedexactinputs.util.ExactInputs;
import knozy.packagedexactinputs.util.IActualInputsTracker;

@Mixin(value = UnpackagerBlockEntity.PackageTracker.class, remap = false)
public abstract class PackageTrackerMixin implements IActualInputsTracker {

	@Unique
	private static final String PEI_KEY = "ActualInputsByIndex";

	/** The Unpackager that owns this tracker (javac's synthetic outer-instance field). */
	@Shadow
	@Final
	UnpackagerBlockEntity this$0;

	@Unique
	private final Int2ObjectMap<List<ItemStack>> pei$actual = new Int2ObjectOpenHashMap<>();

	@Override
	public Int2ObjectMap<List<ItemStack>> pei$getActual() {
		return pei$actual;
	}

	@Override
	public List<ItemStack> pei$collect() {
		UnpackagerBlockEntity.PackageTracker self = (UnpackagerBlockEntity.PackageTracker)(Object)this;
		if(self.recipe == null || self.amount <= 0) {
			return null;
		}
		if(pei$actual.isEmpty()) {
			return null;
		}
		// Packages that did not carry their real items use the pattern's copies.
		List<ItemStack> result = new ArrayList<>();
		for(int i = 0; i < self.amount; ++i) {
			List<ItemStack> part = pei$actual.get(i);
			if(part == null) {
				part = self.recipe.getPatterns().get(i).getInputs();
			}
			for(ItemStack stack : part) {
				result.add(stack.copy());
			}
		}
		return result;
	}

	@Inject(method = "tryAcceptPackage", at = @At("RETURN"))
	private void pei$remember(ItemStack stack, int invIndex, CallbackInfoReturnable<Boolean> cir) {
		// The caller shrinks the stack only after this returns, so its data is still intact here.
		if(cir.getReturnValueZ() && ExactInputs.has(stack) && this$0.getLevel() != null) {
			Integer index = stack.get(PackagedAutoDataComponents.PACKAGE_INDEX);
			if(index != null) {
				pei$actual.put(index.intValue(), ExactInputs.read(stack, this$0.getLevel().registryAccess()));
			}
		}
	}

	@Inject(method = "clearRecipe", at = @At("HEAD"))
	private void pei$onClear(CallbackInfo ci) {
		pei$actual.clear();
	}

	@Inject(method = "fillRecipe", at = @At("HEAD"))
	private void pei$onFill(CallbackInfo ci) {
		pei$actual.clear();
	}

	@Inject(method = "save", at = @At("TAIL"))
	private void pei$save(CompoundTag nbt, HolderLookup.Provider registries, CallbackInfo ci) {
		if(!pei$actual.isEmpty()) {
			CompoundTag tag = new CompoundTag();
			pei$actual.int2ObjectEntrySet().forEach(e->tag.put(Integer.toString(e.getIntKey()), ExactInputs.saveStacks(e.getValue(), registries)));
			nbt.put(PEI_KEY, tag);
		}
	}

	@Inject(method = "load", at = @At("TAIL"))
	private void pei$load(CompoundTag nbt, HolderLookup.Provider registries, CallbackInfo ci) {
		pei$actual.clear();
		if(nbt.contains(PEI_KEY, Tag.TAG_COMPOUND)) {
			CompoundTag tag = nbt.getCompound(PEI_KEY);
			for(String key : tag.getAllKeys()) {
				try {
					pei$actual.put(Integer.parseInt(key), ExactInputs.loadStacks(tag.getList(key, Tag.TAG_COMPOUND), registries));
				}
				catch(NumberFormatException e) {}
			}
		}
	}
}
