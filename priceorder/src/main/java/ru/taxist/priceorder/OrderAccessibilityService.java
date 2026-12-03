package ru.taxist.priceorder;
import android.accessibilityservice.AccessibilityService;import android.view.accessibility.AccessibilityEvent;import android.view.accessibility.AccessibilityNodeInfo;import android.content.Intent;import java.util.regex.*;
public class OrderAccessibilityService extends AccessibilityService{
 private String last="";private long lastAt=0;
 @Override public void onAccessibilityEvent(AccessibilityEvent e){if(e==null||e.getPackageName()==null)return;String pkg=e.getPackageName().toString();if(pkg.equals(getPackageName()))return;if(!pkg.toLowerCase().contains("taxi")&&!pkg.toLowerCase().contains("yandex"))return;AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return;StringBuilder b=new StringBuilder();collect(root,b,0);String s=b.toString().replace('\u00a0',' ').replaceAll("\\s+"," ").toLowerCase(java.util.Locale.ROOT);if(s.length()<8)return;
 if(any(s,"завершить поездку","завершение поездки","пассажир в машине","в пути с пассажиром","высадить пассажира")){send("HIDE",null);last="";return;}
 if(any(s,"поездка завершена","заказ завершен","заказ завершён","оплата получена","итого за поездку")){send("FINISH",null);last="";return;}
 boolean incoming=any(s,"принять","подача","заказ","комфорт","эконом","бизнес");if(!incoming)return;
 double km=number(s,"([0-9]+[,.]?[0-9]*)\\s*км");double mult=number(s,"[×x]\\s*([0-9]+[,.]?[0-9]*)");double extra=number(s,"\\+\\s*([0-9]{2,4})\\s*₽");if(mult<=0)mult=1;if(km<=0)return;double base=(180+km*45+extra)*mult;
 String amount="≈ "+Math.round(base)+" ₽";long now=System.currentTimeMillis();if(!s.equals(last)||now-lastAt>12000){send("SHOW",amount);last=s;lastAt=now;}
 }
 private double number(String s,String p){Matcher m=Pattern.compile(p).matcher(s);if(!m.find())return 0;try{return Double.parseDouble(m.group(1).replace(',','.'));}catch(Exception x){return 0;}}
 private boolean any(String s,String...w){for(String x:w)if(s.contains(x))return true;return false;}
 private void send(String a,String p){Intent i=new Intent(this,OverlayService.class);i.setAction(a);if(p!=null)i.putExtra("price",p);try{startService(i);}catch(Exception ignored){}}
 private void collect(AccessibilityNodeInfo n,StringBuilder b,int d){if(n==null||d>28)return;CharSequence t=n.getText(),c=n.getContentDescription();if(t!=null)b.append(t).append(' ');if(c!=null)b.append(c).append(' ');for(int i=0;i<n.getChildCount();i++)collect(n.getChild(i),b,d+1);}
 @Override public void onInterrupt(){send("HIDE",null);}
}