package com.profans.pulseprank;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.view.Gravity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Space;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int ACCENT = 0xffffc267;
    private static final int BACKGROUND = 0xff0d1118;
    private static final int BORDER = 0xff2b3848;
    private static final long HOLD_DELAY = 140;
    private static final int INK = 0xfff4f7fc;
    private static final int MUTED = 0xffb6c2d3;
    private static final int PANEL = 0xff161d27;
    private static final long TAP_PREVIEW_TIME = 220;
    private PulseAudio audio;
    private boolean audioEnabled;
    private boolean flashEnabled;
    private int frequency;
    private PulseHaptics haptics;
    private boolean holding;
    private SharedPreferences preferences;
    private long pressedAt;
    private boolean repeating;
    private PulseStage stage;
    private int strength;
    private TorchPulse torch;
    private TriggerButton trigger;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable beginRepeating = () -> {
        if (!holding) return;
        repeating = true;
        haptics.start(strength, frequency, true);
        if (audioEnabled) audio.loop(frequency);
    };
    private final Runnable endPreview = () -> setDischarging(false);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SharedPreferences sharedPreferences = getSharedPreferences("pulse", MODE_PRIVATE);
        this.preferences = sharedPreferences;
        this.strength = sharedPreferences.getInt("strength", 65);
        this.frequency = this.preferences.getInt("frequency", 6);
        this.haptics = new PulseHaptics(this);
        this.audioEnabled = this.preferences.getBoolean("audio", true);
        this.audio = new PulseAudio(this);
        this.torch = new TorchPulse(this, this.handler);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);
        LinearLayout root = column();
        root.setBackgroundColor(BACKGROUND);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            getWindow().setStatusBarContrastEnforced(false);
            getWindow().setNavigationBarContrastEnforced(false);
            root.setOnApplyWindowInsetsListener(MainActivity::applyInsets);
        }
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        int screenWidth = getResources().getConfiguration().screenWidthDp;
        int screenHeight = getResources().getConfiguration().screenHeightDp;
        int contentWidth = Math.max(1, Math.min(500, screenWidth - ((screenWidth < 360 ? 16 : 22) * 2)));
        FrameLayout bodyFrame = new FrameLayout(this);
        scrollView.addView(bodyFrame, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout body = column();
        body.setPadding(0, dp(14.0f), 0, dp(4.0f));
        bodyFrame.addView(body, new FrameLayout.LayoutParams(dp(contentWidth), -1, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        TextView title = text(getString(R.string.app_name), 30, INK, true);
        body.addView(title);
        title.setAccessibilityHeading(true);
        body.addView(text(getString(R.string.subtitle), 13, MUTED, false), vertical(-1, -2, 4));
        PulseStage pulseStage = new PulseStage(this);
        this.stage = pulseStage;
        pulseStage.setTuning(this.strength, this.frequency);
        this.stage.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        body.addView(this.stage, vertical(-1, dp(Math.max(218, Math.min(410, Math.round(screenHeight * 0.44f)))), 16));
        LinearLayout settings = column();
        settings.setBackground(card(PANEL, 19, BORDER));
        settings.setPadding(dp(15.0f), dp(9.0f), dp(15.0f), dp(7.0f));
        body.addView(settings, vertical(-1, -2, 12));
        addSetting(settings, "震动强度", "%", 0, 100, this.strength, true);
        View divider = new View(this);
        divider.setBackgroundColor(BORDER);
        settings.addView(divider, vertical(-1, dp(1.0f), 3));
        addSetting(settings, "震动频次", " Hz", 1, PulseHaptics.MAX_FREQUENCY, this.frequency, false);
        addEffectSwitches(settings);
        FrameLayout footer = new FrameLayout(this);
        root.addView(footer, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout controls = column();
        controls.setPadding(0, dp(6.0f), 0, dp(9.0f));
        footer.addView(controls, new FrameLayout.LayoutParams(dp(contentWidth), -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        TriggerButton triggerButton = new TriggerButton();
        this.trigger = triggerButton;
        controls.addView(triggerButton, new LinearLayout.LayoutParams(-1, dp(54.0f)));
        TextView hint = text(this.haptics.isAvailable() ? "点按一次 · 长按连续" : "点按一次 · 长按连续 · 当前设备无震动马达", 12, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        controls.addView(hint, vertical(-1, -2, 6));
        setContentView(root);
        root.requestApplyInsets();
    }

    private static WindowInsets applyInsets(View view, WindowInsets windowInsets) {
        Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
        return WindowInsets.CONSUMED;
    }

    private void addEffectSwitches(LinearLayout parent) {
        View divider = new View(this);
        divider.setBackgroundColor(BORDER);
        parent.addView(divider, vertical(-1, dp(1.0f), 2));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, vertical(-1, -2, 1));
        Switch sound = effectSwitch("音效");
        sound.setChecked(this.audioEnabled);
        row.addView(sound, new LinearLayout.LayoutParams(0, -2, 1.0f));
        sound.setOnCheckedChangeListener((button, enabled) -> setAudioEnabled(enabled));
        row.addView(new Space(this), new LinearLayout.LayoutParams(dp(20.0f), 1));
        Switch flash = effectSwitch("闪光灯");
        flash.setEnabled(this.torch.hasRearFlash());
        flash.setContentDescription(this.torch.hasRearFlash() ? "后置闪光灯，每秒最多两闪" : "未检测到后置闪光灯");
        flash.setTooltipText(this.torch.hasRearFlash() ? "按下时闪烁，每秒最多两闪" : "未检测到后置闪光灯");
        row.addView(flash, new LinearLayout.LayoutParams(0, -2, 1.0f));
        flash.setOnCheckedChangeListener((button, enabled) -> setFlashEnabled(enabled));
    }

    private void setAudioEnabled(boolean enabled) {
        this.audioEnabled = enabled;
        this.preferences.edit().putBoolean("audio", enabled).apply();
        if (!enabled) {
            this.audio.stop();
        } else if (this.holding && this.repeating) {
            this.audio.loop(this.frequency);
        }
    }

    private void setFlashEnabled(boolean enabled) {
        this.flashEnabled = enabled;
        if (!enabled) {
            this.torch.stop();
        } else if (this.holding) {
            this.torch.start();
        }
    }

    private Switch effectSwitch(String label) {
        Switch button = new Switch(this);
        button.setText(label);
        button.setTextSize(13.0f);
        button.setTextColor(ColorStateList.valueOf(INK));
        button.setSwitchPadding(dp(4.0f));
        button.setMinHeight(dp(46.0f));
        button.setShowText(false);
        return button;
    }

    private void addSetting(LinearLayout parent, String name, final String unit, int min, int max, int initial, final boolean isStrength) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(row, vertical(-1, -2, 5));
        row.addView(text(name, 14, INK, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        final TextView value = text(initial + unit, 15, ACCENT, true);
        value.setTypeface(Typeface.create("sans-serif-monospace", Typeface.BOLD));
        row.addView(value);
        value.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        SeekBar seekBar = new SeekBar(this);
        seekBar.setMin(min);
        seekBar.setMax(max);
        seekBar.setProgress(initial);
        seekBar.setPadding(dp(10.0f), 0, dp(10.0f), 0);
        seekBar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(0xff445363));
        seekBar.setThumbTintList(ColorStateList.valueOf(ACCENT));
        seekBar.setContentDescription(name);
        updateStateDescription(seekBar, initial, unit);
        parent.addView(seekBar, new LinearLayout.LayoutParams(-1, dp(44.0f)));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                value.setText(progress + unit);
                MainActivity.this.updateStateDescription(bar, progress, unit);
                if (isStrength) {
                    MainActivity.this.strength = progress;
                    MainActivity.this.preferences.edit().putInt("strength", progress).apply();
                } else {
                    MainActivity.this.frequency = progress;
                    MainActivity.this.preferences.edit().putInt("frequency", progress).apply();
                }
                MainActivity.this.stage.setTuning(MainActivity.this.strength, MainActivity.this.frequency);
                if (MainActivity.this.holding && MainActivity.this.repeating) {
                    MainActivity.this.haptics.start(MainActivity.this.strength, MainActivity.this.frequency, true);
                    if (MainActivity.this.audioEnabled && !isStrength) {
                        MainActivity.this.audio.loop(MainActivity.this.frequency);
                    }
                }
                if (MainActivity.this.strength == 0) {
                    MainActivity.this.haptics.stop();
                }
            }
        });
    }

    private void updateStateDescription(SeekBar slider, int value, String unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            slider.setStateDescription(unit.equals("%") ? "百分之" + value : value + " 赫兹");
        }
    }

    private void startHolding() {
        this.handler.removeCallbacks(this.endPreview);
        this.holding = true;
        this.pressedAt = SystemClock.uptimeMillis();
        this.repeating = false;
        setDischarging(true);
        this.haptics.start(this.strength, this.frequency, false);
        if (this.audioEnabled) {
            this.audio.preview();
        }
        if (this.flashEnabled) {
            this.torch.start();
        }
        this.handler.postDelayed(this.beginRepeating, Math.max(HOLD_DELAY, Math.round(1000.0f / this.frequency)));
    }

    private void releaseTrigger() {
        this.handler.removeCallbacks(this.beginRepeating);
        this.holding = false;
        if (SystemClock.uptimeMillis() - this.pressedAt >= HOLD_DELAY) {
            this.haptics.stop();
            this.audio.stop();
            this.torch.stop();
            setDischarging(false);
        } else {
            this.torch.finishTap();
            this.handler.postDelayed(this.endPreview, TAP_PREVIEW_TIME);
        }
        this.repeating = false;
    }

    private void cancelTrigger() {
        this.handler.removeCallbacks(this.beginRepeating);
        this.handler.removeCallbacks(this.endPreview);
        this.holding = false;
        this.repeating = false;
        this.haptics.stop();
        this.audio.stop();
        this.torch.stop();
        setDischarging(false);
    }

    private void accessibleTap() {
        if (this.holding) {
            return;
        }
        this.handler.removeCallbacks(this.endPreview);
        setDischarging(true);
        this.haptics.start(this.strength, this.frequency, false);
        if (this.audioEnabled) {
            this.audio.preview();
        }
        if (this.flashEnabled) {
            this.torch.preview();
        }
        this.handler.postDelayed(this.endPreview, TAP_PREVIEW_TIME);
    }

    private void setDischarging(boolean enabled) {
        this.stage.setDischarging(enabled);
        this.trigger.showDischarging(enabled);
    }

    @Override
    protected void onPause() {
        super.onPause();
        this.trigger.cancelGesture();
    }

    @Override
    protected void onDestroy() {
        this.audio.close();
        this.torch.close();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean enabled) {
        TriggerButton triggerButton;
        super.onWindowFocusChanged(enabled);
        if (enabled || (triggerButton = this.trigger) == null) {
            return;
        }
        triggerButton.cancelGesture();
    }

    private LinearLayout column() {
        LinearLayout linearLayout = new LinearLayout(this);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        return linearLayout;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView textView = new TextView(this);
        textView.setText(value);
        textView.setTextSize(size);
        textView.setTextColor(color);
        textView.setIncludeFontPadding(false);
        if (bold) {
            textView.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return textView;
    }

    private LinearLayout.LayoutParams vertical(int width, int height, int top) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(width, height);
        layoutParams.topMargin = dp(top);
        return layoutParams;
    }

    private GradientDrawable card(int fill, int radius, int stroke) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(fill);
        gradientDrawable.setCornerRadius(dp(radius));
        if (stroke != 0) {
            gradientDrawable.setStroke(dp(1), stroke);
        }
        return gradientDrawable;
    }

    private int dp(float value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private final class TriggerButton extends Button {
        private static final int NONE = -1;
        private boolean active;
        private final Path icon;
        private final Paint iconPaint;
        private final GradientDrawable idleBackground;
        private final GradientDrawable liveBackground;
        private int pointer;
        private boolean touchClick;

        TriggerButton() {
            super(MainActivity.this);
            GradientDrawable gradientDrawableCard = MainActivity.this.card(MainActivity.ACCENT, 16, 0);
            this.idleBackground = gradientDrawableCard;
            this.liveBackground = MainActivity.this.card(-10857, 16, 0);
            Paint paint = new Paint(1);
            this.iconPaint = paint;
            Path path = new Path();
            this.icon = path;
            this.pointer = NONE;
            setAllCaps(false);
            setText("按下放电");
            setTextColor(-14280436);
            setTextSize(17.0f);
            setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            setIncludeFontPadding(false);
            setGravity(Gravity.CENTER);
            setPadding(MainActivity.this.dp(24.0f), 0, 0, 0);
            setBackground(gradientDrawableCard);
            setStateListAnimator(null);
            setSoundEffectsEnabled(false);
            setContentDescription("放电。点按一次，长按连续");
            setOnClickListener(view -> {
                if (!touchClick) accessibleTap();
            });
            paint.setColor(-14280436);
            path.moveTo(10.0f, 0.0f);
            path.lineTo(1.0f, 11.0f);
            path.lineTo(8.0f, 11.0f);
            path.lineTo(6.0f, 19.0f);
            path.lineTo(16.0f, 7.0f);
            path.lineTo(9.0f, 7.0f);
            path.close();
        }

        void showDischarging(boolean enabled) {
            if (this.active == enabled) {
                return;
            }
            this.active = enabled;
            String str = "放电中";
            setText(enabled ? "放电中" : "按下放电");
            setBackground(enabled ? this.liveBackground : this.idleBackground);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (!enabled) {
                    str = "待机";
                }
                setStateDescription(str);
            }
        }

        void cancelGesture() {
            this.pointer = NONE;
            setPressed(false);
            MainActivity.this.cancelTrigger();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            canvas.save();
            canvas.translate(((getWidth() / 2.0f) - (getPaint().measureText(getText().toString()) / 2.0f)) - MainActivity.this.dp(13.0f), (getHeight() / 2.0f) - MainActivity.this.dp(9.5f));
            float f = getResources().getDisplayMetrics().density;
            canvas.scale(f, f);
            canvas.drawPath(this.icon, this.iconPaint);
            canvas.restore();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pointer = event.getPointerId(0);
                    setPressed(true);
                    startHolding();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    int index = event.findPointerIndex(pointer);
                    int slack = dp(14);
                    if (index >= 0 && (event.getX(index) < -slack
                            || event.getX(index) > getWidth() + slack
                            || event.getY(index) < -slack
                            || event.getY(index) > getHeight() + slack)) {
                        cancelGesture();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_POINTER_UP:
                    if (event.getPointerId(event.getActionIndex()) == pointer) {
                        pointer = NONE;
                        setPressed(false);
                        releaseTrigger();
                        touchClick = true;
                        performClick();
                        touchClick = false;
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelGesture();
                    return true;
                default:
                    return true;
            }
        }
    }
}
