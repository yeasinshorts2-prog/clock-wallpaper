package com.example.clockwallpaper;

import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.util.Calendar;

public class ClockService extends WallpaperService {
    @Override
    public Engine onCreateEngine() { return new ClockEngine(); }

    class ClockEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Runnable tick = this::draw;
        private boolean visible;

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
                    float r = Math.min(x, y) * 0.7f;
                    Calendar t = Calendar.getInstance();
                    int h = t.get(Calendar.HOUR);
                    int m = t.get(Calendar.MINUTE);
                    int s = t.get(Calendar.SECOND);

                    c.drawColor(Color.BLACK);
                    p.setColor(Color.WHITE);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(8);
                    c.drawCircle(x, y, r, p);

                    hand(c, x, y, r * 0.5f, (h + m / 60f) * 30, 16, Color.WHITE);
                    hand(c, x, y, r * 0.75f, m * 6, 10, Color.CYAN);
                    hand(c, x, y, r * 0.85f, s * 6, 4, Color.RED);
                } finally {
                    holder.unlockCanvasAndPost(c);
                }
            }
            if (visible) handler.postDelayed(tick,
                    1000 - System.currentTimeMillis() % 1000);
        }

        private void hand(Canvas c, float x, float y, float len,
                          float deg, float width, int color) {
            double a = Math.toRadians(deg - 90);
            p.setColor(color);
            p.setStrokeWidth(width);
            c.drawLine(x, y, x + (float) Math.cos(a) * len,
                    y + (float) Math.sin(a) * len, p);
        }
    }
}
