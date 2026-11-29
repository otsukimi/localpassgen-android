package com.otsukimi.passgen;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * ローカルで動作するパスワードジェネレーター。
 * 通信は一切行わず、乱数には SecureRandom を使用する。
 * 数字と記号の個数を指定し、残りをアルファベットで埋める方式。
 * テーマ（ライト / ダーク / OLED / 自動）と各種設定は端末内に保存される。
 */
public class MainActivity extends Activity {

    // 文字セット
    private static final String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SYMBOLS = "!@#$%^&*";
    private static final String AMBIGUOUS = "Il1O0o|";

    private static final int BLUE_600 = 0xFF2563EB;
    private static final int EMERALD_600 = 0xFF059669;
    private static final int ROSE_500 = 0xFFF43F5E;
    private static final int AMBER_500 = 0xFFF59E0B;
    private static final int RED_500 = 0xFFEF4444;

    private static final String PREFS = "passgen_prefs";
    private static final int MODE_LIGHT = 0;
    private static final int MODE_DARK = 1;
    private static final int MODE_OLED = 2;
    private static final int MODE_AUTO = 3;

    /** テーマごとの色セット */
    private static class Palette {
        int pageBg, cardBg, cardStroke, pwBoxBg, pwBoxStroke;
        int optionsBg, optionsStroke, inputBg, inputStroke;
        int textMain, textLabel, textSub, divider;
        int legendAlpha, digitColor, symbolColor;
        int sliderBgBlue, sliderBgDigit, sliderBgSymbol;
        int switchTrackOff, switchThumbOff, segmentBg, segmentText;
        int copiedBg, copiedText;
    }

    private static Palette lightPalette() {
        Palette p = new Palette();
        p.pageBg = 0xFFF9FAFB; p.cardBg = Color.WHITE; p.cardStroke = 0;
        p.pwBoxBg = 0xFFF3F4F6; p.pwBoxStroke = 0xFFE5E7EB;
        p.optionsBg = 0xFFF9FAFB; p.optionsStroke = 0xFFF3F4F6;
        p.inputBg = 0xFFF9FAFB; p.inputStroke = 0xFFD1D5DB;
        p.textMain = 0xFF1F2937; p.textLabel = 0xFF374151; p.textSub = 0xFF6B7280;
        p.divider = 0xFFF3F4F6;
        p.legendAlpha = 0xFF1F2937; p.digitColor = 0xFF059669; p.symbolColor = 0xFFF43F5E;
        p.sliderBgBlue = 0xFFDBEAFE; p.sliderBgDigit = 0xFFD1FAE5; p.sliderBgSymbol = 0xFFFFE4E6;
        p.switchTrackOff = 0xFFD1D5DB; p.switchThumbOff = Color.WHITE;
        p.segmentBg = 0xFFF3F4F6; p.segmentText = 0xFF6B7280;
        p.copiedBg = 0xFFDCFCE7; p.copiedText = 0xFF16A34A;
        return p;
    }

    private static Palette darkPalette() {
        Palette p = new Palette();
        p.pageBg = 0xFF111827; p.cardBg = 0xFF1F2937; p.cardStroke = 0;
        p.pwBoxBg = 0xFF111827; p.pwBoxStroke = 0xFF374151;
        p.optionsBg = 0xFF111827; p.optionsStroke = 0xFF374151;
        p.inputBg = 0xFF111827; p.inputStroke = 0xFF4B5563;
        p.textMain = 0xFFF9FAFB; p.textLabel = 0xFFE5E7EB; p.textSub = 0xFF9CA3AF;
        p.divider = 0xFF374151;
        p.legendAlpha = 0xFFF9FAFB; p.digitColor = 0xFF34D399; p.symbolColor = 0xFFFB7185;
        p.sliderBgBlue = 0xFF1E3A8A; p.sliderBgDigit = 0xFF064E3B; p.sliderBgSymbol = 0xFF881337;
        p.switchTrackOff = 0xFF6B7280; p.switchThumbOff = 0xFFE5E7EB;
        p.segmentBg = 0xFF111827; p.segmentText = 0xFF9CA3AF;
        p.copiedBg = 0xFF064E3B; p.copiedText = 0xFF6EE7B7;
        return p;
    }

