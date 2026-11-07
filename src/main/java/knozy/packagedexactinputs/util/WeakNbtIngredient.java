package knozy.packagedexactinputs.util;

import java.util.stream.Stream;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Runtime-only ingredient for the Packager's slot matching: same item and ExactInputs#hasPatternNbt
 * (weak NBT, with Damage:0 / RepairCost:0 asking only for an undamaged / unrepaired piece). Never
 * serialized; it only lives while a Packager compares its slots against a pattern.
 */
public class WeakNbtIngredient extends Ingredient {

	private final ItemStack pattern;

	public WeakNbtIngredient(ItemStack pattern) {
		super(Stream.of(new Ingredient.ItemValue(pattern.copy())));
		this.pattern = pattern.copy();
	}

	@Override
	public boolean test(ItemStack stack) {
		return stack != null && ExactInputs.matches(pattern, stack);
	}

	@Override
	public boolean isSimple() {
		return false;
	}
}
