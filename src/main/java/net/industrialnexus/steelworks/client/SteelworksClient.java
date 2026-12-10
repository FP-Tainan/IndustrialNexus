package net.industrialnexus.steelworks.client;

import net.fabricmc.api.ClientModInitializer;
import net.industrialnexus.nexus.client.ClientRegistries;
import net.industrialnexus.steelworks.client.screen.AlloyKilnScreen;
import net.industrialnexus.steelworks.client.screen.CokeOvenScreen;
import net.industrialnexus.steelworks.client.screen.CrudeBlastFurnaceScreen;
import net.industrialnexus.steelworks.registry.SWMenus;

/** Lado do cliente do Steelworks: as telas das estruturas. */
public class SteelworksClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientRegistries.menu(SWMenus.COKE_OVEN.get(), CokeOvenScreen::new);
        ClientRegistries.menu(SWMenus.CRUDE_BLAST_FURNACE.get(), CrudeBlastFurnaceScreen::new);
        ClientRegistries.menu(SWMenus.ALLOY_KILN.get(), AlloyKilnScreen::new);
    }
}
