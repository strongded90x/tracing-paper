package studio.tracing.paper;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

final class TracingView extends View {
    private static final int PAPER = 0xffeee4d2;
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final Path clip = new Path();
    private final float dp;
    private Template template;
    private Bitmap live;
    private int opacity = 48;
    private boolean outline;
    private boolean locked;
    private float zoom = 1;
    private float dx, dy;
    private float lastX, lastY, lastSpan;
    private int quarterTurns;
    private boolean dragging;

    TracingView(Context context) {
        super(context);
        dp = getResources().getDisplayMetrics().density;
        setContentDescription("Шаблон. Один палец перемещает его, два пальца меняют размер.");
    }

    void setTemplate(Template template) {
        this.template = template;
        zoom = 1;
        dx = dy = 0;
        quarterTurns = 0;
        invalidate();
    }

    void frame(int[] pixels, int width, int height) {
        if (live == null || live.getWidth() != width || live.getHeight() != height) {
            live = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            live.setHasAlpha(false);
        }
        live.setPixels(pixels, 0, width, 0, 0, width, height);
        invalidate();
    }

    void clearCamera() {
        live = null;
        invalidate();
    }

    void setOpacity(int value) {
        opacity = value;
        invalidate();
    }

    void setOutline(boolean enabled) {
        outline = enabled;
        invalidate();
    }

    void setLocked(boolean locked) {
        this.locked = locked;
        setContentDescription(locked ? "Шаблон закреплён." :
            "Шаблон. Один палец перемещает его, два пальца меняют размер.");
        if (locked) finishGesture();
    }

    void rotate() {
        if (locked) return;
        quarterTurns = (quarterTurns + 1) % 4;
        invalidate();
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        clip.reset();
        clip.addRoundRect(new RectF(0, 0, width, height), 18 * dp, 18 * dp, Path.Direction.CW);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        canvas.save();
        canvas.clipPath(clip);
        if (live == null) {
            canvas.drawColor(PAPER);
            ink.setColor(0x2289765e);
            for (float y = 19 * dp; y < height; y += 13 * dp) {
                for (float x = 19 * dp; x < width; x += 13 * dp) canvas.drawCircle(x, y, .65f * dp, ink);
            }
        } else {
            float cameraScale = Math.max(width / live.getWidth(), height / live.getHeight());
            float halfWidth = live.getWidth() * cameraScale / 2;
            float halfHeight = live.getHeight() * cameraScale / 2;
            bounds.set(width / 2 - halfWidth, height / 2 - halfHeight, width / 2 + halfWidth, height / 2 + halfHeight);
            bitmapPaint.setAlpha(255);
            canvas.drawBitmap(live, null, bounds, bitmapPaint);
        }
        if (template != null) {
            Bitmap image = outline ? template.outline : template.photo;
            float sourceWidth = quarterTurns % 2 == 0 ? image.getWidth() : image.getHeight();
            float sourceHeight = quarterTurns % 2 == 0 ? image.getHeight() : image.getWidth();
            float scale = Math.min(width * .79f / sourceWidth, height * .82f / sourceHeight) * zoom;
            float halfWidth = image.getWidth() * scale / 2;
            float halfHeight = image.getHeight() * scale / 2;
            bounds.set(-halfWidth, -halfHeight, halfWidth, halfHeight);
            canvas.save();
            canvas.translate(width / 2 + dx, height / 2 + dy);
            canvas.rotate(quarterTurns * 90);
            bitmapPaint.setAlpha(Math.round(opacity * 2.55f));
            canvas.drawBitmap(image, null, bounds, bitmapPaint);
            canvas.restore();
        }
        canvas.restore();
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (locked || template == null) return false;
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                dragging = true;
                anchor(event, -1, false);
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                anchor(event, -1, false);
                break;
            case MotionEvent.ACTION_MOVE:
                if (dragging) anchor(event, -1, true);
                break;
            case MotionEvent.ACTION_POINTER_UP:
                anchor(event, event.getActionIndex(), false);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                finishGesture();
                break;
            default:
                break;
        }
        return true;
    }

    private void anchor(MotionEvent event, int skip, boolean apply) {
        int first = skip == 0 ? 1 : 0;
        int second = first + 1;
        if (second == skip) second++;
        float x = event.getX(first);
        float y = event.getY(first);
        float span = 0;
        if (second < event.getPointerCount()) {
            float vx = event.getX(second) - x;
            float vy = event.getY(second) - y;
            x += vx / 2;
            y += vy / 2;
            span = (float) Math.hypot(vx, vy);
        }
        if (apply) {
            float oldZoom = zoom;
            if (span > 8 * dp && lastSpan > 8 * dp) zoom = Math.max(.2f, Math.min(6f, zoom * span / lastSpan));
            float ratio = zoom / oldZoom;
            dx = x - getWidth() / 2f + (getWidth() / 2f + dx - lastX) * ratio;
            dy = y - getHeight() / 2f + (getHeight() / 2f + dy - lastY) * ratio;
            dx = Math.max(-getWidth() * .48f, Math.min(getWidth() * .48f, dx));
            dy = Math.max(-getHeight() * .48f, Math.min(getHeight() * .48f, dy));
            invalidate();
        }
        lastSpan = span;
        lastX = x;
        lastY = y;
    }

    private void finishGesture() {
        dragging = false;
        lastSpan = 0;
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
    }
}
