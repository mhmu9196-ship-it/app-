package il.co.tzedaka.tracker;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

public class HistoryActivity extends Activity {
    private static final int GREEN = Color.rgb(64, 169, 128);
    private static final int DARK_GREEN = Color.rgb(63, 132, 108);
    private static final int RED = Color.rgb(218, 119, 113);
    private static final int INK = Color.rgb(55, 73, 66);
    private static final int MUTED = Color.rgb(132, 151, 142);
    private static final int PAGE = Color.rgb(249, 251, 249);

    private SharedPreferences preferences;
    private LinearLayout listContainer;
    private TextView countText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(PAGE);
        getWindow().setNavigationBarColor(PAGE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        preferences = getSharedPreferences("tzedaka_data", MODE_PRIVATE);
        buildScreen();
        refreshList();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(10), dp(8), dp(10), dp(8));
        root.setBackgroundColor(PAGE);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = text("היסטוריית תנועות", 20, INK, true);
        header.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button back = smallButton("חזרה", DARK_GREEN, Color.rgb(225, 241, 234));
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
        root.addView(header);
        addGap(root, 7);

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        Button rangeButton = smallButton("בחירת טווח תאריכים", DARK_GREEN, Color.rgb(239, 248, 242));
        rangeButton.setOnClickListener(v -> chooseStartDate());
        tools.addView(rangeButton, new LinearLayout.LayoutParams(0, dp(44), 1));

        Button clearButton = smallButton("מחיקת כל ההיסטוריה", RED, Color.rgb(255, 245, 244));
        clearButton.setOnClickListener(v -> confirmDeleteAll());
        LinearLayout.LayoutParams clearParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        clearParams.setMargins(dp(6), 0, 0, 0);
        tools.addView(clearButton, clearParams);
        root.addView(tools);
        addGap(root, 5);

        countText = text("", 12, MUTED, false);
        root.addView(countText);
        addGap(root, 3);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(true);
        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.addView(listContainer, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (listContainer != null) refreshList();
    }

