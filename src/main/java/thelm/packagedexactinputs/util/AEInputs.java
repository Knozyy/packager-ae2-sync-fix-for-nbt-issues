package thelm.packagedexactinputs.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import appeng.api.crafting.IPatternDetails.IInput;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.inv.ICraftingInventory;
import net.minecraft.world.item.ItemStack;

/** AE2-only helpers; only referenced from the appeng mixins, which are skipped without AE2. */
public final class AEInputs {

	private AEInputs() {}

	/**
	 * The pattern's own templates followed by every stored variant of the same item that the
	 * input accepts (IInput#isValid, which SimpleInputMixin makes "at least the pattern's NBT").
	 * This is what AE2's own planner does in CraftingCpuHelper#getValidItemTemplates; planners that
	 * replace it and only look at getPossibleInputs() get the same choices back through this.
	 */
	public static List<GenericStack> withValidVariants(IInput input, Iterable<GenericStack> base, ICraftingInventory inventory) {
		Map<AEKey, GenericStack> byKey = new LinkedHashMap<>();
		for(GenericStack stack : base) {
			byKey.putIfAbsent(stack.what(), stack);
		}
		for(GenericStack template : input.getPossibleInputs()) {
			Iterable<AEKey> variants = inventory.findFuzzyTemplates(template.what());
			if(variants == null) {
				continue;
			}
			for(AEKey variant : variants) {
				// SimpleInput ignores the level.
				if(!byKey.containsKey(variant) && input.isValid(variant, null)) {
					byKey.put(variant, new GenericStack(variant, template.amount()));
				}
			}
		}
		return new ArrayList<>(byKey.values());
	}

	/** The real items AE2 handed to a pattern push. */
	public static List<ItemStack> toStacks(KeyCounter[] inputHolder) {
		List<ItemStack> result = new ArrayList<>();
		if(inputHolder == null) {
			return result;
		}
		for(KeyCounter counter : inputHolder) {
			if(counter == null) {
				continue;
			}
			for(var entry : counter) {
				if(entry.getKey() instanceof AEItemKey key && entry.getLongValue() > 0) {
					result.add(key.toStack((int)Math.min(Integer.MAX_VALUE, entry.getLongValue())));
				}
			}
		}
		return result;
	}
}
