package thelm.packagedexactinputs.client;

import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import thelm.packagedauto.inventory.EncoderPatternItemHandler;
import thelm.packagedexactinputs.PackagedExactInputs;
import thelm.packagedexactinputs.network.ToggleUseOtherItemsPacket;
import thelm.packagedexactinputs.util.IUseOtherItemsHolder;

/** Encoder toggle: when on, crafters use the real items from the network instead of the pattern's copies. */
public class UseOtherItemsButton extends AbstractButton {

	private final Supplier<EncoderPatternItemHandler> handler;

	public UseOtherItemsButton(int x, int y, Supplier<EncoderPatternItemHandler> handler) {
		super(x, y, 38, 20, Component.empty());
		this.handler = handler;
		setTooltip(Tooltip.create(Component.translatable("gui.packagedexactinputs.use_other_items")));
	}

	private boolean isOn() {
		return ((IUseOtherItemsHolder)handler.get()).pei$get();
	}

	@Override
	protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		setMessage(Component.literal("NBT").withStyle(isOn() ? ChatFormatting.GREEN : ChatFormatting.RED));
		super.renderWidget(graphics, mouseX, mouseY, partialTicks);
	}

	@Override
	public void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {}

	@Override
	public void onPress() {
		boolean value = !isOn();
		PackagedExactInputs.CHANNEL.sendToServer(new ToggleUseOtherItemsPacket(value));
		EncoderPatternItemHandler h = handler.get();
		((IUseOtherItemsHolder)h).pei$set(value);
		h.updateRecipeInfo(true);
	}
}
