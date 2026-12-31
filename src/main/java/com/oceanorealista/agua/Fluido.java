package com.oceanorealista.agua;

import java.util.Arrays;

/** Simulacion de gotas (relajacion de doble densidad). Java puro; unidades en bloques. */
public class Fluido {
    public interface Solidos { boolean solido(int x, int y, int z); }

    public static final int MAX = 4500;
    static final float H = 0.31F, GRAVEDAD = 0.007F, REPOSO = 7.0F, K = 0.012F, K_CERCA = 0.01F;

    public final float[] x = new float[MAX], y = new float[MAX], z = new float[MAX];
    private final float[] vx = new float[MAX], vy = new float[MAX], vz = new float[MAX];
    private final float[] ax = new float[MAX], ay = new float[MAX], az = new float[MAX];
    private final int[] sig = new int[MAX];
    private final int[] vecinos = new int[64];
    private final float[] q = new float[64];
    private final int[] tabla = new int[16384];
    private final long[] celda = new long[MAX];
    public int n;
    private final int[] contactos = new int[MAX];
    private final java.util.Random azar = new java.util.Random();

    public void agregar(float px, float py, float pz, float sx, float sy, float sz) {
        if (n >= MAX) return;
        x[n] = px; y[n] = py; z[n] = pz;
        vx[n] = sx; vy[n] = sy; vz[n] = sz;
        n++;
    }

    /** Llena de golpe un cubo de 1x1x1 con 900 gotas (10 x 9 x 10). */
    public boolean agregarCubo(float bx, float by, float bz) {
        if (n + 900 > MAX) return false;
        for (int i = 0; i < 10; i++)
            for (int j = 0; j < 9; j++)
                for (int k = 0; k < 10; k++)
                    agregar(bx + (i + 0.5F) / 10, by + (j + 0.5F) / 9, bz + (k + 0.5F) / 10,
                            (azar.nextFloat() - 0.5F) * 0.002F, 0, (azar.nextFloat() - 0.5F) * 0.002F);
        return true;
    }

    public void quitar(int i) {
        n--;
        x[i] = x[n]; y[i] = y[n]; z[i] = z[n];
        vx[i] = vx[n]; vy[i] = vy[n]; vz[i] = vz[n];
    }

    /** Quita gotas sueltas y quietas, y las que se alejaron demasiado. */
    public void evaporar() {
        for (int i = n - 1; i >= 0; i--) {
            boolean lejos = y[i] < -20 || Math.abs(x[i]) > 12 || Math.abs(z[i]) > 12 || y[i] > 20;
            boolean suelta = contactos[i] < 3 && Math.abs(vy[i]) < 0.01F && azar.nextInt(60) == 0;
            if (lejos || suelta) { contactos[i] = contactos[n - 1]; quitar(i); }
        }
    }

    /** Quita las gotas que caen dentro de agua normal. */
    public void absorber(Solidos aguaDelMundo) {
        for (int i = n - 1; i >= 0; i--) {
            if (aguaDelMundo.solido(suelo(x[i]), suelo(y[i]), suelo(z[i]))) { contactos[i] = contactos[n - 1]; quitar(i); }
        }
    }

    public void vaciar() { n = 0; }

    private static long clave(int cx, int cy, int cz) {
        return ((long) (cx & 0x1FFFFF) << 42) | ((long) (cy & 0x1FFFFF) << 21) | (cz & 0x1FFFFF);
    }

    private static int indice(long c) { return (int) ((c * 0x9E3779B97F4A7C15L) >>> 50); }

    private static int suelo(float v) { return (int) Math.floor(v); }

