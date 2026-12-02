package studio.tracing.paper;

final class Outline {
    static int[] extract(int[] pixels, int width, int height) {
        int[] luminance = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int color = pixels[i];
            int alpha = color >>> 24;
            int gray = (54 * (color >>> 16 & 255) + 183 * (color >>> 8 & 255) + 19 * (color & 255)) >>> 8;
            luminance[i] = (gray * alpha + 255 * (255 - alpha)) / 255;
        }
        int[] lines = new int[pixels.length];
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int i = y * width + x;
                int a = luminance[i - width - 1];
                int b = luminance[i - width];
                int c = luminance[i - width + 1];
                int d = luminance[i - 1];
                int f = luminance[i + 1];
                int g = luminance[i + width - 1];
                int h = luminance[i + width];
                int j = luminance[i + width + 1];
                int gx = c + 2 * f + j - a - 2 * d - g;
                int gy = g + 2 * h + j - a - 2 * b - c;
                int strength = Math.abs(gx) + Math.abs(gy);
                int alpha = Math.min(255, Math.max(0, (strength - 50) * 3 / 2));
                lines[i] = alpha << 24 | 0x172820;
            }
        }
        return lines;
    }
}
