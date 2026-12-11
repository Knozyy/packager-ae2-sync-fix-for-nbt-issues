package knozy.packagedexactinputs.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import thelm.packagedauto.menu.EncoderMenu;
import knozy.packagedexactinputs.PackagedExactInputs;
import knozy.packagedexactinputs.util.IUseOtherItemsHolder;

public record ToggleUseOtherItemsPacket(boolean value) implements CustomPacketPayload {

	public static final Type<ToggleUseOtherItemsPacket> TYPE =
			new Type<>(ResourceLocation.fromNamespaceAndPath(PackagedExactInputs.MOD_ID, "toggle_use_other_items"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ToggleUseOtherItemsPacket> STREAM_CODEC = ByteBufCodecs.BOOL.
			map(ToggleUseOtherItemsPacket::new, ToggleUseOtherItemsPacket::value).cast();

	@Override
	public Type<ToggleUseOtherItemsPacket> type() {
		return TYPE;
	}

	public void handle(IPayloadContext ctx) {
		if(ctx.player() instanceof ServerPlayer player) {
			ctx.enqueueWork(()->{
				if(player.containerMenu instanceof EncoderMenu menu) {
					((IUseOtherItemsHolder)menu.patternItemHandler).pei$set(value);
					menu.patternItemHandler.updateRecipeInfo(true);
					menu.setupSlots();
				}
			});
		}
	}
}
