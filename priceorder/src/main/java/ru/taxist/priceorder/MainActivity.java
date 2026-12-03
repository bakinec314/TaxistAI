package ru.taxist.priceorder;

import android.app.Activity;
import android.content.Intent;import android.provider.Settings;import android.net.Uri;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int PICK_ORDER=1, PICK_RESULT=2;
    private TextView price, status, explanation;
    private String orderText="";
    private double pickupKm, multiplier=1, supplement;
    private final String prefs="training";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF090B12);
        getWindow().setNavigationBarColor(0xFF090B12);
        makeScreen();\n        if(!Settings.canDrawOverlays(this)){Intent p=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()));startActivity(p);}\n        startService(new Intent(this,OverlayService.class).setAction("HIDE"));
    }
    private GradientDrawable bg(int color,int radius,int border) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius);
        if(border!=0)d.setStroke(1,border); return d;
    }
    private TextView label(String s,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private Button action(String s,boolean primary) {
        Button b=new Button(this); b.setText(s); b.setAllCaps(false); b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT,Typeface.BOLD); b.setTextColor(primary?0xFF11141D:Color.WHITE);
        b.setBackground(bg(primary?0xFFFFD84D:0xFF252E40,28,primary?0:0xFF3B465B)); return b;
    }
    private void makeScreen() {
        LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(22,25,22,18);
        root.setBackgroundColor(0xFF090B12);
        root.addView(label("ЦЕНА ЗАКАЗА  •  AI",13,0xFFFFD84D,true));
        TextView heading=label("Сколько принесёт\nэтот заказ?",29,Color.WHITE,true);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=18; root.addView(heading,hp);
        TextView hint=label("Оценка по экрану Яндекс Про",14,0xFF9BA5B8,false);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2); ip.topMargin=8; root.addView(hint,ip);
        LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setPadding(20,20,20,20);
        card.setBackground(bg(0xFF171D2A,28,0xFF293246));
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.topMargin=26; root.addView(card,cp);
        card.addView(label("ПРОГНОЗ СТОИМОСТИ",11,0xFF9BA5B8,true));
        price=label("— ₽",48,Color.WHITE,true); LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2); pp.topMargin=9; card.addView(price,pp);
        status=label("Добавьте скриншот входящего заказа",13,0xFFFFD84D,true);
        LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2); st.topMargin=8; card.addView(status,st);
        explanation=label("Сумма ориентировочная и не является ценой Яндекса.",12,0xFF9BA5B8,false);
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,-2); ep.topMargin=8; card.addView(explanation,ep);
        Button permissions=action("Включить плавающую плашку",false); LinearLayout.LayoutParams perm=new LinearLayout.LayoutParams(-1,46); perm.topMargin=14; root.addView(permissions,perm); permissions.setOnClickListener(v->{if(!Settings.canDrawOverlays(this))startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));else startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));});\n        Button incoming=action("＋  Скриншот нового заказа",true);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,58); bp.topMargin=22; root.addView(incoming,bp);
        incoming.setOnClickListener(v->choose(PICK_ORDER));
        Button finished=action("✓  Итоговая сумма после поездки",false);
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,58); fp.topMargin=12; root.addView(finished,fp);
        finished.setOnClickListener(v->choose(PICK_RESULT));
        TextView footer=label("ОБУЧЕНИЕ ПРОГНОЗА",11,0xFF9BA5B8,true);
        LinearLayout.LayoutParams ft=new LinearLayout.LayoutParams(-1,-2); ft.topMargin=24; root.addView(footer,ft);
        TextView desc=label("Сохраните скриншот заказа, а после поездки — экран с окончательной суммой. Приложение запомнит эту пару.",13,0xFFB8C1D1,false);
        LinearLayout.LayoutParams dt=new LinearLayout.LayoutParams(-1,-2); dt.topMargin=7; root.addView(desc,dt);
        setContentView(root);
    }
    private void choose(int code) {
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i,code);
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null)return;
        try {
            Bitmap bitmap;
            try(InputStream in=getContentResolver().openInputStream(data.getData())) { bitmap=BitmapFactory.decodeStream(in); }
            if(bitmap==null)throw new Exception("Файл изображения не читается");
            String text=recognize(bitmap);
            if(code==PICK_ORDER) {
                orderText=text;
                pickupKm=number(text,"([0-9]+[,.]?[0-9]*)\\s*км");
                multiplier=number(text,"[×x]\\s*([0-9]+[,.]?[0-9]*)"); if(multiplier<=0)multiplier=1;
                supplement=number(text,"\\+\\s*([0-9]{2,4})\\s*₽");
                showEstimate();
                Toast.makeText(this,"Заказ распознан",Toast.LENGTH_SHORT).show();
            } else {
                double actual=number(text,"([0-9]{2,5})\\s*(?:₽|руб)");
                if(actual<=0)actual=number(text,"(?:итого|стоимость|начислено)[^0-9]{0,20}([0-9]{2,5})");
                if(actual>0&&!orderText.isEmpty()) {
                    getPreferences(0).edit().putString("lastOrder",orderText).putFloat("lastFare",(float)actual).apply();
                    price.setText(String.format(Locale.getDefault(),"%.0f ₽",actual));
                    status.setText("Пара сохранена для обучения");
                    explanation.setText("Финальная сумма "+String.format(Locale.getDefault(),"%.0f ₽",actual)+" сохранена как результат этого заказа.");
                } else Toast.makeText(this,"Сумма не найдена. Сначала добавьте экран заказа.",Toast.LENGTH_LONG).show();
            }
        } catch(Exception e) { Toast.makeText(this,"Не удалось распознать экран: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
    }
    private String recognize(Bitmap bitmap) throws Exception {
        File dir=new File(getFilesDir(),"tessdata"); if(!dir.exists()&&!dir.mkdirs())throw new Exception("Не удалось создать каталог OCR");
        File trained=new File(dir,"rus.traineddata"); File english=new File(dir,"eng.traineddata");
        if(!trained.exists() || !english.exists()) {
            try(InputStream in=getAssets().open("rus.traineddata");FileOutputStream out=new FileOutputStream(trained)) {
                byte[] b=new byte[8192]; int n; while((n=in.read(b))!=-1)out.write(b,0,n);
            }
        }
        TessBaseAPI api=new TessBaseAPI();
        if(!api.init(getFilesDir().getAbsolutePath(),"rus+eng"))throw new Exception("Не запустился модуль распознавания");
        api.setImage(bitmap); String value=api.getUTF8Text(); api.recycle(); return value==null?"":value;
    }
    private double number(String text,String regex) {
        Matcher m=Pattern.compile(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(text);
        if(!m.find())return 0;
        try{return Double.parseDouble(m.group(1).replace(',','.'));}catch(Exception e){return 0;}
    }
    private void showEstimate() {
        double base=pickupKm>0?180+pickupKm*45:350;
        double result=(base+supplement)*multiplier;
        price.setText(String.format(Locale.getDefault(),"≈ %.0f ₽",result));
        status.setText("Предварительная оценка · мало обучающих данных");
        explanation.setText("Подача "+(pickupKm>0?String.format(Locale.getDefault(),"%.1f км",pickupKm):"не распознана")+" · коэффициент ×"+String.format(Locale.getDefault(),"%.2f",multiplier)+" · доплата "+String.format(Locale.getDefault(),"%.0f ₽",supplement)+". Оценка не гарантирует итоговую цену.");
    }
}
