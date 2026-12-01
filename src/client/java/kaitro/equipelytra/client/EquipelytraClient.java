package kaitro.equipelytra.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class EquipelytraClient implements ClientModInitializer {

	private final AutoElytraHandler handler = new AutoElytraHandler();

	@Override
	public void onInitializeClient() {
		AutoElytraConfig.get(); // load config early so the toggle works immediately

		ClientTickEvents.END_CLIENT_TICK.register(handler::onClientTick);
	}
}