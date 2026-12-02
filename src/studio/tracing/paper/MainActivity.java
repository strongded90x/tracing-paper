package studio.tracing.paper;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.ImageDecoder;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.Surface;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity implements CameraFeed.Listener {
    private static final int PAPER = 0xfff8f3e9;
    private static final int INK = 0xff253d33;
    private static final int MUTED = 0xff514e44;
    private static final int CONTROL = 0xffe9e2d3;
    private static final int CAMERA_PERMISSION = 1;
    private static final int OPEN_PHOTO = 2;
    private final ExecutorService images = Executors.newSingleThreadExecutor();
    private CameraFeed feed;
    private TracingView tracing;
    private TextView templateLabel;
    private TextView notice;
    private Button cameraButton;
    private Button outlineButton;
    private Button rotateButton;
    private Button lockButton;
    private boolean resumed;
    private boolean cameraMode;
    private boolean outlined;
    private boolean locked;
    private int imageRequest;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarContrastEnforced(false);
        getWindow().setNavigationBarContrastEnforced(false);
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false);
        feed = new CameraFeed(this, this);
        makeScreen();
        images.execute(() -> {
            Template sample = Template.sample();
            runOnUiThread(() -> {
                if (!isDestroyed() && imageRequest == 0) tracing.setTemplate(sample);
            });
        });
    }

    private void makeScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(PAPER);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        page.setOnApplyWindowInsetsListener((view, insets) -> {
            var safe = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(dp(21) + safe.left, dp(12) + safe.top, dp(21) + safe.right, dp(11) + safe.bottom);
            return WindowInsets.CONSUMED;
        });
        setContentView(scroll);

        LinearLayout head = row();
        TextView title = label("Калька", 52, INK, Typeface.create("serif", Typeface.NORMAL));
        title.setLetterSpacing(-.065f);
        title.setAccessibilityHeading(true);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button pick = button("Выбрать фото", true);
        pick.setOnClickListener(view -> chooseImage());
        head.addView(pick, new LinearLayout.LayoutParams(-2, dp(48)));
        page.addView(head);
        TextView instructions = label("Наведи камеру на лист и обводи шаблон, глядя в экран.", 14, MUTED, Typeface.DEFAULT);
        add(page, instructions, -2, 6, 12);

        FrameLayout stage = new FrameLayout(this);
        tracing = new TracingView(this);
        stage.addView(tracing, new FrameLayout.LayoutParams(-1, -1));
        templateLabel = label("ОБРАЗЕЦ", 10, PAPER, Typeface.MONOSPACE);
        templateLabel.setLetterSpacing(.06f);
        templateLabel.setPadding(dp(10), dp(8), dp(10), dp(8));
        templateLabel.setBackground(shape(0xe8253d33, 9));
        FrameLayout.LayoutParams badge = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        badge.setMargins(dp(11), dp(11), 0, 0);
        stage.addView(templateLabel, badge);
        cameraButton = button("Камера", true);
        cameraButton.setOnClickListener(view -> toggleCamera());
        FrameLayout.LayoutParams cameraPlacement = new FrameLayout.LayoutParams(-2, dp(48), Gravity.TOP | Gravity.END);
        cameraPlacement.setMargins(0, dp(10), dp(10), 0);
        stage.addView(cameraButton, cameraPlacement);
        notice = label("", 14, PAPER, Typeface.DEFAULT);
        notice.setGravity(Gravity.CENTER);
        notice.setPadding(dp(14), dp(9), dp(14), dp(9));
        notice.setBackground(shape(0xe8253d33, 9));
        FrameLayout.LayoutParams note = new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER);
        note.setMargins(dp(15), 0, dp(15), 0);
        stage.addView(notice, note);
        notice.setVisibility(View.GONE);
        page.addView(stage, new LinearLayout.LayoutParams(-1, dp(235), 1));

        LinearLayout opacityRow = row();
        TextView opacityLabel = label("Видимость шаблона", 14, INK, Typeface.DEFAULT);
        opacityRow.addView(opacityLabel, new LinearLayout.LayoutParams(0, -2, 1));
        TextView percentage = label("48%", 13, INK, Typeface.MONOSPACE);
        opacityRow.addView(percentage);
        add(page, opacityRow, -2, 14, 0);
        SeekBar opacity = new SeekBar(this);
        opacity.setMax(100);
        opacity.setProgress(48);
        opacity.setProgressTintList(ColorStateList.valueOf(INK));
        opacity.setProgressBackgroundTintList(ColorStateList.valueOf(0xffcbc0aa));
        opacity.setThumbTintList(ColorStateList.valueOf(INK));
        opacity.setContentDescription("Видимость шаблона");
        opacity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                tracing.setOpacity(value);
                percentage.setText(value + "%");
                bar.setStateDescription(value + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        opacity.setStateDescription("48%");
        add(page, opacity, dp(45), 0, 6);

        LinearLayout tools = row();
        outlineButton = button("Контур", false);
        rotateButton = button("Повернуть", false);
        lockButton = button("Закрепить", false);
        outlineButton.setOnClickListener(view -> {
            outlined = !outlined;
            tracing.setOutline(outlined);
            style(outlineButton, outlined);
            outlineButton.setStateDescription(outlined ? "Включён" : "Выключен");
        });
        rotateButton.setOnClickListener(view -> tracing.rotate());
        lockButton.setOnClickListener(view -> lock(!locked));
        addTool(tools, outlineButton, true);
        addTool(tools, rotateButton, true);
        addTool(tools, lockButton, false);
        page.addView(tools);
    }

    private void lock(boolean enabled) {
        locked = enabled;
        tracing.setLocked(enabled);
        rotateButton.setEnabled(!enabled);
        lockButton.setText(enabled ? "Открепить" : "Закрепить");
        style(lockButton, enabled);
    }

    private void chooseImage() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(picker, OPEN_PHOTO);
        } catch (android.content.ActivityNotFoundException missing) {
            alert("В системе недоступен выбор изображений");
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != OPEN_PHOTO || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri image = data.getData();
        int ticket = ++imageRequest;
        templateLabel.setText("ЗАГРУЗКА…");
        images.execute(() -> {
            try {
                var source = ImageDecoder.createSource(getContentResolver(), image);
                var photo = ImageDecoder.decodeBitmap(source, (decoder, info, origin) -> {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int width = info.getSize().getWidth();
                    int height = info.getSize().getHeight();
                    float scale = Math.min(1f, 1280f / Math.max(width, height));
                    if (scale < 1) decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                        Math.max(1, Math.round(height * scale)));
                });
                Template template = new Template(photo);
                runOnUiThread(() -> {
                    if (isDestroyed() || ticket != imageRequest) return;
                    tracing.setTemplate(template);
                    lock(false);
                    templateLabel.setText("ТВОЁ ФОТО");
                });
            } catch (IOException | RuntimeException unavailable) {
                runOnUiThread(() -> {
                    if (isDestroyed() || ticket != imageRequest) return;
                    templateLabel.setText("ШАБЛОН");
                    alert("Не удалось открыть изображение");
                });
            }
        });
    }

    private void toggleCamera() {
        if (cameraMode) {
            cameraMode = false;
            stopCamera();
            return;
        }
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cameraMode = true;
            startCamera();
        } else if (getPreferences(MODE_PRIVATE).getBoolean("asked", false)
            && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } else {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION);
        }
    }

    private void startCamera() {
        if (!resumed || !cameraMode) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraMode = false;
            stopCamera();
            return;
        }
        cameraButton.setText("Выключить");
        cameraButton.setContentDescription("Выключить камеру");
        notice.setText("Открываю камеру…");
        notice.setVisibility(View.VISIBLE);
        int rotation = switch (getDisplay().getRotation()) {
            case Surface.ROTATION_90 -> 90;
            case Surface.ROTATION_180 -> 180;
            case Surface.ROTATION_270 -> 270;
            default -> 0;
        };
        feed.start(rotation);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void stopCamera() {
        feed.stop();
        tracing.clearCamera();
        cameraButton.setText("Камера");
        cameraButton.setContentDescription(null);
        notice.setVisibility(View.GONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    @Override public void frame(int[] pixels, int width, int height, long time) {
        if (!resumed || !cameraMode) return;
        if (notice.getVisibility() != View.GONE) notice.setVisibility(View.GONE);
        tracing.frame(pixels, width, height);
    }

    @Override public void unavailable() {
        if (!resumed || !cameraMode) return;
        cameraMode = false;
        stopCamera();
        alert("Камера недоступна. Можно продолжить с шаблоном.");
    }

    private void alert(String message) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show();
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != CAMERA_PERMISSION || results.length == 0) return;
        cameraMode = results[0] == PackageManager.PERMISSION_GRANTED;
        getPreferences(MODE_PRIVATE).edit().putBoolean("asked", !cameraMode).apply();
        if (cameraMode) startCamera();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        startCamera();
    }

    @Override protected void onPause() {
        resumed = false;
        stopCamera();
        super.onPause();
    }

    @Override protected void onDestroy() {
        feed.dispose();
        images.shutdownNow();
        super.onDestroy();
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void add(LinearLayout parent, View view, int height, int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, height);
        params.topMargin = dp(top);
        params.bottomMargin = dp(bottom);
        parent.addView(view, params);
    }

    private TextView label(String text, int size, int color, Typeface face) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(face);
        view.setIncludeFontPadding(false);
        return view;
    }

    private void addTool(LinearLayout row, Button button, boolean gap) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(0, dp(49), 1);
        if (gap) layout.rightMargin = dp(7);
        row.addView(button, layout);
    }

    private Button button(String text, boolean primary) {
        Button button = new Button(this);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setMinimumWidth(0);
        button.setMinWidth(0);
        button.setPadding(dp(10), 0, dp(10), 0);
        button.setStateListAnimator(null);
        style(button, primary);
        return button;
    }

    private void style(Button button, boolean primary) {
        button.setTextColor(new ColorStateList(new int[][]{new int[]{-android.R.attr.state_enabled}, new int[0]},
            new int[]{0xff827e74, primary ? PAPER : INK}));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x228d9d83),
            shape(primary ? INK : CONTROL, 12), null));
    }

    private GradientDrawable shape(int background, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(background);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }
}
