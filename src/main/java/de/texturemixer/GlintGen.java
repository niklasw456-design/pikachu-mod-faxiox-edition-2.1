package de.texturemixer;

/**
 * Fertige Glint-Muster, die nahtlos kacheln und per Code erzeugt werden (kein Texturpack nötig).
 * Der Glint wird im Spiel auf Schwarz addiert und von Minecraft über das Item geschoben, deshalb sind die
 * Muster Farben auf schwarzem Grund. Alle Muster sind fließend und nicht im Standard-Look.
 */
public final class GlintGen {
    private GlintGen() {
    }

    public static final int SIZE = 128;
    public static final String[] NAMES = {"Galaxy", "Aqua", "Liquid Chrome", "Inferno", "Aurora", "Holo"};

    /** Pixel (ARGB) eines Musters; strength 0.2..2.0, tint = RGB oder -1 für die Originalfarben des Musters. */
    public static int[] pixels(int preset, float strength, int tint) {
        int n = SIZE;
        int[] out = new int[n * n];
        float[] r = new float[n * n], g = new float[n * n], b = new float[n * n];
        float max = 0.001f;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                float u = x / (float) n, v = y / (float) n;
                float[] c = switch (preset) {
                    case 0 -> galaxy(u, v);
                    case 1 -> aqua(u, v);
                    case 2 -> chrome(u, v);
                    case 3 -> inferno(u, v);
                    case 4 -> aurora(u, v);
                    default -> holo(u, v);
                };
                int i = y * n + x;
                r[i] = c[0];
                g[i] = c[1];
                b[i] = c[2];
                max = Math.max(max, 0.299f * c[0] + 0.587f * c[1] + 0.114f * c[2]);
            }
        }
        float tr = tint >= 0 ? ((tint >> 16) & 255) / 255f : 0, tg = tint >= 0 ? ((tint >> 8) & 255) / 255f : 0,
                tb = tint >= 0 ? (tint & 255) / 255f : 0;
        for (int i = 0; i < n * n; i++) {
            float rr = r[i], gg = g[i], bb = b[i];
            if (tint >= 0) { // Form und Helligkeit bleiben, die Farbe wird die gewählte
                float l = Math.min(1f, (0.299f * rr + 0.587f * gg + 0.114f * bb) / max);
                rr = tr * l;
                gg = tg * l;
                bb = tb * l;
            }
            out[i] = 0xFF000000 | to8(rr * strength) << 16 | to8(gg * strength) << 8 | to8(bb * strength);
        }
        return out;
    }

    private static int to8(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255f)));
    }

    // ---------------------------------------------------------------- Muster

    private static float[] galaxy(float u, float v) {
        float neb = fbm(u, v, 3, 4, 11);
        float neb2 = fbm(u + 0.37f, v + 0.11f, 4, 3, 23);
        float a = smooth(0.25f, 0.85f, neb);
        float[] c = {0.05f + 0.45f * a * (0.6f + 0.4f * neb2), 0.04f + 0.14f * a + 0.30f * neb2 * a, 0.18f + 0.55f * a};
        float[] star = stars(u, v, 28, 7, 0.90f);
        float[] bigStar = stars(u, v, 12, 19, 0.955f);
        for (int k = 0; k < 3; k++) c[k] = Math.min(1.2f, c[k] * 0.8f + star[k] + bigStar[k] * 1.3f);
        return c;
    }

    private static float[] aqua(float u, float v) {
        float w = fbm(u, v, 3, 3, 5);
        float band = 0.5f + 0.5f * (float) Math.sin(Math.PI * 2 * (3 * u + 2 * v + w * 1.4f));
        float f = (float) Math.pow(band, 2.2);
        float band2 = 0.5f + 0.5f * (float) Math.sin(Math.PI * 2 * (2 * u - 3 * v + w * 1.1f));
        float f2 = (float) Math.pow(band2, 4);
        float[] sp = stars(u, v, 22, 3, 0.93f);
        return new float[] {0.05f * f + f2 * 0.45f + sp[0], 0.75f * f + f2 * 0.8f + sp[1], 0.95f * f + f2 * 0.9f + sp[2]};
    }

    private static float[] chrome(float u, float v) {
        float w = fbm(u, v, 3, 3, 31);
        float t = 2 * u + 3 * v + w * 1.3f;
        float band = 0.5f + 0.5f * (float) Math.sin(Math.PI * 2 * t);
        float c1 = (float) Math.pow(band, 1.7);
        float c2 = (float) Math.pow(0.5f + 0.5f * Math.sin(Math.PI * 2 * (t * 2 + 0.2f)), 7);
        float l = 0.10f + 0.65f * c1 + 0.85f * c2;
        // Stahlblau in den Tiefen, Weiß in den Lichtern: wie flüssiges Metall
        return new float[] {l * (0.70f + 0.30f * c2), l * (0.78f + 0.22f * c2), l * (0.92f + 0.08f * c2)};
    }

    private static float[] inferno(float u, float v) {
        float f = fbm(u, v, 4, 5, 41);
        float flame = smooth(0.30f, 0.95f, f + 0.25f * (float) Math.sin(Math.PI * 2 * 2 * v + f * 4));
        float[] c = {Math.min(1f, flame * 1.6f), Math.min(1f, Math.max(0, flame - 0.35f) * 1.5f), Math.max(0, flame - 0.8f) * 1.2f};
        c[0] *= 0.9f;
        return c;
    }

    private static float[] aurora(float u, float v) {
        float w = fbm(u, v, 3, 3, 53);
        float a = 0.5f + 0.5f * (float) Math.sin(Math.PI * 2 * (2 * u + w * 1.6f));
        float b = 0.5f + 0.5f * (float) Math.sin(Math.PI * 2 * (3 * v + w * 1.2f + u));
        float ga = (float) Math.pow(a, 2.2), vb = (float) Math.pow(b, 3);
        return new float[] {0.15f * ga + 0.55f * vb, 0.95f * ga + 0.2f * vb, 0.55f * ga + 0.95f * vb};
    }

    private static float[] holo(float u, float v) {
        float w = fbm(u, v, 3, 3, 67);
        float hue = (2 * u + v + w * 0.9f) % 1f;
        if (hue < 0) hue += 1f;
        float l = 0.25f + 0.55f * (0.5f + 0.5f * (float) Math.sin(Math.PI * 2 * (3 * u - 2 * v + w * 1.5f)));
        float[] rgb = hsv(hue, 0.75f, l);
        float[] sp = stars(u, v, 24, 13, 0.95f);
        return new float[] {rgb[0] + sp[0], rgb[1] + sp[1], rgb[2] + sp[2]};
    }

    // ---------------------------------------------------------------- Bausteine

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
        return t * t * (3f - 2f * t);
    }

    private static float[] hsv(float h, float s, float v) {
        float h6 = h * 6f;
        int i = (int) Math.floor(h6) % 6;
        float f = h6 - (float) Math.floor(h6);
        float p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        return switch (i) {
            case 0 -> new float[] {v, t, p};
            case 1 -> new float[] {q, v, p};
            case 2 -> new float[] {p, v, t};
            case 3 -> new float[] {p, q, v};
            case 4 -> new float[] {t, p, v};
            default -> new float[] {v, p, q};
        };
    }

    private static float hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /** Nahtloser Wertrauschen: cells Zellen pro Kachel. */
    private static float noise(float u, float v, int cells, int seed) {
        float x = u * cells, y = v * cells;
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        float fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        int xa = Math.floorMod(x0, cells), xb = Math.floorMod(x0 + 1, cells);
        int ya = Math.floorMod(y0, cells), yb = Math.floorMod(y0 + 1, cells);
        float a = hash(xa, ya, seed), b = hash(xb, ya, seed), c = hash(xa, yb, seed), d = hash(xb, yb, seed);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    }

    private static float fbm(float u, float v, int cells, int octaves, int seed) {
        float sum = 0, amp = 0.5f, norm = 0;
        int c = cells;
        for (int o = 0; o < octaves; o++) {
            sum += amp * noise(u, v, c, seed + o * 17);
            norm += amp;
            amp *= 0.5f;
            c *= 2;
        }
        return sum / norm;
    }

    /** Funkelnde Sterne auf einem Raster; selten, mit weichem Rand und wechselnden Farben. */
    private static float[] stars(float u, float v, int grid, int seed, float threshold) {
        float x = u * grid, y = v * grid;
        int cx = (int) Math.floor(x), cy = (int) Math.floor(y);
        float[] out = {0, 0, 0};
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int gx = Math.floorMod(cx + dx, grid), gy = Math.floorMod(cy + dy, grid);
                float h = hash(gx, gy, seed);
                if (h < threshold) continue;
                float px = cx + dx + 0.2f + 0.6f * hash(gx, gy, seed + 1);
                float py = cy + dy + 0.2f + 0.6f * hash(gx, gy, seed + 2);
                float d2 = (x - px) * (x - px) + (y - py) * (y - py);
                float strength = (float) Math.exp(-d2 * 14f) * (0.6f + 0.4f * hash(gx, gy, seed + 3));
                float cs = hash(gx, gy, seed + 4);
                float[] col = cs < 0.25f ? new float[] {1f, 1f, 1f} : cs < 0.5f ? new float[] {0.4f, 0.9f, 1f}
                        : cs < 0.75f ? new float[] {1f, 0.55f, 0.9f} : new float[] {1f, 0.9f, 0.5f};
                for (int k = 0; k < 3; k++) out[k] += col[k] * strength;
            }
        }
        return out;
    }
}
