package thelm.packagedexactinputs;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import thelm.packagedexactinputs.network.ToggleUseOtherItemsPacket;
import thelm.packagedexactinputs.util.PendingInputs;

@Mod(PackagedExactInputs.MOD_ID)
public class PackagedExactInputs {

	public static final String MOD_ID = "packagedexactinputs";
	public static final String PROTOCOL_VERSION = "1";

	public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(MOD_ID, "main"),
			()->PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

	public PackagedExactInputs() {
		CHANNEL.registerMessage(0, ToggleUseOtherItemsPacket.class,
				ToggleUseOtherItemsPacket::encode, ToggleUseOtherItemsPacket::decode,
				ToggleUseOtherItemsPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
		// Queued real items belong to one world; do not carry them into the next one.
		MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event)->PendingInputs.clear());
	}
}
