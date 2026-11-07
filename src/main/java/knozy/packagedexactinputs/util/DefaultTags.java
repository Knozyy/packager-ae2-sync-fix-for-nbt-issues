package knozy.packagedexactinputs.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * Tags whose value is what the game assumes anyway when they are missing. An item that went through
 * an anvil or a repair keeps Damage:0 and RepairCost:0, and smithing upgrades copy them onto the
 * result, so an upgraded piece no longer equals the pattern's plain output. Dropping them changes
 * nothing about the item (no Damage means 0 damage, no RepairCost means 0).
 */
public final class DefaultTags {

	private DefaultTags() {}

	private static final String[] KEYS = {"Damage", "RepairCost"};

	/**
	 * For each default-valued tag the pattern has (Damage:0, RepairCost:0), the offered stack must
	 * also be at the default: tag missing or 0. Dropping Damage:0 from the pattern must not let a
	 * damaged piece through.
	 */
	public static boolean keepsDefaults(CompoundTag wanted, CompoundTag offered) {
		if(wanted == null) {
			return true;
		}
		for(String key : KEYS) {
			if(wanted.contains(key, Tag.TAG_ANY_NUMERIC) && wanted.getInt(key) == 0
					&& offered != null && offered.contains(key, Tag.TAG_ANY_NUMERIC) && offered.getInt(key) != 0) {
				return false;
			}
		}
		return true;
	}

	/** A copy of the tag without default-valued entries, or null if nothing else is left. */
	public static CompoundTag stripped(CompoundTag tag) {
		if(tag == null) {
			return null;
		}
		CompoundTag copy = tag.copy();
		if(copy.contains("Damage", Tag.TAG_ANY_NUMERIC) && copy.getInt("Damage") == 0) {
			copy.remove("Damage");
		}
		if(copy.contains("RepairCost", Tag.TAG_ANY_NUMERIC) && copy.getInt("RepairCost") == 0) {
			copy.remove("RepairCost");
		}
		return copy.isEmpty() ? null : copy;
	}

	/** Removes default-valued tags in place; a tag left empty is removed too. Returns the same stack. */
	public static ItemStack strip(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		if(tag == null) {
			return stack;
		}
		if(tag.contains("Damage", Tag.TAG_ANY_NUMERIC) && tag.getInt("Damage") == 0) {
			tag.remove("Damage");
		}
		if(tag.contains("RepairCost", Tag.TAG_ANY_NUMERIC) && tag.getInt("RepairCost") == 0) {
			tag.remove("RepairCost");
		}
		if(tag.isEmpty()) {
			stack.setTag(null);
		}
		return stack;
	}
}
