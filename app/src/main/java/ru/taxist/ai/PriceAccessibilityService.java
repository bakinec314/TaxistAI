package ru.taxist.ai;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.Intent;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PriceAccessibilityService extends AccessibilityService {
    private String previousOffer="";
    @Override public void onAccessibilityEvent(AccessibilityEvent e){
        if(e==null)return;
        CharSequence pkg=e.getPackageName();
        if(pkg!=null&&pkg.toString().equals(getPackageName()))return;
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null){send("IDLE",null);return;}
        StringBuilder b=new StringBuilder();collect(root,b,0);
        String s=b.toString().replaceAll("\\s+"," ").trim();
        if(s.length()<5){send("IDLE",null);previousOffer="";return;}
        String lower=s.toLowerCase(java.util.Locale.ROOT);
        if(containsAny(lower,"поездка началась","пассажир в машине","завершить поездку","завершение поездки","в пути с пассажиром","оплата поездки","высадка пассажира","пассажир найден")){
            send("HIDE_PRICE",null);previousOffer="";return;
        }
        boolean offer=containsAny(lower,"принять","заказ","комфорт","comfort","стоимость поездки");
        String price=findPrice(s);
        if(!offer||price==null){send("IDLE",null);previousOffer="";return;}
        if(s.equals(previousOffer))return;
        previousOffer=s;
        send("SHOW_PRICE",price);
    }
    private String findPrice(String s){
        String normalized=s.replace('\u00a0',' ').replace('\u202f',' ');
        Pattern p=Pattern.compile("(?<![\\d])([0-9]{1,3}(?:[ .][0-9]{3})+|[0-9]{2,5})\\s*(?:₽|руб(?:лей|ля)?|р\\.?)(?![\\p{L}])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
        Matcher m=p.matcher(normalized);
        if(m.find()){String digits=m.group(1).replaceAll("[^0-9]","");try{int n=Integer.parseInt(digits);if(n>=30&&n<=100000)return n+" ₽";}catch(Exception ignored){}}
        Matcher reverse=Pattern.compile("(?:₽|руб(?:лей|ля)?|р\\.?)\\s*([0-9]{2,5})(?![0-9])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(normalized);
        if(reverse.find()){try{int n=Integer.parseInt(reverse.group(1));if(n>=30&&n<=100000)return n+" ₽";}catch(Exception ignored){}}
        return null;
    }
    private boolean containsAny(String s,String... words){for(String w:words)if(s.contains(w))return true;return false;}
    private void send(String action,String price){
        Intent i=new Intent(this,OverlayService.class);i.setAction(action);if(price!=null)i.putExtra("price",price);
        try{startService(i);}catch(Exception ignored){}
    }
    private void collect(AccessibilityNodeInfo n,StringBuilder b,int depth){
        if(n==null||depth>30)return;
        CharSequence t=n.getText(),d=n.getContentDescription();
        if(t!=null)b.append(t).append(' ');if(d!=null)b.append(d).append(' ');
        for(int k=0;k<n.getChildCount();k++)collect(n.getChild(k),b,depth+1);
    }
    @Override public void onInterrupt(){send("HIDE_PRICE",null);}
}