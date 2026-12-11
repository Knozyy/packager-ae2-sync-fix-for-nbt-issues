package knozy.packagedexactinputs.util;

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

	/**
	 * The "weak components" rule for AE2 processing patterns: a stored stack of the same item that is
	 * not the pattern's own key but carries at least the pattern's data. AEProcessingInputMixin accepts
	 * these in plans and AEProcessingPatternMixin pushes them, so both read the rule from here.
	 */
	public static boolean isWeakVariant(AEKey wanted, AEKey offered) {
		return wanted instanceof AEItemKey w && offered instanceof AEItemKey o
				&& o.getItem() == w.getItem() && !o.equals(w)
				&& ExactInputs.matches(w.getReadOnlyStack(), o.getReadOnlyStack());
	}

	/**
	 * What a processing pattern with gaps or repeated inputs pushes, slot by slot in pattern order,
	 * taken from the stacks AE2 extracted for it. AE2 looks each slot up by the pattern's exact key,
	 * so a weak-components variant the plan extracted (an energy cell with other data) counted as 0
	 * and the grid crashed. Exact keys are handed out first for every slot, so a variant is never spent
	 * where the exact item would do; whatever a slot still lacks is then filled with its variants.
	 * Throws like AE2 when even that is not enough, before anything has been pushed.
	 */
	public static List<GenericStack> planSparsePush(List<GenericStack> sparseInputs, KeyCounter available) {
		int size = sparseInputs.size();
		List<List<GenericStack>> perSlot = new ArrayList<>();
		long[] missing = new long[size];
		for(int i = 0; i < size; ++i) {
			perSlot.add(new ArrayList<>());
			GenericStack input = sparseInputs.get(i);
			if(input != null) {
				missing[i] = input.amount() - take(input.what(), input.amount(), available, perSlot.get(i));
			}
		}
		for(int i = 0; i < size; ++i) {
			if(missing[i] <= 0) {
				continue;
			}
			AEKey wanted = sparseInputs.get(i).what();
			List<AEKey> variants = new ArrayList<>();
			for(var entry : available) {
				if(entry.getLongValue() > 0 && isWeakVariant(wanted, entry.getKey())) {
					variants.add(entry.getKey());
				}
			}
			for(AEKey variant : variants) {
				if(missing[i] <= 0) {
					break;
				}
				missing[i] -= take(variant, missing[i], available, perSlot.get(i));
			}
			if(missing[i] > 0) {
				long amount = sparseInputs.get(i).amount();
				throw new RuntimeException("Expected at least %d of %s when pushing pattern, but only %d available"
						.formatted(amount, wanted, amount - missing[i]));
			}
		}
		List<GenericStack> result = new ArrayList<>();
		perSlot.forEach(result::addAll);
		return result;
	}

	/** Moves up to amount of key out of available into out; returns how much it moved. */
	private static long take(AEKey key, long amount, KeyCounter available, List<GenericStack> out) {
		long taken = Math.min(amount, available.get(key));
		if(taken > 0) {
			out.add(new GenericStack(key, taken));
			available.remove(key, taken);
		}
		return Math.max(taken, 0);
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
