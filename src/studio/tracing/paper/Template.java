package studio.tracing.paper;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

final class Template {
    final Bitmap photo;
    final Bitmap outline;

    Template(Bitmap photo) {
        this.photo = photo;
        int width = photo.getWidth();
        int height = photo.getHeight();
        int[] colors = new int[width * height];
        photo.getPixels(colors, 0, width, 0, 0, width, height);
        outline = Bitmap.createBitmap(Outline.extract(colors, width, height), width, height, Bitmap.Config.ARGB_8888);
    }

    static Template sample() {
        Bitmap image = Bitmap.createBitmap(640, 800, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path path = new Path();
        canvas.drawColor(0xfff3e8d2);
        ink.setColor(0x28a18362);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(2);
        canvas.drawRoundRect(22, 22, 618, 778, 13, 13, ink);
        ink.setColor(0xff335746);
        ink.setStrokeWidth(5);
        ink.setStrokeCap(Paint.Cap.ROUND);
        path.moveTo(198, 707);
        path.cubicTo(297, 616, 380, 401, 421, 121);
        canvas.drawPath(path, ink);

        float[][] left = {{269,618,134,505}, {299,566,125,419}, {326,511,128,340},
            {349,451,164,280}, {368,394,210,220}, {386,331,259,167}, {401,270,317,130}};
        float[][] right = {{270,618,464,544}, {300,565,497,475}, {327,509,513,405},
            {349,451,525,333}, {369,394,538,261}, {386,331,532,202}, {401,270,515,151}, {412,208,491,121}};
        for (int i = 0; i < left.length; i++) {
            leaf(canvas, ink, path, left[i], i % 2 == 0 ? 0xff537c60 : 0xff648970);
        }
        for (int i = 0; i < right.length; i++) {
            leaf(canvas, ink, path, right[i], i % 2 == 0 ? 0xff81966b : 0xff5d805e);
        }
        leaf(canvas, ink, path, new float[]{415,186,431,72}, 0xff648970);
        return new Template(image);
    }

    private static void leaf(Canvas canvas, Paint ink, Path path, float[] points, int fill) {
        float x = points[0], y = points[1];
        float dx = points[2] - x, dy = points[3] - y;
        path.reset();
        path.moveTo(x, y);
        path.cubicTo(x + dx * .20f + dy * .09f, y + dy * .18f - dx * .13f,
            x + dx * .57f + dy * .22f, y + dy * .84f - dx * .24f, x + dx, y + dy);
        path.cubicTo(x + dx * .75f - dy * .12f, y + dy * .42f + dx * .16f,
            x + dx * .39f - dy * .15f, y + dy * .13f + dx * .12f, x, y);
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(fill);
        canvas.drawPath(path, ink);
        ink.setStyle(Paint.Style.STROKE);
        ink.setStrokeWidth(2.2f);
        ink.setColor(0xff315747);
        canvas.drawPath(path, ink);
        path.reset();
        path.moveTo(x, y);
        path.quadTo(x + dx * .51f - dy * .05f, y + dy * .37f, x + dx, y + dy);
        ink.setColor(Color.argb(190, 217, 224, 172));
        canvas.drawPath(path, ink);
    }
}
