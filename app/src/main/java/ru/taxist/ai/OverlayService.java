package ru.taxist.ai;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.view.*;
import android.widget.*;

public class OverlayService extends Service {
    WindowManager wm;
    TextView pill;
    WindowManager.LayoutParams lp;
    String price = "Таксист ИИ\nОжидание заказа";

    public void onCreate() {
        super.onCreate();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        pill = new TextView(this);

        pill.setText(price);
        pill.setTextColor(0xff111111);
        pill.setTextSize(15);
        pill.setTypeface(null, 1);
        pill.setPadding(16, 12, 16, 12);
        pill.setBackgroundColor(0xffffcc33);
        pill.setElevation(12);

        lp = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );

        lp.gravity = Gravity.TOP | Gravity.RIGHT;
        lp.x = 24;
        lp.y = 220;

        wm.addView(pill, lp);

        pill.setOnTouchListener(new View.OnTouchListener() {
            int ox, oy;
            float x, y;

            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    ox = lp.x;
                    oy = lp.y;
                    x = e.getRawX();
                    y = e.getRawY();
                    return true;
                }

                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    lp.x = ox + (int)(x - e.getRawX());
                    lp.y = oy + (int)(e.getRawY() - y);
                    wm.updateViewLayout(pill, lp);
                    return true;
                }

                return true;
            }
        });
    }

    public int onStartCommand(Intent i, int f, int id) {
        if (i != null && "UPDATE_PRICE".equals(i.getAction())) {
            price = i.getStringExtra("price");
            if (pill != null) pill.setText(price);
        }
        return START_STICKY;
    }

    public IBinder onBind(Intent i) {
        return null;
    }

    public void onDestroy() {
        if (pill != null) wm.removeView(pill);
        super.onDestroy();
    }
}
