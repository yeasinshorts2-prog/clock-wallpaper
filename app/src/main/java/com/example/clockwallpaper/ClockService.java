package com.example.clockwallpaper;

import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.io.File;
import java.util.Calendar;

public class ClockService extends WallpaperService {
    @Override
    public Engine onCreateEngine() { return new ClockEngine(); }

    class ClockEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Runnable tick = this::draw;
        private boolean visible;
        private Bitmap image;
        private long imageTime = -1;

        @Override
        public void onVisibilityChanged(boolean v) {
            visible = v;
            if (v) draw(); else handler.removeCallbacks(tick);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder h, int f, int w, int ht) {
            draw();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder h) {
            visible = false;
            handler.removeCallbacks(tick);
        }

        private void draw() {
            handler.removeCallbacks(tick);
            SurfaceHolder holder = getSurfaceHolder();
            Canvas c = holder.lockCanvas();
            if (c != null) {
                try {
                    float x = c.getWidth() / 2f, y = c.getHeight() / 2f;
                    float r = Math.min(x, y) * 0.8f;
                    Calendar t = Calendar.getInstance();
                    int h = t.get(Calendar.HOUR);
                    int m = t.get(Calendar.MINUTE);
                    int s = t.get(Calendar.SECOND);

                    c.drawColor(Color.BLACK);
                    photo(c, x, y, r);
                    p.setColor(Color.WHITE);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(8);
                    c.drawCircle(x, y, r, p);
                    dial(c, x, y, r);
                    glow(c, x, y, r, s);
                    name(c, x, y, r);

                    hand(c, x, y, r * 0.45f, (h + m / 60f) * 30, 16, Color.WHITE);
                    hand(c, x, y, r * 0.65f, m * 6, 10, Color.CYAN);
                    hand(c, x, y, r * 0.85f, s * 6, 4, Color.RED);

                    p.setStyle(Paint.Style.FILL);
                    c.drawCircle(x, y, r * 0.03f, p);
                } finally {
                    holder.unlockCanvasAndPost(c);
                }
            }
            if (visible) handler.postDelayed(tick,
                    1000 - System.currentTimeMillis() % 1000);
        }

        // photo inside the circle, visibility set from the app
        private void photo(Canvas c, float x, float y, float r) {
            File file = new File(getFilesDir(), "photo.jpg");
            if (file.lastModified() != imageTime) {
                imageTime = file.lastModified();
                image = BitmapFactory.decodeFile(file.getPath());
            }
            if (image == null) return;

            float scale = 2 * r / Math.min(image.getWidth(), image.getHeight());
            Matrix m = new Matrix();
            m.setScale(scale, scale);
            m.postTranslate(x - image.getWidth() * scale / 2,
                    y - image.getHeight() * scale / 2);
            BitmapShader shader = new BitmapShader(image,
                    Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            shader.setLocalMatrix(m);

            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            paint.setShader(shader);
            int percent = getSharedPreferences("clock", MODE_PRIVATE)
                    .getInt("visibility", 20);
            paint.setAlpha(percent * 255 / 100);
            c.drawCircle(x, y, r, paint);
        }

        private void dial(Canvas c, float x, float y, float r) {
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.FILL);

            // 60 minute points
            for (int i = 0; i < 60; i++) {
                double a = Math.toRadians(i * 6 - 90);
                c.drawCircle(x + (float) Math.cos(a) * r * 0.92f,
                        y + (float) Math.sin(a) * r * 0.92f,
                        r * (i % 5 == 0 ? 0.018f : 0.008f), p);
            }

            // numbers 1 to 12
            p.setTextSize(r * 0.13f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            float middle = (p.ascent() + p.descent()) / 2;
            for (int n = 1; n <= 12; n++) {
                double a = Math.toRadians(n * 30 - 90);
                c.drawText(String.valueOf(n),
                        x + (float) Math.cos(a) * r * 0.77f,
                        y + (float) Math.sin(a) * r * 0.77f - middle, p);
            }
        }

        // light up the point in front of the second hand
        private void glow(Canvas c, float x, float y, float r, int s) {
            double a = Math.toRadians(s * 6 - 90);
            float px = x + (float) Math.cos(a) * r * 0.92f;
            float py = y + (float) Math.sin(a) * r * 0.92f;

            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.argb(50, 255, 230, 0));
            c.drawCircle(px, py, r * 0.065f, p);
            p.setColor(Color.argb(120, 255, 230, 0));
            c.drawCircle(px, py, r * 0.042f, p);
            p.setColor(Color.rgb(255, 255, 180));
            c.drawCircle(px, py, r * 0.023f, p);
        }

        private void name(Canvas c, float x, float y, float r) {
            SharedPreferences prefs = getSharedPreferences("clock", MODE_PRIVATE);
            String text = prefs.getString("name", "");
            Typeface[] fonts = {
                    Typeface.create("cursive", Typeface.BOLD),
                    Typeface.create("casual", Typeface.NORMAL),
                    Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC),
                    Typeface.DEFAULT_BOLD
            };

            p.setTypeface(fonts[prefs.getInt("font", 0)]);
            p.setColor(Color.rgb(255, 215, 0)); // gold
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(r * 0.18f);

            // long names shrink to fit
            float width = p.measureText(text);
            if (width > r) p.setTextSize(r * 0.18f * r / width);

            c.drawText(text, x, y + r * 0.32f, p);
            p.setTypeface(Typeface.DEFAULT);
        }

        private void hand(Canvas c, float x, float y, float len,
                          float deg, float width, int color) {
            double a = Math.toRadians(deg - 90);
            p.setColor(color);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(width);
            c.drawLine(x, y, x + (float) Math.cos(a) * len,
                    y + (float) Math.sin(a) * len, p);
        }
    }
}
