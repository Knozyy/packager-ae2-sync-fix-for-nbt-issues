package knozy.packagedexactinputs.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.IEnderPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.IFluxPackageRecipeInfo;
import thelm.packagedexcrafting.recipe.ITablePackageRecipeInfo;

/**
 * Helpers for carrying the real items consumed by a Packager inside the package item,
 * and for handing them back to a crafter in place of the pattern's copies.
 */
public class ExactInputs {

	/** Key inside the package's minecraft:custom_data holding the real consumed items. */
	public static final String TAG = "ActualInputs";

	/**
	 * Set while a Packager matches its slots against a pattern, so data-carrying pattern inputs
	 * accept items with extra data (see #matches).
	 */
	public static final ThreadLocal<Boolean> LENIENT = ThreadLocal.withInitial(()->false);

	private ExactInputs() {}

	/**
	 * Loose match used while a Packager matches its slots: same item, and every piece of data the pattern
	 * stack has must also be on the offered stack (extra data such as a jetpack's Hover flag is fine).
	 */
	public static boolean matches(ItemStack required, ItemStack offered) {
		if(required.isEmpty() || offered.isEmpty() || !offered.is(required.getItem())) {
			return false;
		}
		return hasPatternComponents(required, offered);
	}

	/**
	 * "Weak components", the 1.21 form of weak NBT: each data component of the pattern stack
	 * (including the item's defaults, so an undamaged pattern still asks for an undamaged piece) must
	 * be on the offered stack with the same value, or with a value that holds at least the pattern's
	 * when both are written out as NBT (custom data with extra keys, more enchantments). The anvil's
	 * repair cost asks for nothing while it is at its default: a fresh piece and one that went through
	 * an anvil are the same item.
	 */
	public static boolean hasPatternComponents(ItemStack wanted, ItemStack offered) {
		DynamicOps<Tag> ops = null;
		for(TypedDataComponent<?> component : wanted.getComponents()) {
			DataComponentType<?> type = component.type();
			Object want = component.value();
			if(type == DataComponents.REPAIR_COST && Integer.valueOf(0).equals(want)) {
				continue;
			}
			Object have = offered.get(type);
			if(Objects.equals(want, have)) {
				continue;
			}
			if(have == null) {
				return false;
			}
			if(ops == null) {
				ops = ops();
			}
			Tag wantTag = encode(type, want, ops);
			Tag haveTag = encode(type, have, ops);
			if(wantTag == null || haveTag == null || !NbtUtils.compareNbt(wantTag, haveTag, true)) {
				return false;
			}
		}
		return true;
	}

	@SuppressWarnings("unchecked")
	private static <T> Tag encode(DataComponentType<T> type, Object value, DynamicOps<Tag> ops) {
		Codec<T> codec = type.codec();
		if(codec == null) {
			return null;
		}
		try {
			return codec.encodeStart(ops, (T)value).result().orElse(null);
		}
		catch(RuntimeException e) {
			return null;
		}
	}

	private static DynamicOps<Tag> ops() {
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		return server != null ? server.registryAccess().createSerializationContext(NbtOps.INSTANCE) : NbtOps.INSTANCE;
	}

	/**
	 * For a craft result: the wanted stack itself, or the same item and count carrying at least its
	 * data. Recipes such as Mekanism's copy the upgrades of the machine they consume onto the result,
	 * so a factory made from an upgraded machine is the pattern's factory plus those upgrades.
	 */
	public static boolean sameOrRicher(ItemStack wanted, ItemStack made) {
		return ItemStack.matches(wanted, made) || made.getCount() == wanted.getCount() && matches(wanted, made);
	}

	public static boolean has(ItemStack pkg) {
		CustomData data = pkg.get(DataComponents.CUSTOM_DATA);
		return data != null && data.contains(TAG);
	}

	/** Stores the real items in the package's custom data, which loads fine even without this mod. */
	public static void write(ItemStack pkg, List<ItemStack> actual, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for(ItemStack stack : actual) {
			if(!stack.isEmpty()) {
				list.add(stack.save(registries));
			}
		}
		CustomData.update(DataComponents.CUSTOM_DATA, pkg, tag->tag.put(TAG, list));
	}

	public static List<ItemStack> read(ItemStack pkg, HolderLookup.Provider registries) {
		List<ItemStack> result = new ArrayList<>();
		CustomData data = pkg.get(DataComponents.CUSTOM_DATA);
		if(data != null && data.contains(TAG)) {
			ListTag list = data.copyTag().getList(TAG, Tag.TAG_COMPOUND);
			for(int i = 0; i < list.size(); ++i) {
				ItemStack stack = ItemStack.parseOptional(registries, list.getCompound(i));
				if(!stack.isEmpty()) {
					result.add(stack);
				}
			}
		}
		return result;
	}

	public static ListTag saveStacks(List<ItemStack> stacks, HolderLookup.Provider registries) {
		ListTag list = new ListTag();
		for(ItemStack stack : stacks) {
			list.add(stack.saveOptional(registries));
		}
		return list;
	}

	public static List<ItemStack> loadStacks(ListTag list, HolderLookup.Provider registries) {
		List<ItemStack> result = new ArrayList<>();
		for(int i = 0; i < list.size(); ++i) {
			CompoundTag tag = list.getCompound(i);
			result.add(ItemStack.parseOptional(registries, tag));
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
	 * Returns one stack per slot of the pattern grid, taking each from the real items where
	 * possible. Slots that cannot be matched fall back to the pattern's own item, so crafting
	 * never gets worse than before.
	 */
	public static List<ItemStack> fillSlots(CraftingInput pattern, List<ItemStack> actual) {
		List<ItemStack> pool = new ArrayList<>();
		for(ItemStack stack : actual) {
			pool.add(stack.copy());
		}
		List<ItemStack> result = new ArrayList<>();
		for(int i = 0; i < pattern.size(); ++i) {
			result.add(takeOne(pool, pattern.getItem(i)));
		}
		return result;
	}

	/** Real-item slots for any PackagedExCrafting-style recipe that has a matrix, or null if it has none. */
	public static List<ItemStack> fillMatrix(IPackageRecipeInfo recipeInfo, List<ItemStack> actual) {
		CraftingInput matrix = null;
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
	 * holds enough of a matching one (exact components first), otherwise a copy of the wanted stack.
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
			if(ItemStack.isSameItemSameComponents(wanted, stack)) {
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
			if(ItemStack.isSameItemSameComponents(wanted, stack)) {
				return stack.split(1);
			}
			// Otherwise accept a stack that carries at least the pattern's data.
			if(fallback == null && matches(wanted, stack)) {
				fallback = stack;
			}
		}
		return fallback != null ? fallback.split(1) : wanted.copy();
	}
}
