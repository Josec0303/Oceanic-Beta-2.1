package com.oceanorealista.agua;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Estado del agua en el mundo (solo se usa del lado del cliente en esta beta). */
public final class Simulacion {
    public static final Fluido FLUIDO = new Fluido();
    public static final Malla MALLA = new Malla();
    public static BlockPos origen = BlockPos.ZERO;
    private static Level mundo;
    private static int calma, firma;
    private static long reloj;

    private Simulacion() {}

    /** Coloca un cubo completo de agua. Devuelve false si ya no caben mas gotas. */
    public static boolean colocar(Level level, BlockPos pos) {
        if (level != mundo || FLUIDO.n == 0 || Math.abs(pos.getX() - origen.getX()) > 10
                || Math.abs(pos.getZ() - origen.getZ()) > 10 || Math.abs(pos.getY() - origen.getY()) > 16) {
            limpiar();
            origen = pos;
            mundo = level;
        }
        boolean puesto = FLUIDO.agregarCubo(pos.getX() - origen.getX(), pos.getY() - origen.getY(),
                pos.getZ() - origen.getZ());
        if (puesto) {
            calma = 0;
            MALLA.construir(FLUIDO);
        }
        return puesto;
    }

    public static void limpiar() {
        FLUIDO.vaciar();
        MALLA.largo = 0;
        calma = 0;
    }

    public static void tick(Level level) {
        if (level != mundo) {
            limpiar();
            mundo = level;
            return;
        }
        reloj++;
        if (FLUIDO.n == 0) {
            MALLA.largo = 0;
            return;
        }
        // Agua en reposo: dormir hasta que cambien los bloques de alrededor
        if (calma > 60) {
            if (reloj % 10 != 0 || firmaBloques(level) == firma) return;
            calma = 0;
        }
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        Fluido.Solidos solidos = (x, y, z) -> {
            p.set(origen.getX() + x, origen.getY() + y, origen.getZ() + z);
            return !level.getBlockState(p).getCollisionShape(level, p).isEmpty();
        };
        float velocidad = 0;
        for (int i = 0; i < 2; i++) velocidad = FLUIDO.paso(solidos);
        FLUIDO.evaporar();
        FLUIDO.absorber((x, y, z) -> {
            p.set(origen.getX() + x, origen.getY() + y, origen.getZ() + z);
            return !level.getFluidState(p).isEmpty();
        });
        MALLA.construir(FLUIDO);
        calma = velocidad < 0.01F ? calma + 1 : 0;
        if (calma == 61) firma = firmaBloques(level);
    }

    private static int firmaBloques(Level level) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int h = 1;
        for (int i = 0; i < FLUIDO.n; i += 4) {
            for (int[] d : new int[][] {{0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}}) {
                p.set((double) origen.getX() + Math.floor(FLUIDO.x[i] + d[0] * 0.4F),
                        (double) origen.getY() + Math.floor(FLUIDO.y[i] + d[1] * 0.4F),
                        (double) origen.getZ() + Math.floor(FLUIDO.z[i] + d[2] * 0.4F));
                h = 31 * h + (level.getBlockState(p).getCollisionShape(level, p).isEmpty() ? 0 : 1);
            }
        }
        return h;
    }
}
