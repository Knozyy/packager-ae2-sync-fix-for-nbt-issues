package thelm.packagedexactinputs.util;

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
