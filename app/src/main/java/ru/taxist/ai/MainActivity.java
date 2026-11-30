package ru.taxist.ai;
import android.app.*;
import android.os.*;
import android.content.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.Color;

public class MainActivity extends Activity {
    private LinearLayout root;
    private TextView status;
    public void onCreate(Bundle b){
        super.onCreate(b);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(28,24,28,24);root.setBackgroundColor(Color.rgb(20,20,20));
        TextView title=new TextView(this);title.setText("🚕 Таксист ИИ");title.setTextSize(25);title.setTextColor(Color.WHITE);title.setTypeface(null,1);root.addView(title);
        TextView desc=new TextView(this);desc.setText("Помощник оценки предложений. Не принимает и не отменяет заказы автоматически.");desc.setTextColor(Color.LTGRAY);desc.setPadding(0,12,0,20);root.addView(desc);
        status=new TextView(this);status.setTextColor(Color.WHITE);status.setTextSize(16);root.addView(status);
        addButton("1. Разрешить плавающую кнопку",()->{if(!Settings.canDrawOverlays(this)){Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName()));startActivity(i);}else status.setText("Разрешение плашки уже включено.");});
        addButton("2. Включить распознавание экрана",()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        addButton("Показать тестовый квадрат",()->{if(Settings.canDrawOverlays(this)){Intent i=new Intent(this,OverlayService.class);i.setAction("SHOW_PRICE");i.putExtra("price","888 ₽");startService(i);}else status.setText("Сначала разреши отображение поверх окон.");});
        addButton("Скрыть квадрат",()->{Intent i=new Intent(this,OverlayService.class);i.setAction("HIDE_PRICE");startService(i);});
        addButton("О настройках службы",()->new AlertDialog.Builder(this).setTitle("Настройка").setMessage("Разреши отображение поверх окон и включи службу «Таксист ИИ» в Специальных возможностях. Распознавание зависит от доступного экранного текста Яндекс Про.").setPositiveButton("OK",null).show());
        setContentView(root);
    }
    private void addButton(String text,Runnable action){Button b=new Button(this);b.setText(text);b.setTextColor(Color.BLACK);b.setAllCaps(false);b.setTextSize(16);root.addView(b);b.setOnClickListener(v->action.run());}
    @Override protected void onResume(){super.onResume();if(status!=null)status.setText(Settings.canDrawOverlays(this)?"Разрешение плашки: включено":"Разрешение плашки: нужно включить");}
}