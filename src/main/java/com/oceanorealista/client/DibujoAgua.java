package com.oceanorealista.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.oceanorealista.OceanoRealista;
import com.oceanorealista.agua.Malla;
import com.oceanorealista.agua.Simulacion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;

@EventBusSubscriber(modid = OceanoRealista.ID, value = Dist.CLIENT)
public class DibujoAgua {
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            Simulacion.limpiar();
            Oceano.limpiar();
        } else if (!mc.isPaused() && mc.player != null) {
            Oceano.tick(mc.level, mc.player.blockPosition(), mc.options.getEffectiveRenderDistance());
            Simulacion.tick(mc.level);
        }
    }

    @SubscribeEvent
    public static void dibujar(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Malla malla = Simulacion.MALLA;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        Vec3 camara = event.getCamera().getPosition();
        float ox = (float) (Simulacion.origen.getX() - camara.x);
        float oy = (float) (Simulacion.origen.getY() - camara.y);
        float oz = (float) (Simulacion.origen.getZ() - camara.z);
        float luz = 0.25F + 0.75F * mc.level.getMaxLocalRawBrightness(Simulacion.origen) / 15.0F;

        Matrix4fStack vista = RenderSystem.getModelViewStack();
        vista.pushMatrix();
        vista.identity();
        vista.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Oceano.dibujar(mc.level, camara);

        if (malla.largo > 0) {
        RenderSystem.depthMask(false);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float[] d = malla.datos;
        for (int i = 0; i + 5 < malla.largo; i += 6) {
            float x = ox + d[i], y = oy + d[i + 1], z = oz + d[i + 2];
            float nx = d[i + 3], ny = d[i + 4], nz = d[i + 5];
            float l = (float) Math.sqrt(x * x + y * y + z * z) + 1.0e-5F;
            float frente = Math.abs((nx * x + ny * y + nz * z) / l);
            float borde = (1 - frente) * (1 - frente);
            // brillo especular de una luz alta
            float hx = 0.35F - x / l, hy = 0.85F - y / l, hz = 0.39F - z / l;
            float h = (float) Math.sqrt(hx * hx + hy * hy + hz * hz) + 1.0e-5F;
            float brillo = (float) Math.pow(Math.max(0, (nx * hx + ny * hy + nz * hz) / h), 40);
            float r = Math.min(1, (0.10F + 0.45F * borde + brillo) * luz);
            float g = Math.min(1, (0.38F + 0.38F * borde + brillo) * luz);
            float b = Math.min(1, (0.72F + 0.25F * borde + brillo) * luz);
            float alfa = Math.min(0.92F, 0.42F + 0.40F * borde + 0.6F * brillo);
            buffer.addVertex(x, y, z).setColor(r, g, b, alfa);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        }

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        vista.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }
}
