package com.oceanorealista.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;

/** Superficie del oceano: solo visual, se dibuja sobre el agua normal sin cambiar el mundo. */
public final class Oceano {
    public static boolean activo = true;

    private static final class Trozo {
        final long[] agua = new long[4];
        long revisado;
    }

    private static final Map<Long, Trozo> TROZOS = new HashMap<>();
    private static ClientLevel mundo;
    private static long reloj;
    private static float cx, cy, cz, luz, tiempo, niebla0, niebla1;
    private static float[] colorNiebla;

    private Oceano() {}

    public static void limpiar() {
        TROZOS.clear();
        mundo = null;
    }

    /** Revisa unos pocos chunks por tick, empezando por los cercanos. */
    public static void tick(ClientLevel level, BlockPos jugador, int radio) {
        if (level != mundo) {
            limpiar();
            mundo = level;
        }
        reloj++;
        int px = jugador.getX() >> 4, pz = jugador.getZ() >> 4;
        if (reloj % 20 == 0) {
            TROZOS.keySet().removeIf(k -> Math.abs(ChunkPos.getX(k) - px) > radio + 1
                    || Math.abs(ChunkPos.getZ(k) - pz) > radio + 1);
        }
        int pendientes = 8;
        for (int anillo = 0; anillo <= radio && pendientes > 0; anillo++) {
            for (int dx = -anillo; dx <= anillo && pendientes > 0; dx++) {
                for (int dz = -anillo; dz <= anillo && pendientes > 0; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != anillo) continue;
                    int x = px + dx, z = pz + dz;
                    Trozo t = TROZOS.get(ChunkPos.asLong(x, z));
                    // Los cercanos se actualizan mas seguido (por si el jugador construye)
                    if (t != null && reloj - t.revisado < (anillo <= 2 ? 20 : 200)) continue;
                    if (level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) == null) {
                        TROZOS.remove(ChunkPos.asLong(x, z));
                        continue;
                    }
                    TROZOS.put(ChunkPos.asLong(x, z), revisar(level, x, z));
                    pendientes--;
                }
            }
        }
    }

    private static Trozo revisar(ClientLevel level, int chunkX, int chunkZ) {
        Trozo t = new Trozo();
        t.revisado = reloj;
        int y = level.getSeaLevel() - 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256; i++) {
            p.set((chunkX << 4) + (i & 15), y, (chunkZ << 4) + (i >> 4));
            if (!level.getFluidState(p).is(FluidTags.WATER) || !level.getFluidState(p).isSource()) continue;
            var bioma = level.getBiome(p);
            if (!bioma.is(BiomeTags.IS_OCEAN) && !bioma.is(BiomeTags.IS_BEACH)) continue;
            p.setY(y + 1);
            if (level.getFluidState(p).isEmpty() && level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                t.agua[i >> 6] |= 1L << (i & 63);
            }
        }
        return t;
    }

    private static boolean hay(Trozo t, int x, int z) {
        int i = z * 16 + x;
        return (t.agua[i >> 6] & (1L << (i & 63))) != 0;
    }

    public static void dibujar(ClientLevel level, Vec3 camara) {
        if (!activo || level != mundo || TROZOS.isEmpty()) return;
        cx = (float) camara.x;
        cy = (float) camara.y;
        cz = (float) camara.z;
        double x0 = camara.x, z0 = camara.z;
        int mar = level.getSeaLevel();
        float base = mar - 1 + 1.07F;
        luz = 0.2F + 0.8F * level.getMaxLocalRawBrightness(BlockPos.containing(x0, mar + 1, z0)) / 15.0F;
        tiempo = (level.getGameTime() % 24000L) / 20.0F;
        niebla0 = RenderSystem.getShaderFogStart();
        niebla1 = RenderSystem.getShaderFogEnd();
        colorNiebla = RenderSystem.getShaderFogColor();
        int px = (int) Math.floor(x0) >> 4, pz = (int) Math.floor(z0) >> 4;

        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (Map.Entry<Long, Trozo> e : TROZOS.entrySet()) {
            int tx = ChunkPos.getX(e.getKey()), tz = ChunkPos.getZ(e.getKey());
            Trozo t = e.getValue();
            boolean lejos = Math.max(Math.abs(tx - px), Math.abs(tz - pz)) > 5;
            for (int bx = 0; bx < 16; bx += 4) {
                for (int bz = 0; bz < 16; bz += 4) {
                    boolean entero = lejos;
                    for (int i = 0; entero && i < 16; i++) entero = hay(t, bx + i % 4, bz + i / 4);
                    if (entero) {
                        cuadro(buffer, (tx << 4) + bx, (tz << 4) + bz, 4, base);
                        continue;
                    }
                    for (int i = 0; i < 16; i++) {
                        int x = bx + i % 4, z = bz + i / 4;
                        if (hay(t, x, z)) cuadro(buffer, (tx << 4) + x, (tz << 4) + z, 1, base);
                    }
                }
            }
        }
        MeshData malla = buffer.build();
        if (malla != null) BufferUploader.drawWithShader(malla);
    }

    private static void cuadro(BufferBuilder b, int x, int z, int lado, float base) {
        punto(b, x, z, base);
        punto(b, x, z + lado, base);
        punto(b, x + lado, z + lado, base);
        punto(b, x, z, base);
        punto(b, x + lado, z + lado, base);
        punto(b, x + lado, z, base);
    }

    private static void punto(BufferBuilder buffer, int x, int z, float base) {
        float rx = x - cx, rz = z - cz;
        float lejania = (float) Math.sqrt(rx * rx + rz * rz);
        // Las olas se suavizan a lo lejos (asi no quedan grietas entre niveles de detalle)
        float fuerza = Math.max(0, Math.min(1, (80 - lejania) / 24));
        float a = x * 0.45F + z * 0.20F + tiempo * 1.6F;
        float b = x * -0.25F + z * 0.60F + tiempo * 2.1F;
        float c = x * 0.95F + z * 0.80F + tiempo * 2.9F;
        float sa = (float) Math.sin(a), sb = (float) Math.sin(b), sc = (float) Math.sin(c);
        float y = base + fuerza * (0.08F * sa + 0.04F * sb + 0.02F * sc);
        float ca = (float) Math.cos(a), cb = (float) Math.cos(b), cc = (float) Math.cos(c);
        // Normal exagerada para que las olas se noten
        float nx = -fuerza * 3 * (0.036F * ca - 0.010F * cb + 0.019F * cc);
        float nz = -fuerza * 3 * (0.016F * ca + 0.024F * cb + 0.016F * cc);
        float nl = (float) Math.sqrt(nx * nx + 1 + nz * nz);
        nx /= nl;
        float ny = 1 / nl;
        nz /= nl;

        float ry = y - cy;
        float d = (float) Math.sqrt(rx * rx + ry * ry + rz * rz) + 1.0e-4F;
        float frente = Math.abs((nx * rx + ny * ry + nz * rz) / d);
        float borde = (float) Math.pow(1 - frente, 3);
        float hx = 0.35F - rx / d, hy = 0.85F - ry / d, hz = 0.39F - rz / d;
        float h = (float) Math.sqrt(hx * hx + hy * hy + hz * hz) + 1.0e-4F;
        float brillo = (float) Math.pow(Math.max(0, (nx * hx + ny * hy + nz * hz) / h), 80) * 0.7F;
        float r = (0.04F + 0.35F * borde + brillo) * luz;
        float g = (0.25F + 0.38F * borde + 0.3F * nz + brillo) * luz;
        float azul = (0.55F + 0.30F * borde + 0.3F * nz + brillo) * luz;
        float alfa = Math.min(0.96F, 0.80F + 0.18F * borde + brillo);
        float n = niebla1 > niebla0 ? Math.max(0, Math.min(1, (lejania - niebla0) / (niebla1 - niebla0))) : 0;
        r += (colorNiebla[0] - r) * n;
        g += (colorNiebla[1] - g) * n;
        azul += (colorNiebla[2] - azul) * n;
        buffer.addVertex(rx, ry, rz).setColor(limite(r), limite(g), limite(azul), alfa);
    }

    private static float limite(float v) {
        return Math.max(0, Math.min(1, v));
    }
}
