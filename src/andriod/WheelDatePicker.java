package com.example.wheeldatepicker;

import android.app.Activity;
import android.app.AlertDialog;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.NumberPicker;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.DateFormatSymbols;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class WheelDatePicker extends CordovaPlugin {

    private static final String FORMAT = "yyyy-MM-dd";

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        if ("show".equals(action)) {
            final JSONObject opts = args.optJSONObject(0) != null ? args.optJSONObject(0) : new JSONObject();
            cordova.getActivity().runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    showDialog(opts, callbackContext);
                }
            });
            return true;
        }
        return false;
    }

    private Calendar parse(String s, Calendar fallback) {
        if (s == null || s.isEmpty() || "null".equals(s)) return fallback;
        try {
            SimpleDateFormat f = new SimpleDateFormat(FORMAT, Locale.US);
            f.setLenient(false);
            Calendar c = Calendar.getInstance();
            c.setTime(f.parse(s));
            return c;
        } catch (ParseException e) {
            return fallback;
        }
    }

    private int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }

    private void showDialog(JSONObject opts, final CallbackContext cb) {
        final Activity act = cordova.getActivity();

        final Calendar min = parse(opts.optString("min", null), null);
        final Calendar max = parse(opts.optString("max", null), null);
        Calendar start = parse(opts.optString("date", null), Calendar.getInstance());

        int minYear = min != null ? min.get(Calendar.YEAR) : 1900;
        int maxYear = max != null ? max.get(Calendar.YEAR) : 2100;

        final NumberPicker day = new NumberPicker(act);
        final NumberPicker month = new NumberPicker(act);
        final NumberPicker year = new NumberPicker(act);

        String[] months = new DateFormatSymbols(Locale.getDefault()).getShortMonths();
        String[] twelve = new String[12];
        System.arraycopy(months, 0, twelve, 0, 12);

        month.setMinValue(0);
        month.setMaxValue(11);
        month.setDisplayedValues(twelve);
        year.setMinValue(minYear);
        year.setMaxValue(maxYear);
        year.setWrapSelectorWheel(false);
        day.setMinValue(1);

        final NumberPicker[] all = { day, month, year };
        for (NumberPicker p : all) {
            p.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);
        }

        final boolean[] busy = { false };

        // Keeps the wheels consistent and clamped to min/max
        final Updater updater = new Updater(day, month, year, min, max);
        updater.set(start);

        NumberPicker.OnValueChangeListener listener = new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker picker, int oldVal, int newVal) {
                if (busy[0]) return;
                busy[0] = true;
                Calendar c = Calendar.getInstance();
                c.clear();
                c.set(year.getValue(), month.getValue(), 1);
                int dim = c.getActualMaximum(Calendar.DAY_OF_MONTH);
                c.set(Calendar.DAY_OF_MONTH, Math.min(day.getValue(), dim));
                updater.set(c);
                busy[0] = false;
            }
        };
        day.setOnValueChangedListener(listener);
        month.setOnValueChangedListener(listener);
        year.setOnValueChangedListener(listener);

        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(act, 16), dp(act, 16), dp(act, 16), dp(act, 8));
        for (NumberPicker p : all) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(act, 4), 0, dp(act, 4), 0);
            row.addView(p, lp);
        }

        AlertDialog dialog = new AlertDialog.Builder(act)
                .setView(row)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String result = String.format(Locale.US, "%04d-%02d-%02d",
                            year.getValue(), month.getValue() + 1, day.getValue());
                    cb.success(result);
                })
                .setNegativeButton(android.R.string.cancel, (d, w) -> cb.error("cancelled"))
                .setOnCancelListener(d -> cb.error("cancelled"))
                .create();
        dialog.show();
    }

    /** Keeps the three wheels consistent and inside [min, max]. */
    private static class Updater {
        private final NumberPicker day, month, year;
        private final Calendar min, max;

        Updater(NumberPicker day, NumberPicker month, NumberPicker year, Calendar min, Calendar max) {
            this.day = day;
            this.month = month;
            this.year = year;
            this.min = min;
            this.max = max;
        }

        void set(Calendar c) {
            Calendar v = (Calendar) c.clone();
            if (min != null && v.before(min)) v = (Calendar) min.clone();
            if (max != null && v.after(max)) v = (Calendar) max.clone();

            int y = Math.max(year.getMinValue(), Math.min(year.getMaxValue(), v.get(Calendar.YEAR)));
            year.setValue(y);
            month.setValue(v.get(Calendar.MONTH));

            Calendar probe = Calendar.getInstance();
            probe.clear();
            probe.set(y, v.get(Calendar.MONTH), 1);
            int dim = probe.getActualMaximum(Calendar.DAY_OF_MONTH);
            day.setMaxValue(dim);
            day.setValue(Math.min(v.get(Calendar.DAY_OF_MONTH), dim));
        }
    }
}
