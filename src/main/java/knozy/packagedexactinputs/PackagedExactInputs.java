package knozy.packagedexactinputs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import knozy.packagedexactinputs.network.ToggleUseOtherItemsPacket;
import knozy.packagedexactinputs.util.PendingInputs;
import knozy.packagedexactinputs.util.UseOtherItems;
import knozy.packagedexactinputs.util.WeakComponentIngredient;

@Mod(PackagedExactInputs.MOD_ID)
public class PackagedExactInputs {

	public static final String MOD_ID = "packagedexactinputs";
	public static final String PROTOCOL_VERSION = "1";

	private static final DeferredRegister<IngredientType<?>> INGREDIENT_TYPES =
			DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, MOD_ID);

	static {
		INGREDIENT_TYPES.register("weak_components", ()->WeakComponentIngredient.TYPE);
	}

	public PackagedExactInputs(IEventBus modBus, ModContainer container) {
		INGREDIENT_TYPES.register(modBus);
		modBus.addListener(PackagedExactInputs::registerPayloads);
		NeoForge.EVENT_BUS.addListener((LevelEvent.Load event)->{
			if(event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
				UseOtherItems.load(level);
			}
		});
		// Queued real items and flags belong to one world; do not carry them into the next one.
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event)->{
			PendingInputs.clear();
			UseOtherItems.unload();
		});
	}

	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		event.registrar(PROTOCOL_VERSION).playToServer(ToggleUseOtherItemsPacket.TYPE,
				ToggleUseOtherItemsPacket.STREAM_CODEC, ToggleUseOtherItemsPacket::handle);
	}
}
