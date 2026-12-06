package ru.taxist.ai;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.Intent;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Independent, read-only assistant.
 * It observes visible accessibility text from Yandex Pro only.
 * It does not click controls, authenticate, change device identifiers,
 * inspect network traffic, or send account/order data to a server.
 */
public class PriceAccessibilityService extends AccessibilityService {
    private static final String YANDEX_PRO_PACKAGE = "ru.yandex.taximeter";
    private static final Pattern PRICE_PATTERN = Pattern.compile(
            "(?<![\\d])([0-9]{1,3}(?:[ .][0-9]{3})+|[0-9]{2,5})\\s*(?:₽|руб(?:лей|ля)?|р\\.?)(?![\\p{L}])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern REVERSE_PRICE_PATTERN = Pattern.compile(
            "(?:₽|руб(?:лей|ля)?|р\\.?)\\s*([0-9]{2,5})(?![0-9])",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private String previousOffer = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;

        // Strict package allowlist: ignore every app except Yandex Pro.
        if (!YANDEX_PRO_PACKAGE.contentEquals(event.getPackageName())) return;

        int type = event.getEventType();
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                && type != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
                && type != AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            return;
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            hideAndReset();
            return;
        }

        // Do not traverse a window belonging to another package.
        CharSequence rootPackage = root.getPackageName();
        if (rootPackage == null || !YANDEX_PRO_PACKAGE.contentEquals(rootPackage)) {
            return;
        }

        StringBuilder text = new StringBuilder();
        collectVisibleText(root, text, 0);
        String screenText = text.toString().replaceAll("\\s+", " ").trim();
        String lower = screenText.toLowerCase(Locale.ROOT);

        if (isTripInProgress(lower)) {
            hideAndReset();
            return;
        }

        String price = findPrice(screenText);
        boolean orderContext = containsAny(lower,
                "принять", "заказ", "стоимость поездки", "подача", "до клиента",
                "комфорт", "comfort");

        if (price == null || !orderContext) {
            hideAndReset();
            return;
        }

        if (!screenText.equals(previousOffer)) {
            previousOffer = screenText;
            send("SHOW_PRICE", price);
        }
    }

    private boolean isTripInProgress(String text) {
        return containsAny(text,
                "поездка началась",
                "пассажир в машине",
                "завершить поездку",
                "завершение поездки",
                "в пути с пассажиром",
                "оплата поездки",
                "высадка пассажира");
    }

    private String findPrice(String text) {
        String normalized = text.replace('\u00a0', ' ').replace('\u202f', ' ');
        Matcher matcher = PRICE_PATTERN.matcher(normalized);
        if (matcher.find()) {
            String digits = matcher.group(1).replaceAll("[^0-9]", "");
            try {
                int value = Integer.parseInt(digits);
                if (value >= 30 && value <= 100000) return value + " ₽";
            } catch (NumberFormatException ignored) { }
        }

        matcher = REVERSE_PRICE_PATTERN.matcher(normalized);
        if (matcher.find()) {
            try {
                int value = Integer.parseInt(matcher.group(1));
                if (value >= 30 && value <= 100000) return value + " ₽";
            } catch (NumberFormatException ignored) { }
        }
        return null;
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) if (text.contains(word)) return true;
        return false;
    }

    private void send(String action, String price) {
        Intent intent = new Intent(this, OverlayService.class);
        intent.setAction(action);
        if (price != null) intent.putExtra("price", price);
        try {
            startService(intent);
        } catch (Exception ignored) { }
    }

    private void hideAndReset() {
        previousOffer = "";
        send("HIDE_PRICE", null);
    }

    private void collectVisibleText(AccessibilityNodeInfo node, StringBuilder out, int depth) {
        if (node == null || depth > 30) return;
        CharSequence text = node.getText();
        CharSequence description = node.getContentDescription();
        if (text != null) out.append(text).append(' ');
        if (description != null) out.append(description).append(' ');
        for (int i = 0; i < node.getChildCount(); i++) {
            collectVisibleText(node.getChild(i), out, depth + 1);
        }
    }

    @Override
    public void onInterrupt() {
        hideAndReset();
    }
}
