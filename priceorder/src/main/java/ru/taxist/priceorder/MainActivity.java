package ru.taxist.priceorder;

import android.app.Activity;
import android.app.AlertDialog;
import android.provider.Settings;
import android.view.MenuItem;
import android.widget.PopupMenu;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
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
 private static final int PICK_ORDER=1,PICK_RESULT=2;
 private TextView price,status,details;
 private String orderText="";
 private double pickupKm,multiplier=1,supplement;
 private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 private GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(null,Typeface.BOLD);b.setTextColor(primary?0xFF151923:Color.WHITE);b.setBackground(shape(primary?0xFFFFD84D:0xFF252E40,20,primary?0:0xFF3B465B));return b;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(0xFF090B12);getWindow().setNavigationBarColor(0xFF090B12);build();}
 private void build(){
  float h=getResources().getDisplayMetrics().heightPixels/getResources().getDisplayMetrics().density;
  int pad=h<700?14:20;LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(pad),dp(pad),dp(pad),dp(10));root.setBackgroundColor(0xFF090B12);
  LinearLayout header=new LinearLayout(this);header.setOrientation(0);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView brand=text("ЦЕНА ЗАКАЗА  •  AI",12,0xFFFFD84D,true);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  Button menu=button("⋮",false);menu.setTextSize(24);menu.setPadding(dp(8),0,dp(8),0);header.addView(menu,new LinearLayout.LayoutParams(dp(48),dp(44)));
  menu.setOnClickListener(v->{PopupMenu popup=new PopupMenu(this,menu);popup.getMenu().add("Настройки программы");popup.getMenu().add("Проверить готовность");popup.getMenu().add("Как настроить приложение");popup.setOnMenuItemClickListener(item->{String title=item.getTitle().toString();if(title.equals("Настройки программы"))showSettings();else if(title.equals("Проверить готовность"))showReadiness();else showGuide();return true;});popup.show();});
  root.addView(header);
  TextView title=text("Сколько принесёт заказ?",h<700?23:27,Color.WHITE,true);LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2);tp.topMargin=dp(8);root.addView(title,tp);
  TextView sub=text("Прогноз по данным Яндекс Про",13,0xFF9BA5B8,false);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(4);root.addView(sub,sp);
  LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(18),dp(h<700?14:18),dp(18),dp(h<700?14:18));card.setBackground(shape(0xFF171D2A,25,0xFF293246));LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.topMargin=dp(h<700?14:20);root.addView(card,cp);
  card.addView(text("ПРОГНОЗ СТОИМОСТИ",11,0xFF9BA5B8,true));price=text("— ₽",h<700?42:48,Color.WHITE,true);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(5);card.addView(price,pp);
  status=text("Жду входящий заказ",13,0xFFFFD84D,true);LinearLayout.LayoutParams st=new LinearLayout.LayoutParams(-1,-2);st.topMargin=dp(5);card.addView(status,st);
  details=text("Сумма ориентировочная, не официальная цена Яндекса.",12,0xFF9BA5B8,false);LinearLayout.LayoutParams dt=new LinearLayout.LayoutParams(-1,-2);dt.topMargin=dp(5);card.addView(details,dt);
  Button perm=button("Проверить настройки приложения",false);LinearLayout.LayoutParams pm=new LinearLayout.LayoutParams(-1,dp(46));pm.topMargin=dp(12);root.addView(perm,pm);perm.setOnClickListener(v->showSettings());
  Button incoming=button("＋  Скриншот нового заказа",true);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(50));ip.topMargin=dp(10);root.addView(incoming,ip);incoming.setOnClickListener(v->choose(PICK_ORDER));
  Button result=button("✓  Итоговая сумма после поездки",false);LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(50));rp.topMargin=dp(8);root.addView(result,rp);result.setOnClickListener(v->choose(PICK_RESULT));
  TextView foot=text("ОБУЧЕНИЕ ПРОГНОЗА",10,0xFF9BA5B8,true);LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,-2);fp.topMargin=dp(13);root.addView(foot,fp);
  TextView note=text("Добавляйте снимок заказа и затем финальную сумму. Приложение сохранит пару для последующей калибровки.",11,0xFFB8C1D1,false);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,0,1);np.topMargin=dp(4);root.addView(note,np);
  setContentView(root);
 }
 
 private boolean accessibilityEnabled(){
  try {String enabled=Settings.Secure.getString(getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);return enabled!=null&&enabled.toLowerCase(Locale.ROOT).contains(getPackageName().toLowerCase(Locale.ROOT));}catch(Exception e){return false;}
 }
 private String readinessText(){
  boolean overlay=Settings.canDrawOverlays(this),access=accessibilityEnabled();
  return "СОСТОЯНИЕ ПРИЛОЖЕНИЯ\\n\\n"+(access?"✓":"○")+" Распознавание заказов: "+(access?"включено":"не включено")+
   "\\n"+(overlay?"✓":"○")+" Плавающая плашка: "+(overlay?"разрешена":"разрешение не выдано")+
   "\\n\\n"+(access&&overlay?"Основные разрешения настроены.":"Нужно выполнить настройку ниже.")+
   "\\n\\nВажно: приложение не включает разрешения самостоятельно. Каждое системное окно откроется только после твоего подтверждения.";
 }
 private void showReadiness(){new AlertDialog.Builder(this).setTitle("Проверка готовности").setMessage(readinessText()).setPositiveButton("Понятно",null).setNeutralButton("Настроить", (d,w)->showSettings()).show();}
 private void showSettings(){
  String[] choices={"Включить распознавание заказов","Разрешить плавающую плашку","Проверить готовность","Инструкция по настройке"};
  new AlertDialog.Builder(this).setTitle("Настройки приложения").setItems(choices,(dialog,which)->{
   if(which==0)confirmOpenSettings("Нужно открыть раздел специальных возможностей Android и вручную включить службу «Цена Заказа AI». Приложение не сможет включить её за тебя.",new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
   else if(which==1)confirmOpenSettings("Нужно разрешить приложению показывать плавающую плашку поверх других окон. Разрешение выдаёшь только ты в системных настройках.",new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
   else if(which==2)showReadiness();else showGuide();
  }).setNegativeButton("Закрыть",null).show();
 }
 private void confirmOpenSettings(String explanation,Intent intent){
  new AlertDialog.Builder(this).setTitle("Требуется твоё разрешение").setMessage(explanation+"\\n\\nОткрыть системные настройки сейчас?").setPositiveButton("Да, открыть",(d,w)->{try{startActivity(intent);}catch(Exception e){Toast.makeText(this,"Не удалось открыть настройки",Toast.LENGTH_LONG).show();}}).setNegativeButton("Нет, позже",null).show();
 }
 private void showGuide(){
  new AlertDialog.Builder(this).setTitle("Первоначальная настройка").setMessage("1. Открой меню ⋮ → «Настройки программы».\\n\\n2. Выбери «Включить распознавание заказов», подтверди переход и включи службу «Цена Заказа AI» в специальных возможностях Android.\\n\\n3. Вернись в приложение. Выбери «Разрешить плавающую плашку», подтверди переход и включи разрешение «Поверх других приложений».\\n\\n4. Вернись сюда и нажми «Проверить готовность».\\n\\nНикакие разрешения не включаются автоматически. Ты подтверждаешь каждый переход и сам включаешь переключатели Android.").setPositiveButton("Открыть настройки",(d,w)->showSettings()).setNegativeButton("Закрыть",null).show();
 }
 @Override protected void onResume(){super.onResume();if(status!=null){if(accessibilityEnabled()&&Settings.canDrawOverlays(this))status.setText("Готово к распознаванию заказов");else status.setText("Нужна настройка · нажми ⋮");}}
\n private void choose(int code){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,code);}
 @Override protected void onActivityResult(int code,int result,Intent data){super.onActivityResult(code,result,data);if(result!=RESULT_OK||data==null)return;try{Bitmap bmp;try(InputStream in=getContentResolver().openInputStream(data.getData())){bmp=BitmapFactory.decodeStream(in);}if(bmp==null)throw new Exception("Изображение не прочитано");String recognized=recognize(bmp);if(code==PICK_ORDER){orderText=recognized;pickupKm=number(recognized,"([0-9]+[,.]?[0-9]*)\\s*км");multiplier=number(recognized,"[×x]\\s*([0-9]+[,.]?[0-9]*)");if(multiplier<=0)multiplier=1;supplement=number(recognized,"\\+\\s*([0-9]{2,4})\\s*₽");showEstimate();}else{double actual=number(recognized,"([0-9]{2,5})\\s*(?:₽|руб)");if(actual<=0)actual=number(recognized,"(?:итого|стоимость|начислено)[^0-9]{0,20}([0-9]{2,5})");if(actual>0&&!orderText.isEmpty()){getPreferences(0).edit().putString("lastOrder",orderText).putFloat("lastFare",(float)actual).apply();price.setText(String.format(Locale.getDefault(),"%.0f ₽",actual));status.setText("Результат сохранён");details.setText("Запомнена одна пара. Для надёжного прогноза нужны дополнительные примеры.");}else Toast.makeText(this,"Сумма не найдена или сначала не добавлен заказ",Toast.LENGTH_LONG).show();}}catch(Exception e){Toast.makeText(this,"Ошибка OCR: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
 private String recognize(Bitmap bmp)throws Exception{File dir=new File(getFilesDir(),"tessdata");if(!dir.exists()&&!dir.mkdirs())throw new Exception("Нет каталога OCR");for(String lang:new String[]{"rus","eng"}){File dest=new File(dir,lang+".traineddata");if(!dest.exists()){try(InputStream in=getAssets().open(lang+".traineddata");FileOutputStream out=new FileOutputStream(dest)){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}}TessBaseAPI api=new TessBaseAPI();if(!api.init(getFilesDir().getAbsolutePath(),"rus+eng"))throw new Exception("OCR не запустился");api.setImage(bmp);String s=api.getUTF8Text();api.recycle();return s==null?"":s;}
 private double number(String s,String regex){Matcher m=Pattern.compile(regex,Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(s);if(!m.find())return 0;try{return Double.parseDouble(m.group(1).replace(',','.'));}catch(Exception e){return 0;}}
 private void showEstimate(){double base=pickupKm>0?180+pickupKm*45:350;double estimate=(base+supplement)*multiplier;price.setText(String.format(Locale.getDefault(),"≈ %.0f ₽",estimate));status.setText("Предварительная оценка · низкая точность");details.setText("Подача "+(pickupKm>0?String.format(Locale.getDefault(),"%.1f км",pickupKm):"не найдена")+" · ×"+String.format(Locale.getDefault(),"%.2f",multiplier)+" · доплата "+Math.round(supplement)+" ₽");}
}