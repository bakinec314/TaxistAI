package ru.taxist.ai;
import android.accessibilityservice.*;import android.view.accessibility.*;import android.content.*;import java.util.regex.*;
public class PriceAccessibilityService extends AccessibilityService {
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(e==null)return;
  StringBuilder sb=new StringBuilder();
  if(e.getText()!=null)for(CharSequence c:e.getText())sb.append(c).append(' ');
  AccessibilityNodeInfo root=getRootInActiveWindow();collect(root,sb,0);
  String s=sb.toString();
  Matcher m=Pattern.compile("(?<!\\d)(\\d{2,5})\\s*(?:₽|руб(?:\\.|лей|ля)?)(?!\\w)",Pattern.CASE_INSENSITIVE).matcher(s);
  if(m.find()){Intent i=new Intent(this,OverlayService.class);i.putExtra("price",m.group(1)+" ₽");i.setAction("UPDATE_PRICE");startService(i);}
  String diag="Скан: "+s.length()+" симв. | ₽:"+s.contains("₽")+" | руб:"+s.toLowerCase().contains("руб")+" | Принять:"+s.toLowerCase().contains("принять")+" | событие:"+e.getEventType();
  Intent d=new Intent(this,OverlayService.class);d.putExtra("diag",diag);d.setAction("DIAG");startService(d);
 }
 void collect(AccessibilityNodeInfo n,StringBuilder s,int depth){if(n==null||depth>25)return;CharSequence t=n.getText(),d=n.getContentDescription();if(t!=null)s.append(t).append(' ');if(d!=null)s.append(d).append(' ');for(int x=0;x<n.getChildCount();x++)collect(n.getChild(x),s,depth+1);}
 public void onInterrupt(){}
}