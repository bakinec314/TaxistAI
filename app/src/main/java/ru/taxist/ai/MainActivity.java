package ru.taxist.ai;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Button;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;

public class MainActivity extends Activity {
    private WebView web;
    private TextView permissionText;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        Window w=getWindow();w.setStatusBarColor(Color.rgb(10,13,19));w.setNavigationBarColor(Color.rgb(10,13,19));
        w.getDecorView().setSystemUiVisibility(0);
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(Color.rgb(10,13,19));
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.VERTICAL);top.setPadding(dp(18),dp(15),dp(18),dp(13));top.setBackgroundColor(Color.rgb(18,23,31));
        TextView title=text("🚕  Taxist AI",23,Color.WHITE,true);top.addView(title);
        TextView subtitle=text("Умный помощник водителя · 7.5",13,Color.rgb(166,179,194),false);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(4);top.addView(subtitle,sp);
        permissionText=text("",13,Color.rgb(225,230,238),false);permissionText.setPadding(dp(12),dp(10),dp(12),dp(10));permissionText.setBackgroundColor(Color.rgb(34,42,53));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(12);top.addView(permissionText,pp);
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(LinearLayout.HORIZONTAL);actions.setPadding(0,dp(9),0,0);
        Button overlay=button("Плашка");Button access=button("Распознавание");
        actions.addView(overlay,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,-2,1);ap.leftMargin=dp(8);actions.addView(access,ap);top.addView(actions);
        overlay.setOnClickListener(v->{if(!Settings.canDrawOverlays(this)){Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));startActivity(i);}else statusUpdate();});
        access.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        shell.addView(top,new LinearLayout.LayoutParams(-1,-2));
        web=new WebView(this);web.setBackgroundColor(Color.rgb(10,13,19));WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(true);settings.setAllowContentAccess(true);settings.setSupportZoom(false);settings.setBuiltInZoomControls(false);settings.setDisplayZoomControls(false);
        web.setWebViewClient(new WebViewClient());web.loadUrl("file:///android_asset/index.html");
        shell.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(shell);statusUpdate();
    }
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setTextColor(Color.WHITE);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(43,53,66)));return b;}
    private void statusUpdate(){if(permissionText==null)return;boolean draw=Settings.canDrawOverlays(this);permissionText.setText(draw?"● Плавающая плашка разрешена":"○ Нужно разрешить плашку поверх других приложений");permissionText.setTextColor(draw?Color.rgb(137,231,184):Color.rgb(255,221,120));}
    @Override protected void onResume(){super.onResume();statusUpdate();}
    @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
}