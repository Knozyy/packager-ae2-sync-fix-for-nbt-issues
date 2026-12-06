package knozy.packagedexactinputs.mixin.jei;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import appeng.integration.modules.jei.JEIPlugin;
import appeng.integration.modules.jeirei.TransferHelper;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * AE2's "+" button for encoding a pattern from a JEI recipe draws its own "Encode pattern" tooltip
 * from showError, at the mouse. JEI draws the button's tooltip at the same spot, so the two boxes
 * end up on top of each other. Give AE2's lines to JEI instead, so there is a single tooltip that
 * JEI also keeps on screen.
 */
@Mixin(targets = "appeng.integration.modules.jei.transfer.EncodePatternTransferHandler$ErrorRenderer", remap = false)
public abstract class AEEncodeTransferTooltipMixin implements IRecipeTransferError {

	/** JEI versions without IRecipeTransferError#getTooltip() would never show the lines, so AE2 keeps drawing them there. */
	private static final boolean JEI_SHOWS_TOOLTIP = hasTooltipMethod();

	@Shadow
	@Final
	private List<IRecipeSlotView> craftableSlots;

	@Redirect(method = "showError", require = 0, at = @At(value = "INVOKE",
			target = "Lappeng/integration/modules/jei/JEIPlugin;drawHoveringText(Lnet/minecraft/client/gui/GuiGraphics;Ljava/util/List;II)V"))
	private void packagedexactinputs$leaveTooltipToJei(GuiGraphics guiGraphics, List<Component> lines, int mouseX, int mouseY) {
		if(!JEI_SHOWS_TOOLTIP) {
			JEIPlugin.drawHoveringText(guiGraphics, lines, mouseX, mouseY);
		}
	}

	@Override
	public List<Component> getTooltip() {
		return TransferHelper.createEncodingTooltip(!craftableSlots.isEmpty());
	}

	private static boolean hasTooltipMethod() {
		try {
			IRecipeTransferError.class.getMethod("getTooltip");
			return true;
		}
		catch(NoSuchMethodException e) {
			return false;
		}
	}
}
