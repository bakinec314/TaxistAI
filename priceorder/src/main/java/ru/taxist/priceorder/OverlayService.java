package ru.taxist.priceorder;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

public class OverlayService extends Service {
    private WindowManager wm;
    private TextView view;
    private boolean attached = false;
    private WindowManager.LayoutParams lp;
    private float downRawX, downRawY;
    private int downX, downY;
    private boolean dragged = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable cancelNoticeTimeout = this::hide;
    private static final int DRAG_THRESHOLD = 8;

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        view = new TextView(this);
        view.setTextColor(0xFFFFFFFF);
        view.setTextSize(21);
        view.setTypeface(null, 1);
        view.setGravity(Gravity.CENTER);
        view.setPadding(18, 10, 18, 10);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xEE171D2A);
        bg.setCornerRadius(48);
        bg.setStroke(2, 0xFFFFD84D);
        view.setBackground(bg);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        lp = new WindowManager.LayoutParams(-2, -2, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        SharedPreferences prefs = getSharedPreferences("overlay_position", MODE_PRIVATE);
        lp.x = prefs.getInt("x", 20);
        lp.y = prefs.getInt("y", 120);

        view.setOnTouchListener(this::handleTouch);
    }

    private boolean handleTouch(View v, MotionEvent event) {
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                downX = lp.x;
                downY = lp.y;
                dragged = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                int dx = (int) (event.getRawX() - downRawX);
                int dy = (int) (event.getRawY() - downRawY);
                if (Math.abs(dx) > DRAG_THRESHOLD || Math.abs(dy) > DRAG_THRESHOLD) dragged = true;
                if (dragged) {
                    lp.x = Math.max(0, downX + dx);
                    lp.y = Math.max(0, downY + dy);
                    try { if (attached) wm.updateViewLayout(view, lp); } catch (Exception ignored) { }
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragged) {
                    getSharedPreferences("overlay_position", MODE_PRIVATE).edit()
                            .putInt("x", lp.x).putInt("y", lp.y).apply();
                } else {
                    hide();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                return true;
        }
        return false;
    }

    private void show(String value) {
        handler.removeCallbacks(cancelNoticeTimeout);
        view.setText(value == null || value.trim().isEmpty() ? "≈ — ₽" : value);
        if (!attached) {
            try { wm.addView(view, lp); attached = true; }
            catch (Exception ignored) { }
        } else {
            try { wm.updateViewLayout(view, lp); } catch (Exception ignored) { }
        }
    }

    private void hide() {
        handler.removeCallbacks(cancelNoticeTimeout);
        if (attached) {
            try { wm.removeView(view); } catch (Exception ignored) { }
            attached = false;
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;
        String action = intent.getAction();
        if ("SHOW".equals(action)) show(intent.getStringExtra("price"));
        else if ("HIDE".equals(action)) hide();
        else if ("CANCEL".equals(action)) {
            show("Клиент отменил · жду новый заказ");
            handler.postDelayed(cancelNoticeTimeout, 2500L);
        } else if ("FINISH".equals(action)) show("Заказ завершён · добавьте итог");
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }
    @Override public void onDestroy() { hide(); super.onDestroy(); }
}