    private static Palette oledPalette() {
        Palette p = new Palette();
        p.pageBg = Color.BLACK; p.cardBg = Color.BLACK; p.cardStroke = 0xFF262626;
        p.pwBoxBg = 0xFF0A0A0A; p.pwBoxStroke = 0xFF262626;
        p.optionsBg = Color.BLACK; p.optionsStroke = 0xFF262626;
        p.inputBg = 0xFF0A0A0A; p.inputStroke = 0xFF404040;
        p.textMain = 0xFFF9FAFB; p.textLabel = 0xFFE5E7EB; p.textSub = 0xFF9CA3AF;
        p.divider = 0xFF262626;
        p.legendAlpha = 0xFFF9FAFB; p.digitColor = 0xFF34D399; p.symbolColor = 0xFFFB7185;
        p.sliderBgBlue = 0xFF172554; p.sliderBgDigit = 0xFF022C22; p.sliderBgSymbol = 0xFF4C0519;
        p.switchTrackOff = 0xFF525252; p.switchThumbOff = 0xFFE5E7EB;
        p.segmentBg = 0xFF171717; p.segmentText = 0xFF9CA3AF;
        p.copiedBg = 0xFF064E3B; p.copiedText = 0xFF6EE7B7;
        return p;
    }

    private final SecureRandom random = new SecureRandom();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private Palette palette;
    private int themeMode;
    private SharedPreferences prefs;

    private TextView passwordView;
    private Button copyButton;
    private LinearLayout legendRow;
    private TextView legendAlpha;
    private TextView legendDigit;
    private TextView legendSymbol;
    private EditText lengthInput;
    private SeekBar lengthBar;
    private int digitCountValue;
    private int symbolCountValue;
    private TextView digitCountView;
    private TextView symbolCountView;
    private Button digitMinus;
    private Button digitPlus;
    private Button symbolMinus;
    private Button symbolPlus;
    private Switch upperSwitch;
    private Switch lowerSwitch;
    private Switch safeSwitch;

    private String currentPassword = "";
    private boolean hasError = false;
    private boolean adjusting = false;
    private boolean syncingText = false;