    private void refreshList() {
        listContainer.removeAllViews();
        JSONArray stored = readHistory();
        ArrayList<JSONObject> items = new ArrayList<>();
        for (int i = 0; i < stored.length(); i++) {
            JSONObject item = stored.optJSONObject(i);
            if (item != null) items.add(item);
        }
        Collections.sort(items, new Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject left, JSONObject right) {
                return Long.compare(right.optLong("timestamp"), left.optLong("timestamp"));
            }
        });

        countText.setText(items.size() + " תנועות שמורות");
        if (items.isEmpty()) {
            TextView empty = text("אין עדיין תנועות בהיסטוריה.", 13, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(8), dp(28), dp(8), dp(28));
            listContainer.addView(empty);
            return;
        }

        for (JSONObject item : items) {
            listContainer.addView(createHistoryRow(item),
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            View divider = new View(this);
            divider.setBackgroundColor(Color.rgb(232, 239, 234));
            listContainer.addView(divider, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        }
    }

    private View createHistoryRow(JSONObject item) {
        String id = item.optString("id", "");
        long timestamp = item.optLong("timestamp", 0L);
        long amount = item.optLong("amount_agorot", 0L);
        String note = item.optString("note", "");
        String kind = item.optString("kind", "add");

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setPadding(dp(5), dp(7), dp(5), dp(7));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.CENTER_VERTICAL);

        TextView date = text(formatHebrewDateTime(timestamp), 12, MUTED, false);
        date.setSingleLine(true);
        date.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(date);

        String noteText = note.trim().isEmpty() ? "ללא הערה" : note.trim();
        TextView noteView = text(noteText, 12, note.trim().isEmpty()
                ? Color.rgb(160, 170, 165) : INK, false);
        noteView.setSingleLine(true);
        noteView.setEllipsize(TextUtils.TruncateAt.END);
        info.addView(noteView);

        row.addView(info, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        LinearLayout amountColumn = new LinearLayout(this);
        amountColumn.setOrientation(LinearLayout.VERTICAL);
        amountColumn.setGravity(Gravity.CENTER);
        TextView amountView = text(formatSignedMoney(amount), 13,
                amount >= 0 ? GREEN : RED, true);
        amountView.setGravity(Gravity.CENTER);
        amountColumn.addView(amountView);
        TextView kindView = text(kindLabel(kind), 10, MUTED, false);
        kindView.setGravity(Gravity.CENTER);
        amountColumn.addView(kindView);
        row.addView(amountColumn, new LinearLayout.LayoutParams(dp(78),
                ViewGroup.LayoutParams.WRAP_CONTENT));

        Button noteButton = iconButton("✎", DARK_GREEN);
        noteButton.setContentDescription("הוספת הערה או עריכת הערה");
        noteButton.setOnClickListener(v -> editNote(id, note));
        row.addView(noteButton, new LinearLayout.LayoutParams(dp(40), dp(40)));

        Button deleteButton = iconButton("×", RED);
        deleteButton.setContentDescription("הסרת התנועה מההיסטוריה");
        deleteButton.setOnClickListener(v -> confirmDeleteOne(id));
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(38), dp(40));
        deleteParams.setMargins(dp(2), 0, 0, 0);
        row.addView(deleteButton, deleteParams);
        return row;
    }

    private void editNote(String id, String currentNote) {
        EditText field = new EditText(this);
        field.setText(currentNote);
        field.setHint("כתוב הערה לתנועה");
        field.setTextSize(14);
        field.setTextColor(INK);
        field.setInputType(InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setMinLines(2);
        field.setMaxLines(4);
        field.setGravity(Gravity.TOP | Gravity.RIGHT);
        field.setPadding(dp(10), dp(8), dp(10), dp(8));
        field.setBackground(roundStroke(Color.WHITE, Color.rgb(224, 236, 228), 12));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(4), dp(20), dp(4));
        TextView hint = text("אפשר להוסיף פרטים שיעזרו לך לזכור את התנועה.", 12, MUTED, false);
        box.addView(hint);
        addGap(box, 7);
        box.addView(field, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(88)));

        new AlertDialog.Builder(this)
                .setTitle("הערה לתנועה")
                .setView(box)
                .setNegativeButton("ביטול", null)
                .setPositiveButton("שמירת הערה", (dialog, which) -> {
                    updateNote(id, field.getText().toString().trim());
                    refreshList();
                })
                .show();
    }

    private void updateNote(String id, String note) {
        JSONArray old = readHistory();
        JSONArray updated = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item == null) continue;
            if (item.optString("id").equals(id)) {
                try {
                    item.put("note", note);
                } catch (JSONException ignored) {
                    // Preserve the existing item if note serialization fails.
                }
            }
            updated.put(item);
        }
        preferences.edit().putString("history", updated.toString()).apply();
    }

    private void confirmDeleteOne(String id) {
        new AlertDialog.Builder(this)
                .setTitle("להסיר את התנועה מההיסטוריה?")
                .setMessage("התנועה תיעלם מהרשימה, אבל הסכום הכולל של הצדקה לא ישתנה.")
                .setNegativeButton("ביטול", null)
                .setPositiveButton("הסרה מההיסטוריה", (dialog, which) -> {
                    removeById(id);
                    refreshList();
                })
                .show();
    }

    private void removeById(String id) {
        JSONArray old = readHistory();
        JSONArray updated = new JSONArray();
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item != null && !item.optString("id").equals(id)) updated.put(item);
        }
        // Intentionally update only history; the accumulated donation total is untouched.
        preferences.edit().putString("history", updated.toString()).apply();
    }

    private void confirmDeleteAll() {
        new AlertDialog.Builder(this)
                .setTitle("למחוק את כל ההיסטוריה?")
                .setMessage("כל התנועות וההערות יימחקו מהרשימה. הסכום הכולל של הצדקה יישאר ללא שינוי.")
                .setNegativeButton("ביטול", null)
                .setPositiveButton("מחיקת ההיסטוריה", (dialog, which) -> {
                    preferences.edit().putString("history", "[]").apply();
                    refreshList();
                })
                .show();
    }

    private void chooseStartDate() {
        Calendar today = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this,
                (DatePicker view, int year, int month, int day) -> {
                    Calendar start = Calendar.getInstance();
                    start.set(year, month, day, 0, 0, 0);
                    start.set(Calendar.MILLISECOND, 0);
                    chooseEndDate(start);
                },
                today.get(Calendar.YEAR), today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH));
        picker.setTitle("בחירת תאריך התחלה");
        picker.show();
    }

    private void chooseEndDate(Calendar start) {
        Calendar initial = (Calendar) start.clone();
        Calendar today = Calendar.getInstance();
        if (today.after(initial)) initial = today;
        DatePickerDialog picker = new DatePickerDialog(this,
                (DatePicker view, int year, int month, int day) -> {
                    Calendar end = Calendar.getInstance();
                    end.set(year, month, day, 23, 59, 59);
                    end.set(Calendar.MILLISECOND, 999);
                    if (end.getTimeInMillis() < start.getTimeInMillis()) {
                        Toast.makeText(this, "תאריך הסיום מוקדם מתאריך ההתחלה.", Toast.LENGTH_LONG).show();
                        return;
                    }
                    confirmDeleteRange(start.getTimeInMillis(), end.getTimeInMillis());
                },
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMinDate(start.getTimeInMillis());
        picker.setTitle("בחירת תאריך סיום");
        picker.show();
    }

    private void confirmDeleteRange(long from, long to) {
        String message = "למחוק את כל התנועות מתאריך " + formatHebrewDate(from)
                + " ועד " + formatHebrewDate(to)
                + "?\n\nהסכום הכולל של הצדקה לא ישתנה.";
        new AlertDialog.Builder(this)
                .setTitle("מחיקה לפי טווח תאריכים")
                .setMessage(message)
                .setNegativeButton("ביטול", null)
                .setPositiveButton("מחיקת התנועות", (dialog, which) -> {
                    int removed = deleteRange(from, to);
                    refreshList();
                    Toast.makeText(this, "נמחקו " + removed + " תנועות מההיסטוריה.", Toast.LENGTH_LONG).show();
                })
                .show();
    }

    private int deleteRange(long from, long to) {
        JSONArray old = readHistory();
        JSONArray updated = new JSONArray();
        int removed = 0;
        for (int i = 0; i < old.length(); i++) {
            JSONObject item = old.optJSONObject(i);
            if (item == null) continue;
            long time = item.optLong("timestamp", -1L);
            if (time >= from && time <= to) {
                removed++;
            } else {
                updated.put(item);
            }
        }
        // Only the history array is changed. The donation balance is never touched here.
        preferences.edit().putString("history", updated.toString()).apply();
        return removed;
    }

    private JSONArray readHistory() {
        try {
            return new JSONArray(preferences.getString("history", "[]"));
        } catch (JSONException | ClassCastException ignored) {
            return new JSONArray();
        }
    }

    private String formatHebrewDateTime(long timestamp) {
        return formatHebrewDate(timestamp) + " · "
                + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(timestamp));
    }

    private String formatHebrewDate(long timestamp) {
        Date date = new Date(timestamp);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            android.icu.util.HebrewCalendar calendar = new android.icu.util.HebrewCalendar();
            calendar.setTimeInMillis(timestamp);
            android.icu.text.SimpleDateFormat formatter =
                    new android.icu.text.SimpleDateFormat("d MMMM y",
                            new android.icu.util.ULocale("he_IL@calendar=hebrew"));
            formatter.setCalendar(calendar);
            return formatter.format(date);
        }
        return new SimpleDateFormat("dd/MM/yyyy", new Locale("he", "IL")).format(date);
    }

    private String formatSignedMoney(long amount) {
        String sign = amount >= 0 ? "+" : "−";
        long absolute = Math.abs(amount);
        NumberFormat number = NumberFormat.getNumberInstance(new Locale("he", "IL"));
        number.setMinimumFractionDigits(absolute % 100 == 0 ? 0 : 2);
        number.setMaximumFractionDigits(2);
        return sign + number.format(absolute / 100.0) + " ₪";
    }

    private String kindLabel(String kind) {
        switch (kind) {
            case "subtract": return "הפחתה";
            case "manual": return "שינוי ידני";
            case "reset": return "איפוס";
            default: return "הוספה";
        }
    }

    private Button smallButton(String label, int textColor, int backgroundColor) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setTextColor(textColor);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(9), 0, dp(9), 0);
        button.setBackground(roundStroke(backgroundColor,
                Color.rgb(218, 230, 224), 11));
        button.setStateListAnimator(null);
        return button;
    }

    private Button iconButton(String label, int color) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(20);
        button.setTextColor(color);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(roundStroke(Color.WHITE,
                Color.rgb(224, 236, 228), 10));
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
