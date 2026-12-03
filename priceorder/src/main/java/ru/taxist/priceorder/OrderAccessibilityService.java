package ru.taxist.priceorder;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OrderAccessibilityService extends AccessibilityService {
    private String lastSignature = "";
    private long lastShownAt = 0L;

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString().toLowerCase(Locale.ROOT);
        if (pkg.equals(getPackageName()) || (!pkg.contains("yandex") && !pkg.contains("taxi"))) return;

        StringBuilder out = new StringBuilder();
        try {
            if (event.getText() != null) for (CharSequence part : event.getText()) {
                if (part != null) out.append(part).append(' ');
            }
        } catch (Exception ignored) { }
        try {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) collect(root, out, 0);
        } catch (Exception ignored) { }

        String screen = out.toString().replace('\u00a0', ' ')
                .replaceAll("\\s+", " ").toLowerCase(Locale.ROOT).trim();
        if (screen.length() < 3) return;

        // A passenger/customer cancellation clears the old offer and re-arms detection.
        if (isCustomerCancellation(screen)) {
            lastSignature = "";
            lastShownAt = 0L;
            send("CANCEL", null);
            return;
        }
        if (containsAny(screen, "поездка завершена", "заказ завершен", "заказ завершён",
                "оплата получена", "итого за поездку", "поездка окончена")) {
            lastSignature = "";
            send("FINISH", null);
            return;
        }
        if (containsAny(screen, "завершить поездку", "пассажир в машине",
                "в пути с пассажиром", "поездка началась", "начать поездку",
                "маршрут к пассажиру", "направляйтесь к пассажиру", "высадить пассажира")) {
            lastSignature = "";
            send("HIDE", null);
            return;
        }

        boolean orderContext = containsAny(screen, "принять", "подача", "новый заказ",
                "вам поступил заказ", "заказ для вас", "эконом", "комфорт", "бизнес");
        boolean routeOrFare = screen.contains("₽") || screen.contains("руб")
                || Pattern.compile("[0-9]+[,.]?[0-9]*\\s*км").matcher(screen).find()
                || containsAny(screen, "минут", "мин.");
        if (!orderContext || !routeOrFare) return;

        double km = number(screen, "([0-9]+[,.]?[0-9]*)\\s*км");
        double mult = number(screen, "[×xх]\\s*([0-9]+[,.]?[0-9]*)");
        double extra = number(screen, "\\+\\s*([0-9]{2,4})\\s*₽");
        if (mult <= 0 || mult > 10) mult = 1.0;
        // Don't discard an offer just because OCR/accessibility did not expose pickup distance.
        double base = km > 0 ? 180 + km * 45 : 350;
        String amount = "≈ " + Math.round((base + extra) * mult) + " ₽";
        String signature = Math.round(km * 10) + "|" + Math.round(mult * 100) + "|" + Math.round(extra);
        long now = System.currentTimeMillis();
        if (!signature.equals(lastSignature) || now - lastShownAt > 15000L) {
            send("SHOW", amount);
            lastSignature = signature;
            lastShownAt = now;
        }
    }

    private boolean isCustomerCancellation(String s) {
        if (containsAny(s, "вы отменили заказ", "вы отказались от заказа",
                "отменено водителем", "отменен водителем", "отменён водителем",
                "вы отменили поездку")) return false;
        return containsAny(s, "клиент отказался", "пассажир отказался",
                "клиент отменил заказ", "пассажир отменил заказ",
                "отказ пассажира", "отмена пассажиром", "отменено пассажиром",
                "отменен пассажиром", "отменён пассажиром",
                "заказ отменён", "заказ отменен", "поездка отменена",
                "пассажир не поедет", "клиент не поедет",
                "заказ снят клиентом", "заказ снят пассажиром");
    }
    private double number(String s, String regex) {
        Matcher m = Pattern.compile(regex).matcher(s);
        if (!m.find()) return 0;
        try { return Double.parseDouble(m.group(1).replace(',', '.')); }
        catch (Exception ignored) { return 0; }
    }
    private boolean containsAny(String s, String... words) {
        for (String word : words) if (s.contains(word)) return true;
        return false;
    }
    private void send(String action, String price) {
        Intent i = new Intent(this, OverlayService.class);
        i.setAction(action);
        if (price != null) i.putExtra("price", price);
        try { startService(i); } catch (Exception ignored) { }
    }
    private void collect(AccessibilityNodeInfo node, StringBuilder out, int depth) {
        if (node == null || depth > 30) return;
        try {
            CharSequence t = node.getText(), d = node.getContentDescription();
            if (t != null) out.append(t).append(' ');
            if (d != null) out.append(d).append(' ');
            for (int i = 0; i < node.getChildCount(); i++) collect(node.getChild(i), out, depth + 1);
        } catch (Exception ignored) { }
    }
    @Override public void onInterrupt() { lastSignature = ""; send("HIDE", null); }
}