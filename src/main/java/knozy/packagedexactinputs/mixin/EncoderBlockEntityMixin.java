package knozy.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.block.entity.EncoderBlockEntity;
import knozy.packagedexactinputs.util.UseOtherItems;

@Mixin(value = EncoderBlockEntity.class, remap = false)
public abstract class EncoderBlockEntityMixin {

	/** Remember the recipe's flag so the setRecipe call right after it can restore it. */
	@WrapOperation(method = "loadRecipeList", at = @At(value = "INVOKE",
			target = "Lthelm/packagedauto/api/IPackageRecipeInfo;getEncoderStacks()Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;"))
	private Int2ObjectMap<ItemStack> pei$rememberFlag(IPackageRecipeInfo recipe, Operation<Int2ObjectMap<ItemStack>> original) {
		UseOtherItems.PENDING.set(UseOtherItems.get(recipe));
		return original.call(recipe);
	}
}
