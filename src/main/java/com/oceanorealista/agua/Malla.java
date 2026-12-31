package com.oceanorealista.agua;

import java.util.Arrays;

/** Une las gotas en una superficie lisa (tetraedros marchantes). Java puro. */
public class Malla {
    static final float PASO = 0.125F, RADIO = 0.21F, NIVEL = 0.45F;
    private static final int[][] ESQUINAS = {{0,0,0},{1,0,0},{1,1,0},{0,1,0},{0,0,1},{1,0,1},{1,1,1},{0,1,1}};
    private static final int[][] TETRAS = {{0,5,1,6},{0,1,2,6},{0,2,3,6},{0,3,7,6},{0,7,4,6},{0,4,5,6}};

    /** Por vertice: x, y, z, nx, ny, nz. */
    public float[] datos = new float[6 * 3000];
    public int largo;

    private static final int LIMITE = 10_000_000;
    private float[] campo = new float[0];
    private int[] marca = new int[0];
    private int ox, oy, oz, tx, ty, tz, vuelta;
    private final float[] valor = new float[8];
    private final float[][] p = new float[8][3];

    private float en(int x, int y, int z) {
        int a = x - ox, b = y - oy, c = z - oz;
        if (a < 0 || b < 0 || c < 0 || a >= tx || b >= ty || c >= tz) return 0;
        return campo[(a * ty + b) * tz + c];
    }

    public void construir(Fluido f) {
        largo = 0;
        if (f.n == 0) return;
        int x0 = Integer.MAX_VALUE, y0 = x0, z0 = x0, x1 = Integer.MIN_VALUE, y1 = x1, z1 = x1;
        for (int i = 0; i < f.n; i++) {
            int a = (int) Math.floor(f.x[i] / PASO), b = (int) Math.floor(f.y[i] / PASO), c = (int) Math.floor(f.z[i] / PASO);
            x0 = Math.min(x0, a); x1 = Math.max(x1, a);
            y0 = Math.min(y0, b); y1 = Math.max(y1, b);
            z0 = Math.min(z0, c); z1 = Math.max(z1, c);
        }
        ox = x0 - 3; oy = y0 - 3; oz = z0 - 3;
        tx = x1 - x0 + 8; ty = y1 - y0 + 8; tz = z1 - z0 + 8;
        long total = (long) tx * ty * tz;
        if (total > LIMITE) return;
        if (campo.length < total) { campo = new float[(int) total]; marca = new int[(int) total]; vuelta = 0; }
        Arrays.fill(campo, 0, (int) total, 0);
        vuelta++;
        int alcance = (int) Math.ceil(RADIO / PASO);
        for (int i = 0; i < f.n; i++) {
            int cx = Math.round(f.x[i] / PASO), cy = Math.round(f.y[i] / PASO), cz = Math.round(f.z[i] / PASO);
            for (int a = -alcance; a <= alcance; a++) {
                float dx = (cx + a) * PASO - f.x[i];
                for (int b = -alcance; b <= alcance; b++) {
                    float dy = (cy + b) * PASO - f.y[i];
                    for (int c = -alcance; c <= alcance; c++) {
                        float dz = (cz + c) * PASO - f.z[i];
                        float t = 1 - (dx * dx + dy * dy + dz * dz) / (RADIO * RADIO);
                        int u = cx + a - ox, v = cy + b - oy, w = cz + c - oz;
                        if (t > 0 && u >= 0 && v >= 0 && w >= 0 && u < tx && v < ty && w < tz)
                            campo[(u * ty + v) * tz + w] += t * t * t;
                    }
                }
            }
        }
        for (int i = 0; i < f.n; i++) {
            int cx = (int) Math.floor(f.x[i] / PASO), cy = (int) Math.floor(f.y[i] / PASO), cz = (int) Math.floor(f.z[i] / PASO);
            for (int a = -2; a <= 2; a++)
                for (int b = -2; b <= 2; b++)
                    for (int c = -2; c <= 2; c++) cubo(cx + a, cy + b, cz + c);
        }
    }

    private void cubo(int x, int y, int z) {
        int a = x - ox, b = y - oy, c = z - oz;
        if (a < 0 || b < 0 || c < 0 || a >= tx || b >= ty || c >= tz) return;
        int indice = (a * ty + b) * tz + c;
        if (marca[indice] == vuelta) return;
        marca[indice] = vuelta;
        int llenos = 0;
        for (int k = 0; k < 8; k++) {
            valor[k] = en(x + ESQUINAS[k][0], y + ESQUINAS[k][1], z + ESQUINAS[k][2]);
            if (valor[k] > NIVEL) llenos++;
        }
        if (llenos == 0 || llenos == 8) return;
        for (int k = 0; k < 8; k++) {
            p[k][0] = x + ESQUINAS[k][0];
            p[k][1] = y + ESQUINAS[k][1];
            p[k][2] = z + ESQUINAS[k][2];
        }
        for (int[] t : TETRAS) tetra(t);
    }

    private void tetra(int[] t) {
        int[] in = new int[4], out = new int[4];
        int a = 0, b = 0;
        for (int v : t) {
            if (valor[v] > NIVEL) in[a++] = v; else out[b++] = v;
        }
        if (a == 1) {
            corte(in[0], out[0]); corte(in[0], out[1]); corte(in[0], out[2]);
        } else if (a == 3) {
            corte(out[0], in[0]); corte(out[0], in[1]); corte(out[0], in[2]);
        } else if (a == 2) {
            corte(in[0], out[0]); corte(in[0], out[1]); corte(in[1], out[1]);
            corte(in[0], out[0]); corte(in[1], out[1]); corte(in[1], out[0]);
        }
    }

    private void corte(int a, int b) {
        float t = (NIVEL - valor[a]) / (valor[b] - valor[a]);
        float gx = p[a][0] + (p[b][0] - p[a][0]) * t;
        float gy = p[a][1] + (p[b][1] - p[a][1]) * t;
        float gz = p[a][2] + (p[b][2] - p[a][2]) * t;
        int ix = Math.round(gx), iy = Math.round(gy), iz = Math.round(gz);
        float nx = en(ix - 1, iy, iz) - en(ix + 1, iy, iz);
        float ny = en(ix, iy - 1, iz) - en(ix, iy + 1, iz);
        float nz = en(ix, iy, iz - 1) - en(ix, iy, iz + 1);
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1.0e-6F) { nx = 0; ny = 1; nz = 0; l = 1; }
        if (largo + 6 > datos.length) datos = Arrays.copyOf(datos, datos.length * 2);
        datos[largo++] = gx * PASO;
        datos[largo++] = gy * PASO;
        datos[largo++] = gz * PASO;
        datos[largo++] = nx / l;
        datos[largo++] = ny / l;
        datos[largo++] = nz / l;
    }
}
