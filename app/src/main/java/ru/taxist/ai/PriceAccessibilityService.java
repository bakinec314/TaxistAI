package ru.taxist.ai;
import android.accessibilityservice.*;import android.view.accessibility.*;import android.content.*;import java.util.regex.*;import android.os.*;
public class PriceAccessibilityService extends AccessibilityService {
 private long last=0;
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(e==null)return; if(System.currentTimeMillis()-last<700)return;last=System.currentTimeMillis();
  StringBuilder sb=new StringBuilder();if(e.getText()!=null)for(CharSequence c:e.getText())sb.append(c).append(' ');
  collect(getRootInActiveWindow(),sb,0);String s=sb.toString();
  String km=find(s,"(\\d+[.,]?\\d*)\\s*км"),mins=find(s,"(\\d+)\\s*мин");
  String coef=find(s,"(?:×|x|х)\\s*(\\d+[.,]?\\d*)");
  String tariff=s.toLowerCase().contains("комфорт+")?"Комфорт+":s.toLowerCase().contains("комфорт")?"Комфорт":s.toLowerCase().contains("эконом")?"Эконом":"—";
  String price="";Matcher m=Pattern.compile("(?<!\\d)(\\d{2,5})\\s*(?:₽|руб(?:\\.|лей|ля)?)(?!\\w)",Pattern.CASE_INSENSITIVE).matcher(s);if(m.find())price=m.group(1)+" ₽";
  String diag="Taxist ИИ | "+(price.isEmpty()?"Цена скрыта":"Цена "+price)+" | подача "+(km.isEmpty()?"?":km+" км")+" "+(mins.isEmpty()?"":mins+" мин")+" | "+tariff+" | коэф "+(coef.isEmpty()?"?":coef);
  Intent i=new Intent(this,OverlayService.class);i.putExtra("diag",diag);i.setAction("DIAG");startService(i);
 }
 String find(String s,String p){Matcher m=Pattern.compile(p,Pattern.CASE_INSENSITIVE).matcher(s);return m.find()?m.group(1).replace(',','.'): "";}
 void collect(AccessibilityNodeInfo n,StringBuilder s,int depth){if(n==null||depth>25)return;CharSequence t=n.getText(),d=n.getContentDescription();if(t!=null)s.append(t).append(' ');if(d!=null)s.append(d).append(' ');for(int x=0;x<n.getChildCount();x++)collect(n.getChild(x),s,depth+1);}
 public void onInterrupt(){}
}