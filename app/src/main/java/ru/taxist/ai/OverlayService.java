package ru.taxist.ai;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.widget.TextView;
import android.os.Build;

public class OverlayService extends Service {
    private WindowManager wm;
    private TextView square;
    private WindowManager.LayoutParams lp;
    private boolean attached=false;

    @Override public void onCreate() {
        super.onCreate();
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);
        square=new TextView(this);
        square.setText("—");
        square.setTextColor(0xffffffff);
        square.setTextSize(25);
        square.setTypeface(null, android.graphics.Typeface.BOLD);
        square.setGravity(Gravity.CENTER);
        square.setPadding(4,4,4,4);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xff171717); bg.setCornerRadius(18f);
        bg.setStroke(3,0xffffd400);
        square.setBackground(bg);
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        lp=new WindowManager.LayoutParams(92,92,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.RIGHT; lp.x=24; lp.y=220;
        square.setOnTouchListener(new android.view.View.OnTouchListener(){
            int sx,sy; float rx,ry;
            public boolean onTouch(android.view.View v, MotionEvent e){
                if(e.getAction()==MotionEvent.ACTION_DOWN){sx=lp.x;sy=lp.y;rx=e.getRawX();ry=e.getRawY();return true;}
                if(e.getAction()==MotionEvent.ACTION_MOVE){lp.x=sx+(int)(rx-e.getRawX());lp.y=sy+(int)(e.getRawY()-ry);if(attached)wm.updateViewLayout(square,lp);return true;}
                return true;
            }
        });
    }
    private void show(String price){
        square.setText(price==null||price.isEmpty()?"—":price);
        if(!attached){wm.addView(square,lp);attached=true;}
    }
    private void hide(){if(attached){wm.removeView(square);attached=false;}}
    @Override public int onStartCommand(Intent i,int flags,int id){
        if(i==null)return START_NOT_STICKY;
        String action=i.getAction();
        if("SHOW_PRICE".equals(action))show(i.getStringExtra("price"));\n        else if("IDLE".equals(action))show("…");
        else if("HIDE_PRICE".equals(action))hide();
        else if("STOP_OVERLAY".equals(action))stopSelf();
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public void onDestroy(){hide();super.onDestroy();}
}