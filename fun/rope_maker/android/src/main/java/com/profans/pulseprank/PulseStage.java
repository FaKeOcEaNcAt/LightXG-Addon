package com.profans.pulseprank;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

final class PulseStage extends View {
    private static final int AMBER = -15769;
    private static final int CYAN = 0xff80eaff;
    private final RectF artwork;
    private Shader backdrop;
    private final Path bolt;
    private final Path branch;
    private final Path clip;
    private final float density;
    private boolean discharging;
    private final RectF frame;
    private int frequency;
    private final Bitmap gadget;
    private final Paint paint;
    private final Random random;
    private final RectF scope;
    private final RectF shiftedArtwork;
    private long startedAt;
    private int strength;
    private final Path wave;

    PulseStage(Context context) {
        super(context);
        this.paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        this.clip = new Path();
        this.wave = new Path();
        this.bolt = new Path();
        this.branch = new Path();
        this.frame = new RectF();
        this.artwork = new RectF();
        this.shiftedArtwork = new RectF();
        this.scope = new RectF();
        this.random = new Random();
        this.density = getResources().getDisplayMetrics().density;
        this.gadget = BitmapFactory.decodeResource(getResources(), R.drawable.pulse_gadget);
    }

    void setTuning(int strength, int frequency) {
        this.strength = strength;
        this.frequency = frequency;
        invalidate();
    }

