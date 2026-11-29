package ru.taxist.ai;

import android.accessibilityservice.*;
import android.view.accessibility.*;
import android.content.*;
import java.util.regex.*;

public class PriceAccessibilityService extends AccessibilityService {

    private long lastUpdate = 0;
    private String lastText = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        StringBuilder sb = new StringBuilder();
        collect(root, sb, 0);

        String s = sb.toString().replaceAll("\\s+", " ").trim();

        if (s.length() < 15 || s.equals(lastText)) return;

        long now = System.currentTimeMillis();
        if (now - lastUpdate < 1200) return;

        lastText = s;
        lastUpdate = now;

        String info = extract(s);

        if (!info.isEmpty()) {
            Intent i = new Intent(this, OverlayService.class);
            i.setAction("UPDATE_PRICE");
            i.putExtra("price", info);
            startService(i);
        }
    }

    void collect(AccessibilityNodeInfo n, StringBuilder s, int depth) {
        if (n == null || depth > 25) return;

        CharSequence t = n.getText();
        CharSequence d = n.getContentDescription();

        if (t != null) s.append(t).append(' ');
        if (d != null) s.append(d).append(' ');

        for (int x = 0; x < n.getChildCount(); x++) {
            collect(n.getChild(x), s, depth + 1);
        }
    }

    String extract(String s) {
        StringBuilder out = new StringBuilder();

        Matcher km = Pattern.compile(
            "(\\d+[.,]?\\d*)\\s*км",
            Pattern.CASE_INSENSITIVE
        ).matcher(s);

        Matcher coef = Pattern.compile(
            "[×xх]\\s*(\\d+[.,]?\\d*)"
        ).matcher(s);

        if (km.find()) {
            out.append("Подача/расстояние: ")
               .append(km.group(1)).append(" км");
        }

        if (coef.find()) {
            if (out.length() > 0) out.append("\\n");
            out.append("Коэффициент: ×")
               .append(coef.group(1));
        }

        if (out.length() == 0) return "";

        return out.toString();
    }

    @Override
    public void onInterrupt() {}
}
