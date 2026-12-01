package ru.taxist.ai;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.Intent;
import android.widget.Toast;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PriceAccessibilityService extends AccessibilityService {
    private String previousOffer="";
    private long lastToast=0;
    @Override public void onAccessibilityEvent(AccessibilityEvent e){
        if(e==null)return;
        CharSequence pkg=e.getPackageName();
        // Ignore events from this app itself; read visible text without clicking or accepting orders.
        if(pkg!=null && pkg.toString().equals(getPackageName()))return;
        AccessibilityNodeInfo root=getRootInActiveWindow(); if(root==null)return;
        StringBuilder b=new StringBuilder(); collect(root,b,0);
        String s=b.toString().replaceAll("\\s+"," ").trim();
        if(s.length()<8){send("IDLE",null);return;}

        String lower=s.toLowerCase();
        // Trip-in-progress / post-trip screens: hide the estimator.
        if(containsAny(lower,"поездка началась","пассажир в машине","завершить поездку","завершение поездки","в пути с пассажиром","оплата поездки","высадка пассажира")){
            send("HIDE_PRICE",null); previousOffer=""; return;
        }
        // Only show when the screen resembles an incoming offer and has a readable amount.
        boolean offer=containsAny(lower,"принять","заказ","комфорт","комфорт+","comfort","comfort+");
        String price=findPrice(s);
        if(!offer||price==null){send("IDLE",null);previousOffer="";return;}
        if(s.equals(previousOffer))return;
        previousOffer=s;
        String tariff=containsAny(lower,"комфорт+","comfort+")?"Комфорт+":"Комфорт";
        String distance=findDistance(s);
        String time=findMinutes(s);
        String estimate=assessment(price,distance,time,tariff);
        if(System.currentTimeMillis()-lastToast>4500){Toast.makeText(this,estimate,Toast.LENGTH_LONG).show();lastToast=System.currentTimeMillis();}
        send("SHOW_PRICE",price);
    }
    private String assessment(String p,String d,String t,String tariff){
        try{
            double price=Double.parseDouble(p.replaceAll("[^0-9.,]","").replace(',','.'));
            double km=d==null?0:Double.parseDouble(d.replace(',','.'));
            double min=t==null?0:Double.parseDouble(t);
            if(km>0&&min>0){double perKm=price/km,perHour=price*60/min;return tariff+" • "+Math.round(perKm)+" ₽/км • "+Math.round(perHour)+" ₽/ч";}
            return tariff+" • данные маршрута неполные";
        }catch(Exception ex){return tariff+" • не удалось оценить";}
    }
    private String findPrice(String s){
        // Handles grouped digits (e.g. "1 250 ₽", non-breaking spaces and OCR spacing).
        Pattern p=Pattern.compile("([0-9]{2,3}(?:[\\\\s\\\\u00A0.,][0-9]{3})+|[0-9]{2,5})\\\\s*(?:₽|руб(?:лей|ля)?|р\\\\.?)(?:\\\\s|$)",Pattern.CASE_INSENSITIVE);
        Matcher m=p.matcher(s);
        if(m.find()){
            String digits=m.group(1).replaceAll("[^0-9]","");
            return digits+" ₽";
        }
        // Some screen layouts put the currency before the amount.
        Matcher reverse=Pattern.compile("(?:₽|руб(?:лей|ля)?|р\\\\.?)\\\\s*([0-9]{2,5})(?:\\\\s|$)",Pattern.CASE_INSENSITIVE).matcher(s);
        return reverse.find()?reverse.group(1)+" ₽":null;
    }
    private String findDistance(String s){
        Matcher m=Pattern.compile("([0-9]+[.,]?[0-9]*)\\s*км",Pattern.CASE_INSENSITIVE).matcher(s);
        return m.find()?m.group(1):null;
    }
    private String findMinutes(String s){
        Matcher m=Pattern.compile("([0-9]{1,3})\\s*(?:мин|мину)",Pattern.CASE_INSENSITIVE).matcher(s);
        return m.find()?m.group(1):null;
    }
    private boolean containsAny(String s,String... words){for(String w:words)if(s.contains(w))return true;return false;}
    private void send(String action,String price){
        Intent i=new Intent(this,OverlayService.class);i.setAction(action);if(price!=null)i.putExtra("price",price);try{startService(i);}catch(Exception ignored){}
    }
    private void collect(AccessibilityNodeInfo n,StringBuilder b,int depth){
        if(n==null||depth>30)return;
        CharSequence t=n.getText(),d=n.getContentDescription();
        if(t!=null)b.append(t).append(' ');if(d!=null)b.append(d).append(' ');
        for(int k=0;k<n.getChildCount();k++)collect(n.getChild(k),b,depth+1);
    }
    @Override public void onInterrupt(){send("HIDE_PRICE",null);}
}