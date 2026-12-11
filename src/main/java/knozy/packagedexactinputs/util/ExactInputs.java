package knozy.packagedexactinputs.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.IEnderPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.IFluxPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.ITablePackageRecipeInfo;

/**
 * Helpers for carrying the real items consumed by a Packager inside the package item,
 * and for handing them back to a crafter in place of the pattern's copies.
 */
public class ExactInputs {

	/** Package item NBT key holding the real consumed items. */
	public static final String TAG = "ActualInputs";

	/**
	 * Set while a Packager matches its slots against a pattern, so data-carrying pattern inputs
	 * accept items with extra data (see #matches).
	 */
	public static final ThreadLocal<Boolean> LENIENT = ThreadLocal.withInitial(()->false);

	private ExactInputs() {}

	/**
	 * Loose match used while a Packager matches its slots: same item, and every tag the pattern stack
	 * has must also be on the offered stack (extra tags such as Hover:0b are allowed).
	 * A pattern stack without NBT accepts any NBT.
	 */
	public static boolean matches(ItemStack required, ItemStack offered) {
		if(required.isEmpty() || offered.isEmpty() || !offered.is(required.getItem())) {
			return false;
		}
		return hasPatternNbt(required.getTag(), offered.getTag());
	}

	/**
	 * "Weak NBT": every tag of the pattern is also on the offered stack, extra tags are fine. A
	 * pattern with no NBT or an empty compound ({}, as some JEI stacks carry) asks for nothing;
	 * NbtUtils alone would turn {} down against a stack that has no NBT at all. Default-valued
	 * tags (Damage:0, RepairCost:0) ask for nothing either: a freshly made piece has no Damage tag
	 * and the game reads that as 0 (see DefaultTags). Real damage still has to match.
	 */
	public static boolean hasPatternNbt(CompoundTag wanted, CompoundTag offered) {
		if(!DefaultTags.keepsDefaults(wanted, offered)) {
			return false;
		}
		CompoundTag required = DefaultTags.stripped(wanted);
		return required == null || NbtUtils.compareNbt(required, offered, true);
	}

	/**
	 * For a craft result: the wanted stack itself, or the same item and count carrying at least its
	 * NBT. Recipes such as Mekanism's copy the upgrades of the machine they consume onto the result,
	 * so a factory made from an upgraded machine is the pattern's factory plus those upgrades.
	 */
	public static boolean sameOrRicher(ItemStack wanted, ItemStack made) {
		return ItemStack.matches(wanted, made) || made.getCount() == wanted.getCount() && matches(wanted, made);
	}

	public static boolean has(ItemStack pkg) {
		return pkg.hasTag() && pkg.getTag().contains(TAG, Tag.TAG_LIST);
	}

	public static void write(ItemStack pkg, List<ItemStack> actual) {
		ListTag list = new ListTag();
		for(ItemStack stack : actual) {
			if(!stack.isEmpty()) {
				list.add(stack.save(new CompoundTag()));
			}
		}
		pkg.getOrCreateTag().put(TAG, list);
	}

	public static List<ItemStack> read(ItemStack pkg) {
		List<ItemStack> result = new ArrayList<>();
		if(has(pkg)) {
			ListTag list = pkg.getTag().getList(TAG, Tag.TAG_COMPOUND);
			for(int i = 0; i < list.size(); ++i) {
				ItemStack stack = ItemStack.of(list.getCompound(i));
				if(!stack.isEmpty()) {
					result.add(stack);
				}
			}
		}
		return result;
	}

	public static ListTag saveStacks(List<ItemStack> stacks) {
		ListTag list = new ListTag();
		for(ItemStack stack : stacks) {
			list.add(stack.save(new CompoundTag()));
		}
		return list;
	}

	public static List<ItemStack> loadStacks(ListTag list) {
		List<ItemStack> result = new ArrayList<>();
		for(int i = 0; i < list.size(); ++i) {
			result.add(ItemStack.of(list.getCompound(i)));
		}
		return result;
	}

