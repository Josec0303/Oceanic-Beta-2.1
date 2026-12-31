package com.oceanorealista;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class ModContenido {
    public static final DeferredRegister<FluidType> TIPOS =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, OceanoRealista.ID);
    public static final DeferredRegister<Fluid> FLUIDOS =
            DeferredRegister.create(Registries.FLUID, OceanoRealista.ID);
    public static final DeferredRegister.Blocks BLOQUES = DeferredRegister.createBlocks(OceanoRealista.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OceanoRealista.ID);

    public static final DeferredHolder<FluidType, FluidType> TIPO = TIPOS.register("agua_realista",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("block.oceanorealista.agua_realista")
                    .density(1025)
                    .viscosity(1000)
                    .canSwim(true)
                    .canDrown(true)
                    .canExtinguish(true)
                    .canHydrate(true)
                    .supportsBoating(true)
                    .fallDistanceModifier(0.0F)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> QUIETA =
            FLUIDOS.register("agua_realista", () -> new BaseFlowingFluid.Source(ModContenido.propiedades()));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> CORRIENTE =
            FLUIDOS.register("agua_realista_corriente", () -> new AguaCorriente(ModContenido.propiedades()));

    public static final DeferredBlock<LiquidBlock> BLOQUE = BLOQUES.register("agua_realista",
            () -> new LiquidBlock(QUIETA.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)));

    public static final DeferredItem<CubetaAgua> CUBETA = ITEMS.register("cubeta_agua_realista",
            () -> new CubetaAgua(new Item.Properties().stacksTo(1)));

    private static BaseFlowingFluid.Properties propiedades() {
        return new BaseFlowingFluid.Properties(TIPO, QUIETA, CORRIENTE)
                .bucket(CUBETA)
                .block(BLOQUE)
                .slopeFindDistance(5)
                .levelDecreasePerBlock(1)
                .tickRate(5)
                .explosionResistance(100.0F);
    }
}