    /** Un subpaso. Devuelve la velocidad media. */
    public float paso(Solidos mundo) {
        for (int i = 0; i < n; i++) {
            vy[i] -= GRAVEDAD;
            ax[i] = x[i]; ay[i] = y[i]; az[i] = z[i];
            x[i] += vx[i]; y[i] += vy[i]; z[i] += vz[i];
        }
        Arrays.fill(tabla, -1);
        for (int i = 0; i < n; i++) {
            celda[i] = clave(suelo(x[i] / H), suelo(y[i] / H), suelo(z[i] / H));
            int h = indice(celda[i]);
            sig[i] = tabla[h];
            tabla[h] = i;
        }
        for (int i = 0; i < n; i++) relajar(i);
        float total = 0;
        for (int i = 0; i < n; i++) {
            chocar(mundo, i);
            total += (float) Math.sqrt(vx[i] * vx[i] + vy[i] * vy[i] + vz[i] * vz[i]);
        }
        return n == 0 ? 0 : total / n;
    }

    private void relajar(int i) {
        int cx = suelo(x[i] / H), cy = suelo(y[i] / H), cz = suelo(z[i] / H);
        int total = 0;
        float densidad = 0, cerca = 0;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) {
            long buscada = clave(cx + a, cy + b, cz + c);
            for (int j = tabla[indice(buscada)]; j >= 0 && total < 64; j = sig[j]) {
                if (j == i || celda[j] != buscada) continue;
                float dx = x[j] - x[i], dy = y[j] - y[i], dz = z[j] - z[i];
                float d2 = dx * dx + dy * dy + dz * dz;
                if (d2 >= H * H) continue;
                float f = 1 - (float) Math.sqrt(d2) / H;
                densidad += f * f;
                cerca += f * f * f;
                vecinos[total] = j;
                q[total++] = f;
            }
        }
        contactos[i] = total;
        float presion = K * (densidad - REPOSO);
        // Sin presion negativa fuerte: evita grumos, deja algo de tension superficial
        if (presion < 0) presion *= 0.15F;
        float presionCerca = K_CERCA * cerca;
        presion = Math.min(presion, 0.03F);
        presionCerca = Math.min(presionCerca, 0.03F);
        for (int k = 0; k < total; k++) {
            int j = vecinos[k];
            float dx = x[j] - x[i], dy = y[j] - y[i], dz = z[j] - z[i];
            float d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 1.0e-5F) { dx = 0.001F * (i < j ? 1 : -1); d = 0.001F; }
            float f = q[k];
            float m = (presion * f + presionCerca * f * f) * 0.5F;
            // viscosidad ligera
            float acercamiento = ((vx[i] - vx[j]) * dx + (vy[i] - vy[j]) * dy + (vz[i] - vz[j]) * dz) / d;
            if (acercamiento > 0) m += 0.02F * f * acercamiento;
            m = Math.max(-0.004F, Math.min(0.004F, m));
            float ex = dx / d * m, ey = dy / d * m, ez = dz / d * m;
            x[j] += ex; y[j] += ey; z[j] += ez;
            x[i] -= ex; y[i] -= ey; z[i] -= ez;
        }
    }

    private static boolean dentro(Solidos m, float px, float py, float pz) {
        return m.solido(suelo(px), suelo(py), suelo(pz));
    }

    private static float limitar(float v) { return Math.max(-0.3F, Math.min(0.3F, v)); }

    private void chocar(Solidos m, int i) {
        float dx = limitar(x[i] - ax[i]), dy = limitar(y[i] - ay[i]), dz = limitar(z[i] - az[i]);
        float px = ax[i], py = ay[i], pz = az[i];
        if (dentro(m, px + dx, py, pz)) dx = 0; else px += dx;
        if (dentro(m, px, py + dy, pz)) { dy = 0; } else py += dy;
        if (dentro(m, px, py, pz + dz)) dz = 0; else pz += dz;
        x[i] = px; y[i] = py; z[i] = pz;
        // Tope de velocidad: nada sale disparado, y hacia arriba todavia menos
        float v2 = dx * dx + dy * dy + dz * dz;
        if (v2 > 0.0196F) {
            float f = 0.14F / (float) Math.sqrt(v2);
            dx *= f; dy *= f; dz *= f;
        }
        if (dy > 0.045F) dy = 0.045F;
        vx[i] = dx * 0.998F; vy[i] = dy * 0.998F; vz[i] = dz * 0.998F;
    }
}
