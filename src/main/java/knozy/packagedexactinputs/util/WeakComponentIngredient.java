package knozy.packagedexactinputs.util;

import java.util.stream.Stream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/**
 * The Packager's slot matcher while "use other items" is on: same item and ExactInputs#matches.
 * Only built at runtime while a Packager compares its slots against a pattern; the codecs exist
 * because every NeoForge custom ingredient needs a registered type.
 */
public record WeakComponentIngredient(ItemStack pattern) implements ICustomIngredient {

	public static final MapCodec<WeakComponentIngredient> CODEC = RecordCodecBuilder.mapCodec(instance->instance.group(
			ItemStack.CODEC.fieldOf("pattern").forGetter(WeakComponentIngredient::pattern)
			).apply(instance, WeakComponentIngredient::new));
	public static final StreamCodec<RegistryFriendlyByteBuf, WeakComponentIngredient> STREAM_CODEC =
			ItemStack.STREAM_CODEC.map(WeakComponentIngredient::new, WeakComponentIngredient::pattern);
	public static final IngredientType<WeakComponentIngredient> TYPE = new IngredientType<>(CODEC, STREAM_CODEC);

	public WeakComponentIngredient {
		pattern = pattern.copy();
	}

	@Override
	public boolean test(ItemStack stack) {
		return stack != null && ExactInputs.matches(pattern, stack);
	}

	@Override
	public Stream<ItemStack> getItems() {
		return Stream.of(pattern.copy());
	}

	@Override
	public boolean isSimple() {
		return false;
	}

	@Override
	public IngredientType<?> getType() {
		return TYPE;
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof WeakComponentIngredient other && ItemStack.matches(pattern, other.pattern);
	}

	@Override
	public int hashCode() {
		return ItemStack.hashItemAndComponents(pattern);
	}
}
