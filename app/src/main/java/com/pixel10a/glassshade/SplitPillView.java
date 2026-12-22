package com.pixel10a.glassshade;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The iconic pink-magenta | cyan-blue glossy glass capsule pill from the center of the photo.
 * Acts as a dual split toggle: left half triggers one action (default: Flashlight),
 * right half triggers another action (default: Bluetooth).
 */
public class SplitPillView extends LinearLayout {
    private final PillCanvasView pillCanvas;
    private final LinearLayout labelsRow;
    private final TextView leftLabel;
    private final TextView rightLabel;
    private boolean leftActive;
    private boolean rightActive;
    private boolean darkMode;
    private Runnable onLeftTap;
    private Runnable onRightTap;
    private Runnable onLongTap;

    public SplitPillView(Context context, int widthPx, int heightPx) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setClipChildren(false);
        setClipToPadding(false);

        pillCanvas = new PillCanvasView(context);
        LayoutParams pp = new LayoutParams(widthPx, heightPx);
        addView(pillCanvas, pp);

        labelsRow = new LinearLayout(context);
        labelsRow.setOrientation(HORIZONTAL);
        labelsRow.setGravity(Gravity.CENTER);
        leftLabel = new TextView(context);
        leftLabel.setText("Torch");
        leftLabel.setTextSize(10.5f);
        leftLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        leftLabel.setGravity(Gravity.CENTER);

        TextView dot = new TextView(context);
        dot.setText(" • ");
        dot.setTextSize(10f);
        dot.setTextColor(0x888A94A8);

        rightLabel = new TextView(context);
        rightLabel.setText("BT");
        rightLabel.setTextSize(10.5f);
        rightLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        rightLabel.setGravity(Gravity.CENTER);

        labelsRow.addView(leftLabel);
        labelsRow.addView(dot);
        labelsRow.addView(rightLabel);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(context, 4);
        addView(labelsRow, lp);

        applyTheme(false);

        pillCanvas.setOnTouchListener((v, e) -> {
            boolean isLeft = e.getX() < v.getWidth() / 2f;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setPivotX(isLeft ? v.getWidth() * 0.75f : v.getWidth() * 0.25f);
                    v.setPivotY(v.getHeight() / 2f);
                    v.animate().scaleX(0.92f).scaleY(0.90f)
                            .setDuration(90)
                            .setInterpolator(new DecelerateInterpolator())
                            .start();
                    return true;
                case MotionEvent.ACTION_UP:
                    v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(260)
                            .setInterpolator(new OvershootInterpolator(2.3f))
                            .start();
                    long dur = e.getEventTime() - e.getDownTime();
                    if (Prefs.isHapticsEnabled(context)) {
                        v.performHapticFeedback(dur > 450
                                ? HapticFeedbackConstants.LONG_PRESS
                                : HapticFeedbackConstants.CLOCK_TICK);
                    }
                    if (dur > 450 && onLongTap != null) {
                        onLongTap.run();
                    } else if (isLeft && onLeftTap != null) {
                        onLeftTap.run();
                    } else if (!isLeft && onRightTap != null) {
                        onRightTap.run();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(200)
                            .setInterpolator(new OvershootInterpolator(2.0f))
                            .start();
                    return true;
            }
            return false;
        });
    }

    public void setCallbacks(Runnable leftTap, Runnable rightTap, Runnable longTap) {
        this.onLeftTap = leftTap;
        this.onRightTap = rightTap;
        this.onLongTap = longTap;
    }

    public void setLabels(String left, String right) {
        leftLabel.setText(left);
        rightLabel.setText(right);
    }

    public void setShowLabels(boolean show) {
        labelsRow.setVisibility(show ? VISIBLE : GONE);
    }

    public void setStates(boolean left, boolean right) {
        this.leftActive = left;
        this.rightActive = right;
        pillCanvas.setStates(left, right);
        updateLabelColors();
    }

    public void applyTheme(boolean dark) {
        this.darkMode = dark;
        pillCanvas.setDark(dark);
        updateLabelColors();
    }

    private void updateLabelColors() {
        int pinkActive = darkMode ? 0xFFFF6CA8 : 0xFFC91868;
        int blueActive = darkMode ? 0xFF56C9FF : 0xFF0077C2;
        int idle = darkMode ? 0xCCDFE5F2 : 0xCC2C3548;
        leftLabel.setTextColor(leftActive ? pinkActive : idle);
        rightLabel.setTextColor(rightActive ? blueActive : idle);
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    private static class PillCanvasView extends View {
        private final Drawable pillDrawable;
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF pillRect = new RectF();
        private boolean leftOn, rightOn, dark;

        PillCanvasView(Context c) {
            super(c);
            pillDrawable = c.getDrawable(R.drawable.ic_glass_pill);
            rimPaint.setStyle(Paint.Style.STROKE);
            setLayerType(LAYER_TYPE_HARDWARE, null);
        }

        void setStates(boolean l, boolean r) {
            this.leftOn = l;
            this.rightOn = r;
            invalidate();
        }

        void setDark(boolean d) {
            this.dark = d;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float padX = w * 0.05f;
            float padY = h * 0.09f;
            pillRect.set(padX, padY, w - padX, h - padY);
            float rad = pillRect.height() / 2f;

            // Left pink glow
            int pinkAlpha = leftOn ? (dark ? 155 : 130) : (dark ? 65 : 44);
            glowPaint.setShader(new RadialGradient(
                    w * 0.30f, h * 0.58f, w * 0.34f,
                    new int[]{Color.argb(pinkAlpha, 232, 30, 128), Color.TRANSPARENT},
                    new float[]{0.2f, 1.0f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(w * 0.30f, h * 0.58f, w * 0.34f, glowPaint);

            // Right cyan-blue glow
            int blueAlpha = rightOn ? (dark ? 155 : 130) : (dark ? 65 : 44);
            glowPaint.setShader(new RadialGradient(
                    w * 0.70f, h * 0.58f, w * 0.34f,
                    new int[]{Color.argb(blueAlpha, 24, 155, 255), Color.TRANSPARENT},
                    new float[]{0.2f, 1.0f}, Shader.TileMode.CLAMP));
            canvas.drawCircle(w * 0.70f, h * 0.58f, w * 0.34f, glowPaint);

            // Draw the exact pink-blue glass capsule photo asset
            if (pillDrawable != null) {
                pillDrawable.setBounds(
                        Math.round(pillRect.left), Math.round(pillRect.top),
                        Math.round(pillRect.right), Math.round(pillRect.bottom));
                pillDrawable.setAlpha((leftOn || rightOn) ? 255 : 238);
                pillDrawable.draw(canvas);
            }

            // Crisp active side indicator arcs
            if (leftOn) {
                rimPaint.setStrokeWidth(Math.max(2.5f, h * 0.045f));
                rimPaint.setColor(0xDDF72585);
                canvas.save();
                canvas.clipRect(0, 0, w / 2f, h);
                canvas.drawRoundRect(pillRect, rad, rad, rimPaint);
                canvas.restore();
            }
            if (rightOn) {
                rimPaint.setStrokeWidth(Math.max(2.5f, h * 0.045f));
                rimPaint.setColor(0xDD00B4D8);
                canvas.save();
                canvas.clipRect(w / 2f, 0, w, h);
                canvas.drawRoundRect(pillRect, rad, rad, rimPaint);
                canvas.restore();
            }
        }
    }
}
