package studio.tracing.paper;

import java.util.Arrays;

public final class OutlineCheck {
    public static void main(String[] args) {
        int[] flat = new int[49];
        Arrays.fill(flat, 0xffffffff);
        for (int pixel : Outline.extract(flat, 7, 7)) assert pixel >>> 24 == 0;

        for (int y = 0; y < 7; y++) {
            for (int x = 0; x < 3; x++) flat[y * 7 + x] = 0xff000000;
        }
        int[] lines = Outline.extract(flat, 7, 7);
        assert lines[3 * 7 + 1] >>> 24 == 0;
        assert lines[3 * 7 + 2] >>> 24 == 255;
        assert lines[3 * 7 + 3] >>> 24 == 255;
        assert lines[3 * 7 + 4] >>> 24 == 0;
        Arrays.fill(flat, 0x00000000);
        for (int pixel : Outline.extract(flat, 7, 7)) assert pixel >>> 24 == 0;
        System.out.println("Outline checks passed.");
    }
}