	/**
	 * Works out which real stacks the Packager consumed, in the order of the pattern inputs.
	 * The consumed amount of each slot is the difference between the snapshot taken before
	 * crafting and the slot contents afterwards.
	 */
	public static List<ItemStack> consumed(List<ItemStack> before, List<ItemStack> after, List<ItemStack> patternInputs) {
		List<ItemStack> pool = new ArrayList<>();
		for(int i = 0; i < before.size(); ++i) {
			ItemStack b = before.get(i);
			if(b.isEmpty()) {
				continue;
			}
			int used = b.getCount() - (i < after.size() ? after.get(i).getCount() : 0);
			if(used > 0) {
				pool.add(b.copyWithCount(used));
			}
		}
		List<ItemStack> result = new ArrayList<>();
		for(ItemStack required : patternInputs) {
			int need = required.getCount();
			for(ItemStack stack : pool) {
				if(need <= 0) {
					break;
				}
				if(!matches(required, stack)) {
					continue;
				}
				int take = Math.min(need, stack.getCount());
				result.add(stack.copyWithCount(take));
				stack.shrink(take);
				need -= take;
			}
		}
		return result;
	}

	/**
	 * Returns one stack per slot of the pattern container, taking each from the real items where
	 * possible. Slots that cannot be matched fall back to the pattern's own item, so crafting
	 * never gets worse than before.
	 */
	public static List<ItemStack> fillSlots(Container pattern, List<ItemStack> actual) {
		List<ItemStack> pool = new ArrayList<>();
		for(ItemStack stack : actual) {
			pool.add(stack.copy());
		}
		List<ItemStack> result = new ArrayList<>();
		for(int i = 0; i < pattern.getContainerSize(); ++i) {
			result.add(takeOne(pool, pattern.getItem(i)));
		}
		return result;
	}

	/** Real-item slots for any PackagedExCrafting-style recipe that has a matrix, or null if it has none. */
	public static List<ItemStack> fillMatrix(IPackageRecipeInfo recipeInfo, List<ItemStack> actual) {
		Container matrix = null;
		if(recipeInfo instanceof ITablePackageRecipeInfo r) {
			matrix = r.getMatrix();
		}
		else if(recipeInfo instanceof IEnderPackageRecipeInfo r) {
			matrix = r.getMatrix();
		}
		else if(recipeInfo instanceof IFluxPackageRecipeInfo r) {
			matrix = r.getMatrix();
		}
		return matrix == null ? null : fillSlots(matrix, actual);
	}

	/** The real item for a matrix slot, or the pattern's own item when there is nothing to substitute. */
	public static ItemStack slotOr(List<ItemStack> slots, int slot, ItemStack patternStack) {
		if(slots != null && slot < slots.size() && !patternStack.isEmpty()) {
			return slots.get(slot);
		}
		return patternStack;
	}

	public static List<ItemStack> fillList(List<ItemStack> pattern, List<ItemStack> actual) {
		List<ItemStack> pool = new ArrayList<>();
		for(ItemStack stack : actual) {
			pool.add(stack.copy());
		}
		List<ItemStack> result = new ArrayList<>();
		for(ItemStack p : pattern) {
			result.add(takeOne(pool, p));
		}
		return result;
	}

	/**
	 * One stack per wanted stack, same order and size: the real stack for each entry when the pool
	 * holds enough of a matching one (exact NBT first), otherwise a copy of the wanted stack.
	 */
	public static List<ItemStack> align(List<ItemStack> wanted, List<ItemStack> actual) {
		List<ItemStack> pool = new ArrayList<>();
		for(ItemStack stack : actual) {
			pool.add(stack.copy());
		}
		List<ItemStack> result = new ArrayList<>();
		for(ItemStack w : wanted) {
			result.add(take(pool, w));
		}
		return result;
	}

	private static ItemStack take(List<ItemStack> pool, ItemStack wanted) {
		if(wanted.isEmpty()) {
			return ItemStack.EMPTY;
		}
		int need = wanted.getCount();
		ItemStack fallback = null;
		for(ItemStack stack : pool) {
			if(stack.getCount() < need || !matches(wanted, stack)) {
				continue;
			}
			if(ItemStack.isSameItemSameTags(wanted, stack)) {
				return stack.split(need);
			}
			if(fallback == null) {
				fallback = stack;
			}
		}
		return fallback != null ? fallback.split(need) : wanted.copy();
	}

	public static ItemStack takeOne(List<ItemStack> pool, ItemStack wanted) {
		if(wanted.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack fallback = null;
		for(ItemStack stack : pool) {
			if(stack.isEmpty() || !stack.is(wanted.getItem())) {
				continue;
			}
			if(ItemStack.isSameItemSameTags(wanted, stack)) {
				return stack.split(1);
			}
			// Otherwise accept a stack that carries at least the pattern's NBT.
			if(fallback == null && matches(wanted, stack)) {
				fallback = stack;
			}
		}
		return fallback != null ? fallback.split(1) : wanted.copy();
	}
}
