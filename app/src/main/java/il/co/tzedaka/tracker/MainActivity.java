package il.co.tzedaka.tracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int GREEN = Color.rgb(22, 137, 96);
    private static final int DARK_GREEN = Color.rgb(13, 76, 67);
    private static final int RED = Color.rgb(211, 82, 76);
    private static final int INK = Color.rgb(34, 54, 49);
    private static final int MUTED = Color.rgb(113, 132, 124);
    private static final int PAGE = Color.rgb(244, 248, 246);

    private SharedPreferences preferences;
    private TextView totalText;
    private TextView feedbackText;
    private EditText amountInput;
    private long totalAgorot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(PAGE);
        window.setNavigationBarColor(PAGE);
        window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE |
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        preferences = getSharedPreferences("tzedaka_data", MODE_PRIVATE);
        totalAgorot = loadOrMigrateTotal();
        buildScreen();
        refreshTotal();

        // Focus the amount field and open the numeric keyboard immediately on launch.
        amountInput.post(() -> {
            amountInput.requestFocus();
            InputMethodManager manager =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (manager != null) {
                manager.showSoftInput(amountInput, InputMethodManager.SHOW_IMPLICIT);
            }
        });
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(PAGE);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(22), dp(20), dp(24));
        page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        TextView logo = new TextView(this);
        logo.setText("♥");
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(25);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(roundRect(DARK_GREEN, 18));
        header.addView(logo, new LinearLayout.LayoutParams(dp(52), dp(52)));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(12), 0, 0, 0);
        TextView title = text("צדקה", 25, INK, true);
        TextView subtitle = text("מעקב התרומות שלך", 13, MUTED, false);
        titles.addView(title);
        addGap(titles, 3);
        titles.addView(subtitle);
        header.addView(titles, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        Button historyButton = new Button(this);
        historyButton.setText("◷  היסטוריה");
        historyButton.setTextSize(11);
        historyButton.setTextColor(DARK_GREEN);
        historyButton.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        historyButton.setAllCaps(false);
        historyButton.setMinHeight(0);
        historyButton.setMinimumHeight(0);
        historyButton.setPadding(dp(8), dp(3), dp(8), dp(3));
        historyButton.setBackground(roundRect(Color.rgb(225, 241, 234), 24));
        historyButton.setStateListAnimator(null);
        historyButton.setOnClickListener(v ->
                startActivity(new Intent(MainActivity.this, HistoryActivity.class)));
        header.addView(historyButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(38)));
        page.addView(header);
        addGap(page, 25);

        LinearLayout totalCard = new LinearLayout(this);
        totalCard.setOrientation(LinearLayout.VERTICAL);
        totalCard.setGravity(Gravity.CENTER);
        totalCard.setPadding(dp(22), dp(23), dp(22), dp(23));
        totalCard.setBackground(gradient(new int[]{
                Color.rgb(14, 91, 78), Color.rgb(24, 139, 99)}, 26));
        totalCard.setElevation(dp(5));

        TextView totalCaption = text("סך הצדקה שנתת עד היום", 15,
                Color.rgb(218, 241, 230), false);
        totalCaption.setGravity(Gravity.CENTER);
        totalCard.addView(totalCaption);

        totalText = text("0 ₪", 43, Color.WHITE, true);
        totalText.setGravity(Gravity.CENTER);
        totalText.setPadding(0, dp(8), 0, dp(3));
        totalCard.addView(totalText);

        page.addView(totalCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addGap(page, 27);

        TextView amountLabel = text("כמה נתת עכשיו?", 17, INK, true);
        page.addView(amountLabel);
        addGap(page, 10);

        amountInput = new EditText(this);
        amountInput.setSingleLine(true);
        amountInput.setTextSize(22);
        amountInput.setTextColor(INK);
        amountInput.setHintTextColor(Color.rgb(165, 178, 171));
        amountInput.setHint("לדוגמה: 15");
        amountInput.setInputType(InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amountInput.setTextDirection(View.TEXT_DIRECTION_LTR);
        amountInput.setGravity(Gravity.CENTER);
        amountInput.setPadding(dp(16), dp(15), dp(16), dp(15));
        amountInput.setSelectAllOnFocus(true);
        amountInput.setBackground(roundRect(Color.WHITE, 16));
        amountInput.setElevation(dp(1));
        page.addView(amountInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(62)));
        addGap(page, 13);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        Button addButton = actionButton("+  הוסף לסכום", GREEN);
        addButton.setOnClickListener(v -> changeTotal(true));
        Button subtractButton = actionButton("−  הפחת מהסכום", RED);
        subtractButton.setOnClickListener(v -> changeTotal(false));
        LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
                0, dp(58), 1);
        actions.addView(addButton, actionParams);
        LinearLayout.LayoutParams secondActionParams = new LinearLayout.LayoutParams(
                0, dp(58), 1);
        secondActionParams.setMargins(dp(10), 0, 0, 0);
        actions.addView(subtractButton, secondActionParams);
        page.addView(actions);
        addGap(page, 14);

        feedbackText = text("הסכום מתעדכן ונשמר אוטומטית", 13, MUTED, false);
        feedbackText.setGravity(Gravity.CENTER);
        page.addView(feedbackText);
        addGap(page, 27);

        TextView toolsLabel = text("ניהול הסכום", 16, INK, true);
        page.addView(toolsLabel);
        addGap(page, 11);

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        Button editButton = secondaryButton("✎  שינוי ידני");
        editButton.setOnClickListener(v -> showEditDialog());
        Button resetButton = secondaryButton("↺  איפוס");
        resetButton.setOnClickListener(v -> confirmReset());

        tools.addView(editButton, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        resetParams.setMargins(dp(10), 0, 0, 0);
        tools.addView(resetButton, resetParams);
        page.addView(tools);

        addGap(page, 26);
        TextView footer = text("הסכום נשמר במכשיר וממשיך להצטבר עד שתשנה או תאפס אותו ידנית.",
                12, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(dp(3), 1f);
        page.addView(footer);

        setContentView(scroll);
    }

    private void changeTotal(boolean adding) {
        Long amount = parseAgorot(amountInput.getText().toString(), false);
        if (amount == null) {
            amountInput.setError("נא להזין סכום תקין");
            amountInput.requestFocus();
            return;
        }
        if (amount <= 0) {
            amountInput.setError("הסכום חייב להיות גדול מאפס");
            amountInput.requestFocus();
            return;
        }
        if (!adding && amount > totalAgorot) {
            feedbackText.setText("אי אפשר להפחית יותר מהסכום המצטבר.");
            feedbackText.setTextColor(RED);
            return;
        }
        try {
            totalAgorot = adding ? Math.addExact(totalAgorot, amount)
                    : Math.subtractExact(totalAgorot, amount);
        } catch (ArithmeticException ex) {
            feedbackText.setText("הסכום גדול מדי.");
            feedbackText.setTextColor(RED);
            return;
        }
        appendTransaction(adding ? amount : -amount,
                adding ? "add" : "subtract", "");
        refreshTotal();
        feedbackText.setText((adding ? "נוספו " : "הופחתו ") + formatMoney(amount)
                + (adding ? " לסכום המצטבר." : " מהסכום המצטבר."));
        feedbackText.setTextColor(adding ? GREEN : MUTED);
        amountInput.setText("");
        hideKeyboard();
    }

    private void showEditDialog() {
        EditText field = dialogAmountField(formatEditable(totalAgorot));
        LinearLayout container = dialogContainer(field,
                "הזן את הסכום הכולל שברצונך לשמור:");
        new AlertDialog.Builder(this)
                .setTitle("שינוי הסכום")
                .setView(container)
                .setNegativeButton("ביטול", null)
                .setPositiveButton("שמירת הסכום", (dialog, which) -> {
                    Long entered = parseAgorot(field.getText().toString(), true);
                    if (entered == null) {
                        Toast.makeText(this, "נא להזין סכום תקין", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    long previousTotal = totalAgorot;
                    totalAgorot = entered;
                    long difference = totalAgorot - previousTotal;
                    if (difference != 0) {
                        appendTransaction(difference, "manual", "");
                    } else {
                        saveTotal();
                    }
                    refreshTotal();
                    feedbackText.setText("הסכום עודכן בהצלחה.");
                    feedbackText.setTextColor(GREEN);
                    hideKeyboard();
                }).show();
        field.requestFocus();
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle("לאפס את הסכום?")
                .setMessage("כל הסכום המצטבר יימחק ויחזור ל־0 ₪.")
                .setNegativeButton("ביטול", null)
                .setPositiveButton("כן, לאפס", (dialog, which) -> {
                    long previousTotal = totalAgorot;
                    totalAgorot = 0L;
                    if (previousTotal > 0) {
                        appendTransaction(-previousTotal, "reset", "איפוס ידני");
                    } else {
                        saveTotal();
                    }
                    refreshTotal();
                    feedbackText.setText("הסכום אופס בהצלחה.");
                    feedbackText.setTextColor(MUTED);
                }).show();
    }

    private void refreshTotal() {
        totalText.setText(formatMoney(totalAgorot));
    }

    private void saveTotal() {
        preferences.edit().putLong("total_all", totalAgorot).apply();
    }

    private void appendTransaction(long amountAgorot, String kind, String note) {
        JSONArray updated = new JSONArray();
        JSONArray oldHistory = readHistory();
        for (int i = 0; i < oldHistory.length(); i++) {
            JSONObject item = oldHistory.optJSONObject(i);
            if (item != null) updated.put(item);
        }
        JSONObject item = new JSONObject();
        try {
            item.put("id", UUID.randomUUID().toString());
            item.put("timestamp", System.currentTimeMillis());
            item.put("amount_agorot", amountAgorot);
            item.put("kind", kind);
            item.put("note", note == null ? "" : note);
            updated.put(item);
        } catch (JSONException ignored) {
            // Keep the total safe even if a history record cannot be serialized.
        }
        preferences.edit()
                .putLong("total_all", totalAgorot)
                .putString("history", updated.toString())
                .apply();
    }

    private JSONArray readHistory() {
        try {
            return new JSONArray(preferences.getString("history", "[]"));
        } catch (JSONException | ClassCastException ignored) {
            return new JSONArray();
        }
    }

    /**
     * Upgrades totals saved by the previous month-based version.
     * All previous monthly totals are combined once into one cumulative balance.
     */
    private long loadOrMigrateTotal() {
        if (preferences.getBoolean("cumulative_migration_done", false)) {
            return preferences.getLong("total_all", 0L);
        }

        long combined = preferences.getLong("total_all", 0L);
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key.startsWith("total_") && !"total_all".equals(key)
                    && value instanceof Long) {
                long oldMonthlyTotal = (Long) value;
                if (oldMonthlyTotal > 0) {
                    try {
                        combined = Math.addExact(combined, oldMonthlyTotal);
                    } catch (ArithmeticException overflow) {
                        combined = Long.MAX_VALUE;
                    }
                }
            }
        }

        preferences.edit()
                .putLong("total_all", combined)
                .putBoolean("cumulative_migration_done", true)
                .apply();
        return combined;
    }

    private Long parseAgorot(String raw, boolean allowZero) {
        if (raw == null) return null;
        String cleaned = raw.trim().replace(',', '.').replace("₪", "").replace(" ", "");
        if (cleaned.isEmpty()) return null;
        try {
            BigDecimal value = new BigDecimal(cleaned);
            if (value.signum() < 0 || (!allowZero && value.signum() == 0)) return null;
            return value.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
        } catch (NumberFormatException | ArithmeticException ex) {
            return null;
        }
    }

    private String formatMoney(long agorot) {
        NumberFormat number = NumberFormat.getNumberInstance(new Locale("he", "IL"));
        number.setMinimumFractionDigits(agorot % 100 == 0 ? 0 : 2);
        number.setMaximumFractionDigits(2);
        return number.format(agorot / 100.0) + " ₪";
    }

    private String formatEditable(long agorot) {
        DecimalFormat df = new DecimalFormat("0.##");
        df.setRoundingMode(RoundingMode.HALF_UP);
        return df.format(agorot / 100.0);
    }

    private EditText dialogAmountField(String value) {
        EditText field = new EditText(this);
        field.setSingleLine(true);
        field.setTextSize(20);
        field.setTextColor(INK);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.setTextDirection(View.TEXT_DIRECTION_LTR);
        field.setGravity(Gravity.CENTER);
        field.setText(value);
        field.setSelectAllOnFocus(true);
        field.setPadding(dp(12), dp(10), dp(12), dp(10));
        field.setBackground(roundRect(Color.rgb(245, 249, 247), 12));
        return field;
    }

    private LinearLayout dialogContainer(EditText field, String hint) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24), dp(4), dp(24), dp(8));
        TextView label = text(hint, 14, MUTED, false);
        box.addView(label);
        addGap(box, 9);
        box.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(55)));
        return box;
    }

    private Button actionButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(15);
        button.setTextColor(Color.WHITE);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(7), 0, dp(7), 0);
        button.setBackground(roundRect(color, 16));
        button.setStateListAnimator(null);
        return button;
    }

    private Button secondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(14);
        button.setTextColor(DARK_GREEN);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setBackground(roundStroke(Color.WHITE, Color.rgb(218, 230, 224), 15));
        button.setStateListAnimator(null);
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private void addGap(LinearLayout parent, int heightDp) {
        View gap = new View(this);
        parent.addView(gap, new LinearLayout.LayoutParams(1, dp(heightDp)));
    }

    private GradientDrawable roundRect(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private GradientDrawable roundStroke(int color, int strokeColor, int radiusDp) {
        GradientDrawable drawable = roundRect(color, radiusDp);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private GradientDrawable gradient(int[] colors, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, colors);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager manager =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (manager != null) manager.hideSoftInputFromWindow(amountInput.getWindowToken(), 0);
            amountInput.clearFocus();
        } catch (Exception ignored) {
            // The keyboard may already be hidden.
        }
    }
}
