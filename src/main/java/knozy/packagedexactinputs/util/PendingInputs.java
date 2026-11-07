package knozy.packagedexactinputs.util;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;

/**
 * Real inputs of packages that live inside an AE2 network. AE2 tracks packages as plain keys,
 * so extra NBT on them would break its crafting accounting. Instead the real items are queued here
 * per recipe and package index when the package is made, and taken back out when it is unpacked.
 * Packages of one recipe and index are interchangeable, so a queue is as good as an exact mapping.
 * Kept in memory only: after a restart in-flight packages fall back to the pattern's copies.
 */
public final class PendingInputs {

	/** Packages taken out of the network by hand never come back; do not let their entries pile up. */
	private static final int MAX_PER_INDEX = 4096;

	private static final Map<IPackageRecipeInfo, Int2ObjectMap<Deque<List<ItemStack>>>> QUEUES = new HashMap<>();

	private PendingInputs() {}

	private static Deque<List<ItemStack>> queue(IPackageRecipeInfo recipe, int index) {
		return QUEUES.computeIfAbsent(recipe, r->new Int2ObjectOpenHashMap<>()).computeIfAbsent(index, i->new ArrayDeque<>());
	}

	public static synchronized void push(IPackageRecipeInfo recipe, int index, List<ItemStack> stacks) {
		Deque<List<ItemStack>> queue = queue(recipe, index);
		queue.addLast(copy(stacks));
		while(queue.size() > MAX_PER_INDEX) {
			queue.removeFirst();
		}
	}

	/** Puts entries taken by {@link #poll} back in front, for a push that did not go through. */
	public static synchronized void pushBack(IPackageRecipeInfo recipe, int index, List<ItemStack> stacks) {
		queue(recipe, index).addFirst(stacks);
	}

	public static synchronized List<ItemStack> poll(IPackageRecipeInfo recipe, int index) {
		Int2ObjectMap<Deque<List<ItemStack>>> byIndex = QUEUES.get(recipe);
		if(byIndex == null) {
			return null;
		}
		Deque<List<ItemStack>> queue = byIndex.get(index);
		List<ItemStack> result = queue == null ? null : queue.pollFirst();
		if(queue != null && queue.isEmpty()) {
			byIndex.remove(index);
			if(byIndex.isEmpty()) {
				QUEUES.remove(recipe);
			}
		}
		return result;
	}

	/** One entry per package index (null where nothing was queued), or null if nothing was queued at all. */
	public static List<List<ItemStack>> pollAll(IPackageRecipeInfo recipe) {
		int count = recipe.getPatterns().size();
		List<List<ItemStack>> result = new ArrayList<>(count);
		boolean any = false;
		for(int i = 0; i < count; ++i) {
			List<ItemStack> part = poll(recipe, i);
			any |= part != null;
			result.add(part);
		}
		return any ? result : null;
	}

	public static void pushBackAll(IPackageRecipeInfo recipe, List<List<ItemStack>> parts) {
		for(int i = 0; i < parts.size(); ++i) {
			if(parts.get(i) != null) {
				pushBack(recipe, i, parts.get(i));
			}
		}
	}

	/** The real items of a whole recipe, using the pattern's copies for indices that had none queued. */
	public static List<ItemStack> flatten(IPackageRecipeInfo recipe, List<List<ItemStack>> parts) {
		List<ItemStack> result = new ArrayList<>();
		for(int i = 0; i < parts.size(); ++i) {
			List<ItemStack> part = parts.get(i);
			if(part == null) {
				part = recipe.getPatterns().get(i).getInputs();
			}
			result.addAll(copy(part));
		}
		return result;
	}

	public static synchronized void clear() {
		QUEUES.clear();
	}

	private static List<ItemStack> copy(List<ItemStack> stacks) {
		List<ItemStack> result = new ArrayList<>(stacks.size());
		for(ItemStack stack : stacks) {
			result.add(stack.copy());
		}
		return result;
	}
}
