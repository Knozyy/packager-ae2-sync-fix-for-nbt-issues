package knozy.packagedexactinputs;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import knozy.packagedexactinputs.util.PendingInputs;

@Mod(PackagedExactInputs.MOD_ID)
public class PackagedExactInputs {

	public static final String MOD_ID = "packagedexactinputs";

	public PackagedExactInputs() {
		// Queued real items belong to one world; do not carry them into the next one.
		MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event)->PendingInputs.clear());
	}
}
