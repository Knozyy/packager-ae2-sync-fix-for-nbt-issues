package thelm.packagedexactinputs.network;

import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import thelm.packagedauto.menu.EncoderMenu;
import thelm.packagedexactinputs.util.IUseOtherItemsHolder;

public record ToggleUseOtherItemsPacket(boolean value) {

	public void encode(FriendlyByteBuf buf) {
		buf.writeBoolean(value);
	}

	public static ToggleUseOtherItemsPacket decode(FriendlyByteBuf buf) {
		return new ToggleUseOtherItemsPacket(buf.readBoolean());
	}

	public void handle(Supplier<NetworkEvent.Context> ctx) {
		ServerPlayer player = ctx.get().getSender();
		ctx.get().enqueueWork(()->{
			if(player != null && player.containerMenu instanceof EncoderMenu menu) {
				((IUseOtherItemsHolder)menu.patternItemHandler).pei$set(value);
				menu.patternItemHandler.updateRecipeInfo(true);
				menu.setupSlots();
			}
		});
		ctx.get().setPacketHandled(true);
	}
}
