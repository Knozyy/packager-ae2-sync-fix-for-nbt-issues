package thelm.packagedexactinputs.util;

import java.util.ArrayList;
import java.util.List;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import net.minecraft.world.item.ItemStack;

/** AE2-only helpers; only referenced from the appeng mixins, which are skipped without AE2. */
public final class AEInputs {

	private AEInputs() {}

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
