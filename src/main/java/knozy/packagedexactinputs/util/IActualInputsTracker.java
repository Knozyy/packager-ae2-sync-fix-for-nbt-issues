package knozy.packagedexactinputs.util;

import java.util.List;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.item.ItemStack;

/** Implemented onto the Unpackager's PackageTracker by a mixin. */
public interface IActualInputsTracker {

	/** Real items carried by each received package, keyed by package index. */
	Int2ObjectMap<List<ItemStack>> pei$getActual();

	/** All real items in package-index order (pattern copies for packages without them), or null if no package carried any. */
	List<ItemStack> pei$collect();
}
