package com.oceanorealista;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTabs;

@Mod(OceanoRealista.ID)
public class OceanoRealista {
    public static final String ID = "oceanorealista";

    public OceanoRealista(IEventBus bus) {
        ModContenido.TIPOS.register(bus);
        ModContenido.FLUIDOS.register(bus);
        ModContenido.BLOQUES.register(bus);
        ModContenido.ITEMS.register(bus);
        bus.addListener(this::pestanas);
    }

    private void pestanas(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModContenido.CUBETA.get());
        }
    }
}