    void setDischarging(boolean enabled) {
        if (this.discharging == enabled) {
            return;
        }
        this.discharging = enabled;
        if (enabled) {
            this.startedAt = SystemClock.uptimeMillis();
        }
        invalidate();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (width == 0 || height == 0) {
            return;
        }
        float widthPx = width;
        float heightPx = height;
        this.frame.set(px(0.5f), px(0.5f), widthPx - px(0.5f), heightPx - px(0.5f));
        this.clip.rewind();
        this.clip.addRoundRect(this.frame, px(24.0f), px(24.0f), Path.Direction.CW);
        this.backdrop = new RadialGradient(widthPx * 0.47f, heightPx * 0.46f, Math.max(width, height) * 0.67f, new int[]{0xff364860, 0xff192332, 0xff111822}, new float[]{0.0f, 0.68f, 1.0f}, Shader.TileMode.CLAMP);
        float aspect = this.gadget.getWidth() / (float) this.gadget.getHeight();
        float artHeight = Math.min((widthPx - px(38.0f)) / aspect, heightPx - px(60.0f));
        if (artHeight <= 0.0f) {
            this.artwork.setEmpty();
        } else {
            float artWidth = aspect * artHeight;
            float left = (widthPx - artWidth) / 2.0f;
            float top = px(19.0f);
            this.artwork.set(left, top, artWidth + left, artHeight + top);
        }
        this.scope.set(px(16.0f), heightPx - px(39.0f), widthPx - px(16.0f), heightPx - px(13.0f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (this.backdrop == null || this.artwork.isEmpty()) {
            return;
        }
        long elapsed = this.discharging ? SystemClock.uptimeMillis() - this.startedAt : 0L;
        float seconds = elapsed / 1000.0f;
        float pulse = this.discharging ? (((float) Math.sin(this.frequency * seconds * Math.PI * 2.0d)) * 0.5f) + 0.5f : 0.0f;
        canvas.save();
        canvas.clipPath(this.clip);
        solid(-1);
        this.paint.setShader(this.backdrop);
        canvas.drawRect(this.frame, this.paint);
        this.paint.setShader(null);
        drawGrid(canvas);
        drawGadget(canvas, seconds, pulse);
        if (this.discharging) {
            drawElectricity(canvas, elapsed, pulse);
        }
        drawStatus(canvas);
        drawScope(canvas, seconds);
        canvas.restore();
        solid(-13088935);
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setStrokeWidth(px(1.0f));
        canvas.drawRoundRect(this.frame, px(24.0f), px(24.0f), this.paint);
        if (this.discharging) {
            postInvalidateOnAnimation();
        }
    }

    private void drawGrid(Canvas canvas) {
        solid(793996425);
        float spacing = px(21.0f);
        float y = px(9.0f);
        while (y < getHeight()) {
            for (float x = px(9.0f); x < getWidth(); x += spacing) {
                canvas.drawCircle(x, y, px(1.0f), this.paint);
            }
            y += spacing;
        }
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setStrokeWidth(px(1.0f));
        this.paint.setColor(1381004958);
        float centerX = getWidth() / 2.0f;
        float centerY = (getHeight() / 2.0f) - px(1.0f);
        float radius = this.artwork.height() * 0.39f;
        canvas.drawCircle(centerX, centerY, radius, this.paint);
        this.paint.setColor(894465694);
        canvas.drawCircle(centerX, centerY, px(11.0f) + radius, this.paint);
        float top = centerY - radius;
        canvas.drawLine(centerX, top - px(15.0f), centerX, top + px(1.0f), this.paint);
        float left = centerX - radius;
        canvas.drawLine(left - px(15.0f), centerY, left + px(1.0f), centerY, this.paint);
        float right = centerX + radius;
        canvas.drawLine(right + px(15.0f), centerY, right - px(1.0f), centerY, this.paint);
    }

    private void drawGadget(Canvas canvas, float seconds, float pulse) {
        this.shiftedArtwork.set(this.artwork);
        if (this.discharging) {
            float movement = px((this.strength / 43.0f) + 0.8f);
            this.shiftedArtwork.offset(((float) Math.sin(85.0f * seconds)) * movement, movement * ((float) Math.cos(seconds * 74.0f)));
            solid(-11625518);
            this.paint.setAlpha(Math.round(pulse * 20.0f) + 20);
            canvas.drawCircle(this.artwork.centerX(), this.artwork.centerY(), this.artwork.height() * 0.27f, this.paint);
        }
        solid(-1);
        canvas.drawBitmap(this.gadget, (Rect) null, this.shiftedArtwork, this.paint);
    }

    private void drawStatus(Canvas canvas) {
        float left = px(16.0f);
        float top = px(15.0f);
        float badgeWidth = px(this.discharging ? 74 : 60);
        solid(this.discharging ? 0xff513921 : 0xff202d3c);
        canvas.drawRoundRect(left, top, left + badgeWidth, top + px(24.0f), px(12.0f), px(12.0f), this.paint);
        this.paint.setColor(this.discharging ? AMBER : 0xffa6bfda);
        canvas.drawCircle(px(12.0f) + left, px(12.0f) + top, px(2.8f), this.paint);
        this.paint.setTypeface(Typeface.create("sans-serif-medium", 0));
        this.paint.setTextSize(px(11.0f));
        this.paint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(this.discharging ? "放电中" : "待机", left + px(21.0f), top + px(16.0f), this.paint);
    }

    private void drawScope(Canvas canvas, float seconds) {
        solid(-15920097);
        canvas.drawRoundRect(this.scope, px(8.0f), px(8.0f), this.paint);
        solid(-13086356);
        this.paint.setStrokeWidth(px(1.0f));
        float baseline = this.scope.centerY();
        canvas.drawLine(this.scope.left + px(8.0f), baseline, this.scope.right - px(8.0f), baseline, this.paint);
        this.wave.rewind();
        float left = this.scope.left + px(9.0f);
        float right = this.scope.right - px(9.0f);
        float level = px(this.discharging ? (this.strength * 0.04f) + 4.5f : 2.6f);
        for (int i = 0; i <= 110; i++) {
            float fraction = i / 110.0f;
            int rate = this.frequency;
            double phase = (fraction * ((rate / 2.0f) + 2.0d)) - (rate * seconds);
            float y = ((float) (level * Math.pow(Math.max(0.0d, Math.sin(2.0d * phase * Math.PI)), 3.0d) * Math.sin(phase * 11.0d * Math.PI))) + baseline;
            float x = ((right - left) * fraction) + left;
            if (i == 0) {
                this.wave.moveTo(x, y);
            } else {
                this.wave.lineTo(x, y);
            }
        }
        drawStroke(canvas, this.wave, this.discharging ? AMBER : 0xff7896bc, px(1.25f));
    }

    private void drawElectricity(Canvas canvas, long elapsed, float pulse) {
        float left = this.shiftedArtwork.left + (this.shiftedArtwork.width() * 0.251f);
        float right = this.shiftedArtwork.left + (this.shiftedArtwork.width() * 0.749f);
        float tipY = this.shiftedArtwork.top + (this.shiftedArtwork.height() * 0.049f);
        this.random.setSeed((elapsed / 41) + 8319);
        this.bolt.rewind();
        this.bolt.moveTo(left, tipY);
        float spread = px((this.strength * 0.075f) + 5.0f);
        float branchX = left;
        float branchY = tipY;
        for (int i = 1; i < 9; i++) {
            float fraction = i / 9.0f;
            float bend = (float) Math.sin(fraction * Math.PI);
            float x = ((right - left) * fraction) + left + ((this.random.nextFloat() - 0.5f) * spread * 0.25f);
            float y = (tipY - ((bend * spread) * 0.78f)) + ((this.random.nextFloat() - 0.5f) * spread * 0.78f);
            this.bolt.lineTo(x, y);
            if (i == 4) {
                branchY = y;
                branchX = x;
            }
        }
        this.bolt.lineTo(right, tipY);
        drawStroke(canvas, this.bolt, 0x403664ff, px(10.0f));
        drawStroke(canvas, this.bolt, 0xb341a8ff, px((pulse * 1.7f) + 4.6f));
        drawStroke(canvas, this.bolt, 0xffe5ffff, px((0.65f * pulse) + 1.55f));
        this.branch.rewind();
        this.branch.moveTo(branchX, branchY);
        this.branch.lineTo((0.63f * spread) + branchX, (0.29f * spread) + branchY);
        this.branch.lineTo((0.95f * spread) + branchX, (0.8f * spread) + branchY);
        this.branch.lineTo(branchX + (1.34f * spread), branchY + (0.9f * spread));
        drawStroke(canvas, this.branch, CYAN, px(1.05f));
        int particles = (this.strength / 14) + 8;
        for (int particle = 0; particle < particles; particle++) {
            float age = ((elapsed + (particle * 27)) % 280) / 280.0f;
            double direction = ((particle * 0.27d) + 0.05d) * Math.PI;
            float origin = particle % 2 == 0 ? left : right;
            float distance = px(5) + (2 * spread + px(12)) * age;
            solid(particle % 3 == 0 ? AMBER : CYAN);
            this.paint.setAlpha(200 - Math.round(180.0f * age));
            canvas.drawCircle(origin + (((float) Math.cos(direction)) * distance), (((float) Math.sin(direction)) * distance) + tipY, px(1.7f - age), this.paint);
        }
    }

    private void drawStroke(Canvas canvas, Path path, int color, float thickness) {
        this.paint.setColor(color);
        this.paint.setStyle(Paint.Style.STROKE);
        this.paint.setStrokeWidth(thickness);
        this.paint.setStrokeCap(Paint.Cap.ROUND);
        this.paint.setStrokeJoin(Paint.Join.ROUND);
        canvas.drawPath(path, this.paint);
    }

    private void solid(int color) {
        this.paint.setStyle(Paint.Style.FILL);
        this.paint.setColor(color);
    }

    private float px(float dp) {
        return dp * this.density;
    }
}
