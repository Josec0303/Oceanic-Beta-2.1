package com.oceanorealista;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

/** Agua en movimiento: suelta gotas visuales (no cambia bloques). */
public class AguaCorriente extends BaseFlowingFluid.Flowing {
    public AguaCorriente(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public void animateTick(Level level, BlockPos pos, FluidState estado, RandomSource azar) {
        if (azar.nextInt(8) == 0) {
            level.addParticle(ParticleTypes.SPLASH,
                    pos.getX() + azar.nextDouble(),
                    pos.getY() + estado.getOwnHeight(),
                    pos.getZ() + azar.nextDouble(),
                    0.0, 0.0, 0.0);
        }
    }
}
