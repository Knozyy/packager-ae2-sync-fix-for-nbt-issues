package thelm.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.stacks.AEItemKey;
import appeng.crafting.pattern.AESmithingTablePattern;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.level.Level;
import thelm.packagedexactinputs.util.DefaultTags;
import thelm.packagedexactinputs.util.Diagnostics;

/**
 * Same as AECraftingPatternMixin, for AE2 smithing table patterns: without "Allow Substitutions"
 * they only take the exact stack (an Allthemodium armor piece without its Damage:0 tag, say). For
 * a stack of the same item, accept it if the smithing recipe still matches and makes exactly the
 * pattern's output. The Molecular Assembler checks the same isItemValid.
 */
@Mixin(value = AESmithingTablePattern.class, remap = false)
public abstract class AESmithingPatternMixin {

	@Shadow
	@Final
	public boolean canSubstitute;

	@Shadow
	@Final
	private SmithingRecipe recipe;

	@Shadow
	@Final
	private Container testFrame;

	@Shadow
	@Final
	private ItemStack output;

	@Shadow
	@Final
	private AEItemKey template;

	@Shadow
	@Final
	private AEItemKey base;

	@Shadow
	@Final
	private AEItemKey addition;

	/**
	 * The Molecular Assembler's result. Smithing upgrades copy the base item's NBT, so a base with
	 * Damage:0 would come out as an upgraded piece with Damage:0, which the crafting job does not
	 * count as the pattern's output. Drop such default-valued tags (see DefaultTags).
	 */
	@Inject(method = "assemble", at = @At("RETURN"), cancellable = true)
	private void pei$plainOutput(Container container, Level level, CallbackInfoReturnable<ItemStack> cir) {
		ItemStack result = cir.getReturnValue();
		if(result != null && !result.isEmpty() && result.hasTag() && !output.hasTag()) {
			cir.setReturnValue(DefaultTags.strip(result.copy()));
		}
	}

	@Inject(method = "isItemValid", at = @At("RETURN"), cancellable = true)
	private void pei$sameItemByRecipe(int gridSlot, AEItemKey key, Level level, CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() || key == null || level == null || recipe == null) {
			return;
		}
		AEItemKey wanted = gridSlot == 3 ? template : gridSlot == 4 ? base : gridSlot == 5 ? addition : null;
		if(wanted == null || wanted.getItem() != key.getItem()) {
			return;
		}
		int containerSlot = gridSlot - 3;
		boolean ok;
		synchronized(testFrame) {
			ItemStack previous = testFrame.removeItemNoUpdate(containerSlot);
			try {
				testFrame.setItem(containerSlot, key.toStack());
				ok = recipe.matches(testFrame, level) && ItemStack.matches(output,
						output.hasTag() ? recipe.assemble(testFrame, level.registryAccess())
								: DefaultTags.strip(recipe.assemble(testFrame, level.registryAccess())));
			}
			catch(RuntimeException e) {
				ok = false;
			}
			finally {
				testFrame.setItem(containerSlot, previous);
			}
		}
		Diagnostics.once("AE2 smithing pattern {} for {}: pattern NBT {} / stored NBT {}",
				ok ? "ACCEPTS (recipe makes the same output)" : "rejects (recipe or output differs)",
				wanted.getId(), wanted.getTag(), key.getTag());
		if(ok) {
			cir.setReturnValue(true);
		}
	}
}
