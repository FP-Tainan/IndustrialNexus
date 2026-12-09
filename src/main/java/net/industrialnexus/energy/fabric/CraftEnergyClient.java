package net.industrialnexus.energy.fabric;

import net.industrialnexus.energy.client.MultimeterClient;
import net.fabricmc.api.ClientModInitializer;

public final class CraftEnergyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        MultimeterClient.init();
    }
}
