package knozy.packagedexactinputs.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.network.chat.Component;
import thelm.packagedauto.client.screen.BaseScreen;
import thelm.packagedauto.client.screen.EncoderScreen;
import thelm.packagedauto.menu.EncoderMenu;
import knozy.packagedexactinputs.client.UseOtherItemsButton;

/** Client only (listed under "client" in the mixin config). */
@Mixin(EncoderScreen.class)
public abstract class EncoderScreenMixin extends BaseScreen<EncoderMenu> {

	private EncoderScreenMixin() {
		super(null, null, Component.empty());
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void pei$addToggle(CallbackInfo ci) {
		// Free space to the left of the player inventory.
		addRenderableWidget(new UseOtherItemsButton(leftPos+8, topPos+252, ()->menu.patternItemHandler));
	}
}