    private final Runnable copyReset = new Runnable() {
        @Override
        public void run() {
            styleCopyButton(false);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        themeMode = prefs.getInt("theme_mode", MODE_AUTO);
        palette = resolvePalette(themeMode);
        setContentView(buildUi());
        generate();
    }

    private Palette resolvePalette(int mode) {
        switch (mode) {
            case MODE_LIGHT:
                return lightPalette();
            case MODE_DARK:
                return darkPalette();
            case MODE_OLED:
                return oledPalette();
            default: // 自動: システムのダークモード設定に従う
                int night = getResources().getConfiguration().uiMode
                        & Configuration.UI_MODE_NIGHT_MASK;
                return night == Configuration.UI_MODE_NIGHT_YES
                        ? darkPalette() : lightPalette();
        }
    }

    private void saveSettings() {
        if (lengthBar == null) {
            return;
        }
        prefs.edit()
                .putInt("length", length())
                .putInt("digits", digitCount())
                .putInt("symbols", symbolCount())
                .putBoolean("upper", upperSwitch.isChecked())
                .putBoolean("lower", lowerSwitch.isChecked())
                .putBoolean("safe", safeSwitch.isChecked())
                .apply();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int fill, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private GradientDrawable roundedTop(int fill, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        float r = dp(radiusDp);
        d.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        return d;
    }

    private GradientDrawable box(int fill, int stroke, int radiusDp) {
        GradientDrawable d = rounded(fill, radiusDp);
        if (stroke != 0) {
            d.setStroke(dp(1), stroke);
        }
        return d;
    }

    private View buildUi() {
        int savedLength = prefs.getInt("length", 16);
        int savedDigits = prefs.getInt("digits", 4);
        int savedSymbols = prefs.getInt("symbols", 2);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(palette.pageBg);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(16));
        scroll.addView(page);

        // カード
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(box(palette.cardBg, palette.cardStroke, 16));
        card.setElevation(dp(6));
        page.addView(card);

        // ヘッダー（青帯）
        TextView header = new TextView(this);
        header.setText("パスワード生成");
        header.setTextColor(Color.WHITE);
        header.setTextSize(22);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setGravity(Gravity.CENTER);
        header.setPadding(0, dp(24), 0, dp(24));
        header.setBackground(roundedTop(BLUE_600, 16));
        card.addView(header);

        // 本文
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(24), dp(24), dp(24), dp(24));
        card.addView(body);

        // パスワード表示ボックス
        LinearLayout pwBox = new LinearLayout(this);
        pwBox.setOrientation(LinearLayout.HORIZONTAL);
        pwBox.setGravity(Gravity.CENTER_VERTICAL);
        pwBox.setBackground(box(palette.pwBoxBg, palette.pwBoxStroke, 12));
        pwBox.setPadding(dp(16), dp(18), dp(16), dp(18));
        LinearLayout.LayoutParams pwBoxParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pwBoxParams.topMargin = dp(16);
        body.addView(pwBox, pwBoxParams);

        passwordView = new TextView(this);
        passwordView.setTextSize(20);
        passwordView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        passwordView.setTextIsSelectable(true);
        pwBox.addView(passwordView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 凡例
        legendRow = new LinearLayout(this);
        legendRow.setOrientation(LinearLayout.HORIZONTAL);
        legendRow.setGravity(Gravity.CENTER);
        legendRow.setPadding(0, dp(8), 0, 0);
        legendAlpha = legendItem(palette.legendAlpha);
        legendDigit = legendItem(palette.digitColor);
        legendSymbol = legendItem(palette.symbolColor);
        legendRow.addView(legendAlpha);
        legendRow.addView(legendDigit);
        legendRow.addView(legendSymbol);
        body.addView(legendRow);

        body.addView(divider());

        // 全体の文字数（自由記入欄＋スライダー）
        body.addView(buildLengthHeader());
        lengthBar = slider(BLUE_600, palette.sliderBgBlue, 56, savedLength - 8);
        lengthBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!lengthInput.hasFocus()) {
                    setLengthInputText(progress + 8);
                }
                if (adjusting) return;
                adjusting = true;
                int newLength = progress + 8;
                if (digitCountValue + symbolCountValue > newLength) {
                    symbolCountValue = Math.max(0, newLength - digitCountValue);
                }
                if (digitCountValue + symbolCountValue > newLength) {
                    digitCountValue = Math.max(0, newLength - symbolCountValue);
                }
                adjusting = false;
                refresh();
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        body.addView(lengthBar);

        // 数字の数・記号の数（ステッパー）
        digitCountValue = Math.min(savedDigits, savedLength);
        symbolCountValue = Math.min(savedSymbols, savedLength - digitCountValue);
        body.addView(stepperRow("数字の数", isDark() ? palette.digitColor : 0xFF047857, true));
        body.addView(stepperRow("記号の数", isDark() ? palette.symbolColor : 0xFFBE123C, false));

        body.addView(divider());

        // オプションパネル
        LinearLayout options = new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setBackground(box(palette.optionsBg, palette.optionsStroke, 12));
        options.setPadding(dp(8), dp(4), dp(8), dp(4));
        body.addView(options);

        upperSwitch = optionRow(options, "大文字を含める (A-Z)", null,
                prefs.getBoolean("upper", true), BLUE_600);
        lowerSwitch = optionRow(options, "小文字を含める (a-z)", null,
                prefs.getBoolean("lower", true), BLUE_600);

        View sep = new View(this);
        sep.setBackgroundColor(palette.divider);
        LinearLayout.LayoutParams sepParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        sepParams.setMargins(dp(8), dp(4), dp(8), dp(4));
        options.addView(sep, sepParams);

        safeSwitch = optionRow(options, "紛らわしい文字を除外", "I, l, 1, O, o, 0 などを除外します",
                prefs.getBoolean("safe", true), AMBER_500);

        // コピーボタン（独立・大型）
        copyButton = new Button(this);
        copyButton.setTextSize(16);
        copyButton.setTypeface(Typeface.DEFAULT_BOLD);
        copyButton.setElevation(dp(3));
        styleCopyButton(false);
        copyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyToClipboard();
            }
        });
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        copyParams.topMargin = dp(24);
        body.addView(copyButton, copyParams);

        // 再生成ボタン
        Button regen = new Button(this);
        regen.setText("再生成する");
        regen.setTextColor(Color.WHITE);
        regen.setTextSize(16);
        regen.setTypeface(Typeface.DEFAULT_BOLD);
        regen.setBackground(rounded(BLUE_600, 12));
        regen.setElevation(dp(3));
        regen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                generate();
            }
        });
        LinearLayout.LayoutParams regenParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        regenParams.topMargin = dp(12);
        body.addView(regen, regenParams);

        // テーマ（最下部・プルダウン）
        body.addView(divider());
        TextView themeLabel = new TextView(this);
        themeLabel.setText("テーマ");
        themeLabel.setTextSize(14);
        themeLabel.setTypeface(Typeface.DEFAULT_BOLD);
        themeLabel.setTextColor(palette.textLabel);
        themeLabel.setPadding(0, dp(6), 0, dp(6));
        body.addView(themeLabel);
        body.addView(buildThemeSpinner());

        return scroll;
    }

    private View buildThemeSpinner() {
        final String[] labels = {"ライト", "ダーク", "OLED", "自動"};
        Spinner spinner = new Spinner(this);
        spinner.setBackground(box(palette.inputBg, palette.inputStroke, 8));
        spinner.setPadding(dp(10), dp(6), dp(6), dp(6));
        spinner.setPopupBackgroundDrawable(rounded(palette.cardBg, 8));
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, labels) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(palette.textMain);
                tv.setTextSize(14);
                return tv;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getDropDownView(position, convertView, parent);
                tv.setTextColor(palette.textMain);
                tv.setTextSize(14);
                tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                return tv;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(themeMode);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position != themeMode) {
                    themeMode = position;
                    saveSettings();
                    prefs.edit().putInt("theme_mode", position).apply();
                    recreate();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        return spinner;
    }

    /** 数字・記号の個数を増減するステッパー行 */
    private View stepperRow(String label, int labelColor, final boolean isDigit) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(12), 0, dp(2));

        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(labelColor);
        row.addView(tv, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button minus = stepperButton("−");
        Button plus = stepperButton("＋");
        TextView count = new TextView(this);
        count.setTextSize(16);
        count.setTypeface(Typeface.DEFAULT_BOLD);
        count.setTextColor(palette.textMain);
        count.setGravity(Gravity.CENTER);
        count.setMinWidth(dp(40));

        minus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isDigit) {
                    if (digitCountValue > 0) digitCountValue--;
                } else {
                    if (symbolCountValue > 0) symbolCountValue--;
                }
                refresh();
            }
        });
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (isDigit) {
                    if (digitCountValue < length() - symbolCountValue) digitCountValue++;
                } else {
                    if (symbolCountValue < length() - digitCountValue) symbolCountValue++;
                }
                refresh();
            }
        });

        if (isDigit) {
            digitMinus = minus;
            digitPlus = plus;
            digitCountView = count;
        } else {
            symbolMinus = minus;
            symbolPlus = plus;
            symbolCountView = count;
        }
        row.addView(minus);
        row.addView(count);
        row.addView(plus);
        return row;
    }

    private Button stepperButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(palette.textMain);
        b.setBackground(box(palette.inputBg, palette.inputStroke, 10));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(44), dp(44));
        b.setLayoutParams(p);
        b.setPadding(0, 0, 0, 0);
        return b;
    }

    private void updateSteppers() {
        if (digitCountView == null) {
            return;
        }
        digitCountView.setText(String.valueOf(digitCountValue));
        symbolCountView.setText(String.valueOf(symbolCountValue));
        setStepperEnabled(digitMinus, digitCountValue > 0);
        setStepperEnabled(symbolMinus, symbolCountValue > 0);
        setStepperEnabled(digitPlus, digitCountValue < length() - symbolCountValue);
        setStepperEnabled(symbolPlus, symbolCountValue < length() - digitCountValue);
    }

    private void setStepperEnabled(Button b, boolean enabled) {
        b.setEnabled(enabled);
        b.setAlpha(enabled ? 1.0f : 0.35f);
    }

    private View buildLengthHeader() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, dp(2));

        TextView tv = new TextView(this);
        tv.setText("全体の文字数");
        tv.setTextSize(14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(palette.textLabel);
        row.addView(tv, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        lengthInput = new EditText(this);
        lengthInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        lengthInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        lengthInput.setGravity(Gravity.CENTER);
        lengthInput.setTextSize(14);
        lengthInput.setTypeface(Typeface.DEFAULT_BOLD);
        lengthInput.setTextColor(palette.textMain);
        lengthInput.setBackground(box(palette.inputBg, palette.inputStroke, 6));
        lengthInput.setPadding(dp(6), dp(4), dp(6), dp(4));
        lengthInput.setMinWidth(dp(56));
        lengthInput.setSelectAllOnFocus(true);
        setLengthInputText(prefs.getInt("length", 16));
        lengthInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override
            public void afterTextChanged(Editable s) {
                if (syncingText) {
                    return;
                }
                Integer v = parseLength(s.toString());
                if (v != null && v >= 8 && v <= 64 && v != length()) {
                    lengthBar.setProgress(v - 8);
                }
            }
        });
        lengthInput.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) {
                    // 入力終了時に 8〜64 へ丸めて表示を整える
                    Integer val = parseLength(lengthInput.getText().toString());
                    int clamped = val == null ? length() : Math.max(8, Math.min(64, val));
                    setLengthInputText(clamped);
                    if (clamped != length()) {
                        lengthBar.setProgress(clamped - 8);
                    }
                }
            }
        });
        row.addView(lengthInput);
        return row;
    }

    private Integer parseLength(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private void setLengthInputText(int value) {
        syncingText = true;
        lengthInput.setText(String.valueOf(value));
        syncingText = false;
    }

    private boolean isDark() {
        return palette.pageBg == Color.BLACK
                || palette.pageBg == 0xFF111827;
    }

    private SeekBar slider(int color, int bgColor, int max, int progress) {
        SeekBar bar = new SeekBar(this);
        bar.setMax(max);
        bar.setProgress(progress);
        bar.setProgressTintList(ColorStateList.valueOf(color));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(bgColor));
        bar.setThumbTintList(ColorStateList.valueOf(color));
        bar.setPadding(dp(4), dp(6), dp(4), dp(6));
        return bar;
    }

    private TextView legendItem(int color) {
        TextView tv = new TextView(this);
        tv.setTextSize(11);
        tv.setTextColor(color);
        tv.setPadding(dp(6), 0, dp(6), 0);
        return tv;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(palette.divider);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        p.setMargins(0, dp(16), 0, dp(2));
        v.setLayoutParams(p);
        return v;
    }

    private Switch optionRow(LinearLayout parent, String label, String subLabel,
                             boolean checked, int accentColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(10), dp(4), dp(10));

        View bar = new View(this);
        GradientDrawable barBg = new GradientDrawable();
        barBg.setColor(palette.textMain);
        barBg.setCornerRadius(dp(2));
        bar.setBackground(barBg);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(dp(5), dp(18));
        barParams.rightMargin = dp(10);
        row.addView(bar, barParams);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(14);
        tv.setTextColor(palette.textLabel);
        texts.addView(tv);
        if (subLabel != null) {
            TextView sub = new TextView(this);
            sub.setText(subLabel);
            sub.setTextSize(12);
            sub.setTextColor(palette.textSub);
            texts.addView(sub);
        }
        row.addView(texts, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.WHITE, palette.switchThumbOff}));
        sw.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{accentColor, palette.switchTrackOff}));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                generate();
            }
        });
        row.addView(sw);

        parent.addView(row);
        return sw;
    }

    private void styleCopyButton(boolean copied) {
        if (copyButton == null) {
            return;
        }
        if (copied) {
            copyButton.setText("✓ コピー済み");
            copyButton.setTextColor(palette.copiedText);
            copyButton.setBackground(rounded(palette.copiedBg, 12));
        } else {
            copyButton.setText("コピーする");
            copyButton.setTextColor(Color.WHITE);
            copyButton.setBackground(rounded(EMERALD_600, 12));
        }
        copyButton.setEnabled(!hasError && currentPassword.length() > 0);
    }

    private int length() {
        return lengthBar.getProgress() + 8;
    }

    private int digitCount() {
        return digitCountValue;
    }

    private int symbolCount() {
        return symbolCountValue;
    }

    private void refresh() {
        updateSteppers();
        generate();
    }

    private void copyToClipboard() {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && currentPassword.length() > 0 && !hasError) {
            clipboard.setPrimaryClip(ClipData.newPlainText("password", currentPassword));
            Toast.makeText(this, "コピーしました", Toast.LENGTH_SHORT).show();
            styleCopyButton(true);
            handler.removeCallbacks(copyReset);
            handler.postDelayed(copyReset, 2000);
        }
    }

    private String filter(String charset, boolean excludeAmbiguous) {
        if (!excludeAmbiguous) {
            return charset;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < charset.length(); i++) {
            char c = charset.charAt(i);
            if (AMBIGUOUS.indexOf(c) < 0) {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private char pick(String charset) {
        return charset.charAt(random.nextInt(charset.length()));
    }

    private void generate() {
        boolean safe = safeSwitch == null || safeSwitch.isChecked();
        String uppers = filter(UPPER, safe);
        String lowers = filter(LOWER, safe);
        String digits = filter(DIGITS, safe);
        String symbols = filter(SYMBOLS, safe);

        StringBuilder alphaPool = new StringBuilder();
        if (upperSwitch == null || upperSwitch.isChecked()) {
            alphaPool.append(uppers);
        }
        if (lowerSwitch == null || lowerSwitch.isChecked()) {
            alphaPool.append(lowers);
        }

        int len = lengthBar == null ? prefs.getInt("length", 16) : length();
        int numCount = digitCount();
        int symCount = symbolCount();
        int alphaCount = len - numCount - symCount;

        updateSteppers();

        if (alphaCount > 0 && alphaPool.length() == 0) {
            hasError = true;
            currentPassword = "";
            passwordView.setText("ABCの枠がありますが、大文字・小文字がオフになっています。");
            passwordView.setTextColor(RED_500);
            passwordView.setTextSize(14);
            passwordView.setTypeface(Typeface.DEFAULT);
            legendRow.setVisibility(View.GONE);
            styleCopyButton(false);
            saveSettings();
            return;
        }

        hasError = false;
        List<Character> chars = new ArrayList<Character>();
        for (int i = 0; i < numCount; i++) {
            chars.add(pick(digits));
        }
        for (int i = 0; i < symCount; i++) {
            chars.add(pick(symbols));
        }
        for (int i = 0; i < alphaCount; i++) {
            chars.add(pick(alphaPool.toString()));
        }

        // Fisher-Yates シャッフル
        for (int i = chars.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Character tmp = chars.get(i);
            chars.set(i, chars.get(j));
            chars.set(j, tmp);
        }

        StringBuilder sb = new StringBuilder();
        for (Character c : chars) {
            sb.append(c.charValue());
        }
        currentPassword = sb.toString();
        showPassword(currentPassword);

        legendRow.setVisibility(View.VISIBLE);
        legendAlpha.setText("● ABC (" + alphaCount + "文字)");
        legendDigit.setText("● 数字 (" + numCount + "文字)");
        legendSymbol.setText("● 記号 (" + symCount + "文字)");
        handler.removeCallbacks(copyReset);
        styleCopyButton(false);
        saveSettings();
    }

    private void showPassword(String password) {
        SpannableString styled = new SpannableString(password);
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            int color;
            if (Character.isLetter(c)) {
                color = palette.legendAlpha;
            } else if (Character.isDigit(c)) {
                color = palette.digitColor;
            } else {
                color = palette.symbolColor;
            }
            styled.setSpan(new ForegroundColorSpan(color), i, i + 1,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        passwordView.setTextSize(20);
        passwordView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        passwordView.setText(styled);
    }
}
