package com.pixel10a.glassshade;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Custom 3D liquid-glass bubble tile view tuned for 120Hz smooth spring animations.
 * Renders the exact glass sphere drawable over a soft refractive tinted drop shadow
 * and an optional active-state luminous rim halo.
 */
public class GlassBubbleView extends LinearLayout {
    private final BubbleDrawableView iconHolder;
    private final TextView labelView;
    private final TextView stateView;
    private final int accentColor;
    private boolean isActive;
    private boolean showLabels = true;
    private boolean darkMode = false;
    private Runnable onTap;
    private Runnable onLongTap;

    public GlassBubbleView(Context context, int drawableRes, String label, int accentColor, int diameterPx) {
        super(context);
        this.accentColor = accentColor;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setClipChildren(false);
        setClipToPadding(false);

        int padH = dp(context, 4);
        int padV = dp(context, 2);
        setPadding(padH, padV, padH, padV);

        iconHolder = new BubbleDrawableView(context, drawableRes, accentColor);
        LayoutParams ip = new LayoutParams(diameterPx, diameterPx);
        addView(iconHolder, ip);

        labelView = new TextView(context);
        labelView.setText(label);
        labelView.setTextSize(11.5f);
        labelView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        labelView.setGravity(Gravity.CENTER);
        labelView.setSingleLine(true);
        labelView.setEllipsize(TextUtils.TruncateAt.END);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(context, 4);
        addView(labelView, lp);

        stateView = new TextView(context);
        stateView.setTextSize(9.5f);
        stateView.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        stateView.setGravity(Gravity.CENTER);
        stateView.setSingleLine(true);
        stateView.setEllipsize(TextUtils.TruncateAt.END);
        stateView.setVisibility(GONE);
        LayoutParams sp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        addView(stateView, sp);

        applyTheme(false);
        setClickable(true);
        setFocusable(true);

        setOnClickListener(v -> {
            if (Prefs.isHapticsEnabled(context)) {
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            }
            if (onTap != null) onTap.run();
        });
        setOnLongClickListener(v -> {
            if (Prefs.isHapticsEnabled(context)) {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            }
            if (onLongTap != null) {
                onLongTap.run();
                return true;
            }
            return false;
        });

        setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    iconHolder.animate().scaleX(0.89f).scaleY(0.89f)
                            .setDuration(90)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    iconHolder.animate().scaleX(1f).scaleY(1f)
                            .setDuration(260)
                            .setInterpolator(new OvershootInterpolator(2.4f))
                            .start();
                    break;
            }
            return false;
        });
    }

    public void setCallbacks(Runnable tap, Runnable longTap) {
        this.onTap = tap;
        this.onLongTap = longTap;
    }

    public void setLabel(String text) {
        labelView.setText(text);
    }

    public void setStateText(String text) {
        if (text == null || text.isEmpty() || !showLabels) {
            stateView.setVisibility(GONE);
        } else {
            stateView.setText(text);
            stateView.setVisibility(VISIBLE);
        }
    }

    public void setShowLabels(boolean show) {
        this.showLabels = show;
        labelView.setVisibility(show ? VISIBLE : GONE);
        if (!show) {
            stateView.setVisibility(GONE);
        } else if (stateView.getText() != null && stateView.getText().length() > 0) {
            stateView.setVisibility(VISIBLE);
        }
    }

    public void setActive(boolean active) {
        if (this.isActive != active) {
            this.isActive = active;
            iconHolder.setActive(active);
            updateLabelColors();
        }
    }

    public void pulse() {
        iconHolder.animate().scaleX(1.10f).scaleY(1.10f).setDuration(120)
                .withEndAction(() -> iconHolder.animate().scaleX(1f).scaleY(1f)
                        .setDuration(240)
                        .setInterpolator(new OvershootInterpolator(2.0f)).start())
                .start();
    }

    public void applyTheme(boolean dark) {
        this.darkMode = dark;
        iconHolder.setDarkMode(dark);
        updateLabelColors();
    }

    private void updateLabelColors() {
        if (darkMode) {
            labelView.setTextColor(isActive ? 0xFFFFFFFF : 0xCCDFE5F2);
            stateView.setTextColor(isActive ? lighten(accentColor, 0.35f) : 0x88A9B4C9);
        } else {
            labelView.setTextColor(isActive ? 0xFF1A2130 : 0xCC2C3548);
            stateView.setTextColor(isActive ? darken(accentColor, 0.16f) : 0x995B667A);
        }
    }

    private static int lighten(int c, float f) {
        int r = Math.min(255, (int) (Color.red(c) + (255 - Color.red(c)) * f));
        int g = Math.min(255, (int) (Color.green(c) + (255 - Color.green(c)) * f));
        int b = Math.min(255, (int) (Color.blue(c) + (255 - Color.blue(c)) * f));
        return Color.rgb(r, g, b);
    }

    private static int darken(int c, float f) {
        int r = Math.max(0, (int) (Color.red(c) * (1f - f)));
        int g = Math.max(0, (int) (Color.green(c) * (1f - f)));
        int b = Math.max(0, (int) (Color.blue(c) * (1f - f)));
        return Color.rgb(r, g, b);
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Inner view that draws the soft colored drop-shadow / active halo and the PNG bubble. */
    private static class BubbleDrawableView extends View {
        private final Drawable drawable;
        private final int accent;
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean active;
        private boolean dark;

        BubbleDrawableView(Context c, int resId, int accent) {
            super(c);
            this.drawable = c.getDrawable(resId);
            this.accent = accent;
            haloPaint.setStyle(Paint.Style.STROKE);
            setLayerType(LAYER_TYPE_HARDWARE, null);
        }

        void setActive(boolean a) {
            this.active = a;
            invalidate();
        }

        void setDarkMode(boolean d) {
            this.dark = d;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float cx = w / 2f;
            float cy = h / 2f;
            float pad = w * 0.08f;
            float r = (w - 2 * pad) / 2f;

            // 1. Soft realistic diffused contact shadow (shifted down-right matching studio photo!)
            float sx = cx + w * 0.03f;
            float sy = cy + h * 0.07f;
            int shAlpha = active ? (dark ? 118 : 96) : (dark ? 88 : 54);
            int shColor = active
                    ? Color.argb(shAlpha, Color.red(accent), Color.green(accent), Color.blue(accent))
                    : Color.argb(shAlpha, dark ? 0 : 96, dark ? 0 : 108, dark ? 0 : 132);
            shadowPaint.setShader(new RadialGradient(
                    sx, sy, r * 1.12f,
                    new int[]{shColor, Color.TRANSPARENT},
                    new float[]{0.30f, 1.0f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(sx, sy, r * 1.12f, shadowPaint);

            // 2. Active luminous refractive rim ring
            if (active) {
                haloPaint.setStrokeWidth(Math.max(2f, w * 0.030f));
                haloPaint.setColor(Color.argb(dark ? 185 : 155,
                        Color.red(accent), Color.green(accent), Color.blue(accent)));
                canvas.drawCircle(cx, cy, r * 1.04f, haloPaint);
            }

            // 3. Draw the exact 3D glossy bubble PNG
            if (drawable != null) {
                int l = Math.round(pad);
                int t = Math.round(pad);
                int ri = Math.round(w - pad);
                int b = Math.round(h - pad);
                drawable.setBounds(l, t, ri, b);
                drawable.setAlpha(active ? 255 : 228);
                drawable.draw(canvas);
            }
        }
    }
}
