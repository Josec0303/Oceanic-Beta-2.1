package com.oceanorealista.client;

import com.oceanorealista.ModContenido;
import com.oceanorealista.OceanoRealista;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = OceanoRealista.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Cliente {
    @SubscribeEvent
    public static void aspecto(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_overlay");
            }

            @Override
            public int getTintColor() {
                return 0xD01B6CA8;
            }
        }, ModContenido.TIPO.get());
    }

    @SubscribeEvent
    public static void preparar(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModContenido.QUIETA.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModContenido.CORRIENTE.get(), RenderType.translucent());
        });
    }
}
