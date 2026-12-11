package knozy.packagedexactinputs;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import knozy.packagedexactinputs.util.PendingInputs;
import knozy.packagedexactinputs.util.WeakComponentIngredient;

@Mod(PackagedExactInputs.MOD_ID)
public class PackagedExactInputs {

	public static final String MOD_ID = "packagedexactinputs";

	private static final DeferredRegister<IngredientType<?>> INGREDIENT_TYPES =
			DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, MOD_ID);

	static {
		INGREDIENT_TYPES.register("weak_components", ()->WeakComponentIngredient.TYPE);
	}

	public PackagedExactInputs(IEventBus modBus, ModContainer container) {
		INGREDIENT_TYPES.register(modBus);
		// Queued real items belong to one world; do not carry them into the next one.
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event)->PendingInputs.clear());
	}
}
