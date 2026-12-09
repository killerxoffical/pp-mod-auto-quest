package com.pp.gossiphub;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ImageSpan;

/**
 * Resolution-independent Canvas vector icon factory replacing emoji glyphs
 * uniformly across both OverlayService and MainActivity.
 */
public final class VectorIcons {
    public static final int ICON_TELEGRAM = 0;
    public static final int ICON_GIFT     = 1;
    public static final int ICON_BOLT     = 2;
    public static final int ICON_COIN     = 3;
    public static final int ICON_GEM      = 4;
    public static final int ICON_LEVEL    = 5;
    public static final int ICON_LOCK     = 6;
    public static final int ICON_UNLOCK   = 7;
    public static final int ICON_AI_PLAY  = 8;
    public static final int ICON_SPEED    = 9;
    public static final int ICON_ROCKET   = 10;
    public static final int ICON_CAR      = 11;
    public static final int ICON_FUEL     = 12;
    public static final int ICON_INFO     = 13;
    public static final int ICON_REFRESH  = 14;
    public static final int ICON_MINIMIZE = 15;
    public static final int ICON_SHIELD   = 16;
    public static final int ICON_CHECK    = 17;
    public static final int ICON_WARN     = 18;
    public static final int ICON_KEY      = 19;
    public static final int ICON_CROWN    = 20;
    public static final int ICON_SAVE     = 21;
    public static final int ICON_RESTORE  = 22;
    public static final int ICON_GLOBE    = 23;
    public static final int ICON_GEAR     = 24;
    public static final int ICON_CLOSE    = 25;
    public static final int ICON_EYE      = 26;
    public static final int ICON_COPY     = 27;
    public static final int ICON_PHONE    = 28;
    public static final int ICON_CALENDAR = 29;
    public static final int ICON_INFINITY = 30;
    public static final int ICON_SPARKLE  = 31;
    public static final int ICON_LOGOUT   = 32;
    public static final int ICON_SEARCH   = 33;
    public static final int ICON_SPINNER  = 34;
    public static final int ICON_POWER    = 35;

    private VectorIcons() {}

    public static Drawable make(int kind, int color) {
        return new IconDrawable(kind, color);
    }

    public static Drawable makeBounded(Context ctx, int kind, int color, int sizeDp) {
        int px = Math.round(sizeDp * ctx.getResources().getDisplayMetrics().density);
        Drawable d = new IconDrawable(kind, color);
        d.setBounds(0, 0, px, px);
        return d;
    }

    public static CharSequence spanLabel(Context ctx, int kind, int color, int sizeDp, String text) {
        Drawable d = makeBounded(ctx, kind, color, sizeDp);
        SpannableStringBuilder sb = new SpannableStringBuilder(com.pp.gossiphub.Guard.d(new byte[]{-24,-57}, 200) + (text == null ? "" : text));
        ImageSpan span = new ImageSpan(d) {
            @Override
            public void draw(Canvas canvas, CharSequence txt, int start, int end,
                             float x, int top, int y, int bottom, Paint paint) {
                Drawable dr = getDrawable();
                canvas.save();
                Paint.FontMetricsInt fm = paint.getFontMetricsInt();
                int centerY = y + (fm.ascent + fm.descent) / 2;
                int transY = centerY - dr.getBounds().height() / 2;
                canvas.translate(x, transY);
                dr.draw(canvas);
                canvas.restore();
            }
        };
        sb.setSpan(span, 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    private static final class IconDrawable extends Drawable {
        private final int kind;
        private final int color;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint accent = new Paint(Paint.ANTI_ALIAS_FLAG);

        IconDrawable(int kind, int color) {
            this.kind = kind;
            this.color = color;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setColor(color);
            accent.setStyle(Paint.Style.FILL);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            float w = b.width();
            float h = b.height();
            if (w <= 0 || h <= 0) return;
            float cx = b.left + w * 0.5f;
            float cy = b.top + h * 0.5f;
            float s = Math.min(w, h);
            float sw = Math.max(1.5f, s * 0.095f);
            stroke.setStrokeWidth(sw);

            switch (kind) {
                case ICON_TELEGRAM: {
                    float r = s * 0.47f;
                    accent.setColor(0xFF229ED9);
                    canvas.drawCircle(cx, cy, r, accent);
                    stroke.setColor(0xFFFFFFFF);
                    stroke.setStrokeWidth(Math.max(1f, r * 0.10f));
                    canvas.drawCircle(cx, cy, r, stroke);
                    accent.setColor(0xFFFFFFFF);
                    Path plane = new Path();
                    plane.moveTo(cx + r * 0.45f, cy - r * 0.34f);
                    plane.lineTo(cx - r * 0.54f, cy + r * 0.04f);
                    plane.lineTo(cx - r * 0.16f, cy + r * 0.17f);
                    plane.lineTo(cx + r * 0.30f, cy - r * 0.21f);
                    plane.lineTo(cx - r * 0.04f, cy + r * 0.21f);
                    plane.lineTo(cx + r * 0.23f, cy + r * 0.42f);
                    plane.close();
                    canvas.drawPath(plane, accent);
                    accent.setColor(0xFFC8E6FA);
                    Path fold = new Path();
                    fold.moveTo(cx - r * 0.16f, cy + r * 0.17f);
                    fold.lineTo(cx - r * 0.08f, cy + r * 0.41f);
                    fold.lineTo(cx + r * 0.06f, cy + r * 0.27f);
                    fold.lineTo(cx - r * 0.04f, cy + r * 0.21f);
                    fold.close();
                    canvas.drawPath(fold, accent);
                    break;
                }
                case ICON_GIFT: {
                    float top = b.top + (h - s) * 0.5f;
                    float bw = s * 0.68f;
                    accent.setColor(0xFF6D28D9);
                    canvas.drawRoundRect(new RectF(cx - bw * 0.5f, top + s * 0.42f, cx + bw * 0.5f, top + s * 0.90f), s * 0.08f, s * 0.08f, accent);
                    accent.setColor(0xFF5B21B6);
                    canvas.drawRoundRect(new RectF(cx, top + s * 0.42f, cx + bw * 0.5f, top + s * 0.90f), s * 0.06f, s * 0.06f, accent);
                    float lw = s * 0.78f;
                    accent.setColor(0xFF8B5CF6);
                    canvas.drawRoundRect(new RectF(cx - lw * 0.5f, top + s * 0.27f, cx + lw * 0.5f, top + s * 0.44f), s * 0.06f, s * 0.06f, accent);
                    accent.setColor(0xFFFBBF24);
                    float rw = s * 0.14f;
                    canvas.drawRect(new RectF(cx - rw * 0.5f, top + s * 0.27f, cx + rw * 0.5f, top + s * 0.90f), accent);
                    canvas.drawRect(new RectF(cx - lw * 0.5f, top + s * 0.33f, cx + lw * 0.5f, top + s * 0.39f), accent);
                    stroke.setColor(0xFFF59E0B);
                    stroke.setStrokeWidth(Math.max(1.8f, s * 0.085f));
                    Path lb = new Path();
                    lb.moveTo(cx, top + s * 0.28f);
                    lb.cubicTo(cx - s * 0.22f, top + s * 0.06f, cx - s * 0.30f, top + s * 0.27f, cx - s * 0.02f, top + s * 0.28f);
                    canvas.drawPath(lb, stroke);
                    Path rb = new Path();
                    rb.moveTo(cx, top + s * 0.28f);
                    rb.cubicTo(cx + s * 0.22f, top + s * 0.06f, cx + s * 0.30f, top + s * 0.27f, cx + s * 0.02f, top + s * 0.28f);
                    canvas.drawPath(rb, stroke);
                    break;
                }
                case ICON_BOLT: {
                    Path p = new Path();
                    p.moveTo(cx + s * 0.08f, cy - s * 0.42f);
                    p.lineTo(cx - s * 0.30f, cy + s * 0.04f);
                    p.lineTo(cx - s * 0.02f, cy + s * 0.04f);
                    p.lineTo(cx - s * 0.10f, cy + s * 0.42f);
                    p.lineTo(cx + s * 0.30f, cy - s * 0.05f);
                    p.lineTo(cx + s * 0.02f, cy - s * 0.05f);
                    p.close();
                    canvas.drawPath(p, fill);
                    break;
                }
                case ICON_COIN: {
                    float r = s * 0.40f;
                    canvas.drawCircle(cx, cy, r, fill);
                    accent.setColor(0xFFFDE68A);
                    Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
                    rim.setStyle(Paint.Style.STROKE);
                    rim.setColor(0xFFFFFFFF);
                    rim.setStrokeWidth(Math.max(1.1f, s * 0.065f));
                    canvas.drawCircle(cx, cy, r * 0.68f, rim);
                    canvas.drawRect(cx - s * 0.038f, cy - r * 0.38f, cx + s * 0.038f, cy + r * 0.38f, accent);
                    break;
                }
                case ICON_GEM: {
                    Path p = new Path();
                    p.moveTo(cx - s * 0.24f, cy - s * 0.34f);
                    p.lineTo(cx + s * 0.24f, cy - s * 0.34f);
                    p.lineTo(cx + s * 0.42f, cy - s * 0.08f);
                    p.lineTo(cx, cy + s * 0.40f);
                    p.lineTo(cx - s * 0.42f, cy - s * 0.08f);
                    p.close();
                    canvas.drawPath(p, fill);
                    stroke.setColor(0x88FFFFFF);
                    stroke.setStrokeWidth(Math.max(1f, s * 0.055f));
                    canvas.drawLine(cx - s * 0.40f, cy - s * 0.08f, cx + s * 0.40f, cy - s * 0.08f, stroke);
                    canvas.drawLine(cx - s * 0.14f, cy - s * 0.08f, cx, cy + s * 0.38f, stroke);
                    canvas.drawLine(cx + s * 0.14f, cy - s * 0.08f, cx, cy + s * 0.38f, stroke);
                    break;
                }
                case ICON_LEVEL: {
                    Path p = new Path();
                    p.moveTo(cx, cy - s * 0.40f);
                    p.lineTo(cx + s * 0.34f, cy - s * 0.04f);
                    p.lineTo(cx + s * 0.13f, cy - s * 0.04f);
                    p.lineTo(cx + s * 0.13f, cy + s * 0.38f);
                    p.lineTo(cx - s * 0.13f, cy + s * 0.38f);
                    p.lineTo(cx - s * 0.13f, cy - s * 0.04f);
                    p.lineTo(cx - s * 0.34f, cy - s * 0.04f);
                    p.close();
                    canvas.drawPath(p, fill);
                    break;
                }
                case ICON_LOCK: {
                    RectF arch = new RectF(cx - s * 0.20f, cy - s * 0.40f, cx + s * 0.20f, cy + s * 0.02f);
                    canvas.drawArc(arch, 180f, 180f, false, stroke);
                    canvas.drawLine(cx - s * 0.20f, cy - s * 0.19f, cx - s * 0.20f, cy - s * 0.02f, stroke);
                    canvas.drawLine(cx + s * 0.20f, cy - s * 0.19f, cx + s * 0.20f, cy - s * 0.02f, stroke);
                    canvas.drawRoundRect(new RectF(cx - s * 0.30f, cy - s * 0.04f, cx + s * 0.30f, cy + s * 0.38f), s * 0.08f, s * 0.08f, fill);
                    break;
                }
                case ICON_UNLOCK: {
                    RectF arch = new RectF(cx - s * 0.20f, cy - s * 0.42f, cx + s * 0.20f, cy);
                    canvas.drawArc(arch, 180f, 155f, false, stroke);
                    canvas.drawLine(cx - s * 0.20f, cy - s * 0.21f, cx - s * 0.20f, cy - s * 0.02f, stroke);
                    canvas.drawRoundRect(new RectF(cx - s * 0.30f, cy - s * 0.02f, cx + s * 0.30f, cy + s * 0.38f), s * 0.08f, s * 0.08f, fill);
                    break;
                }
                case ICON_AI_PLAY: {
                    canvas.drawCircle(cx, cy, s * 0.40f, stroke);
                    Path tri = new Path();
                    tri.moveTo(cx - s * 0.11f, cy - s * 0.19f);
                    tri.lineTo(cx + s * 0.22f, cy);
                    tri.lineTo(cx - s * 0.11f, cy + s * 0.19f);
                    tri.close();
                    canvas.drawPath(tri, fill);
                    break;
                }
                case ICON_SPEED: {
                    RectF arc = new RectF(cx - s * 0.38f, cy - s * 0.26f, cx + s * 0.38f, cy + s * 0.50f);
                    canvas.drawArc(arc, 190f, 160f, false, stroke);
                    canvas.drawLine(cx, cy + s * 0.18f, cx + s * 0.24f, cy - s * 0.10f, stroke);
                    canvas.drawCircle(cx, cy + s * 0.18f, s * 0.08f, fill);
                    break;
                }
                case ICON_ROCKET: {
                    Path rk = new Path();
                    rk.moveTo(cx, cy - s * 0.42f);
                    rk.lineTo(cx + s * 0.20f, cy + s * 0.10f);
                    rk.lineTo(cx + s * 0.32f, cy + s * 0.32f);
                    rk.lineTo(cx + s * 0.10f, cy + s * 0.22f);
                    rk.lineTo(cx - s * 0.10f, cy + s * 0.22f);
                    rk.lineTo(cx - s * 0.32f, cy + s * 0.32f);
                    rk.lineTo(cx - s * 0.20f, cy + s * 0.10f);
                    rk.close();
                    canvas.drawPath(rk, fill);
                    canvas.drawCircle(cx, cy + s * 0.33f, s * 0.08f, fill);
                    break;
                }
                case ICON_CAR: {
                    Path top = new Path();
                    top.moveTo(cx - s * 0.28f, cy - s * 0.02f);
                    top.lineTo(cx - s * 0.18f, cy - s * 0.24f);
                    top.lineTo(cx + s * 0.18f, cy - s * 0.24f);
                    top.lineTo(cx + s * 0.28f, cy - s * 0.02f);
                    top.close();
                    canvas.drawPath(top, stroke);
                    canvas.drawRoundRect(new RectF(cx - s * 0.38f, cy - s * 0.02f, cx + s * 0.38f, cy + s * 0.22f), s * 0.08f, s * 0.08f, fill);
                    canvas.drawCircle(cx - s * 0.22f, cy + s * 0.26f, s * 0.09f, fill);
                    canvas.drawCircle(cx + s * 0.22f, cy + s * 0.26f, s * 0.09f, fill);
                    break;
                }
                case ICON_FUEL: {
                    canvas.drawRoundRect(new RectF(cx - s * 0.30f, cy - s * 0.34f, cx + s * 0.14f, cy + s * 0.38f), s * 0.07f, s * 0.07f, fill);
                    Path hose = new Path();
                    hose.moveTo(cx + s * 0.14f, cy - s * 0.12f);
                    hose.lineTo(cx + s * 0.32f, cy - s * 0.12f);
                    hose.lineTo(cx + s * 0.32f, cy + s * 0.24f);
                    hose.lineTo(cx + s * 0.20f, cy + s * 0.24f);
                    canvas.drawPath(hose, stroke);
                    accent.setColor(0xFFFFFFFF);
                    canvas.drawRect(cx - s * 0.20f, cy - s * 0.22f, cx + s * 0.04f, cy - s * 0.04f, accent);
                    break;
                }
                case ICON_INFO: {
                    canvas.drawCircle(cx, cy, s * 0.40f, stroke);
                    canvas.drawCircle(cx, cy - s * 0.16f, s * 0.055f, fill);
                    canvas.drawLine(cx, cy - s * 0.02f, cx, cy + s * 0.22f, stroke);
                    break;
                }
                case ICON_REFRESH: {
                    RectF arc = new RectF(cx - s * 0.32f, cy - s * 0.32f, cx + s * 0.32f, cy + s * 0.32f);
                    canvas.drawArc(arc, 35f, 285f, false, stroke);
                    Path arr = new Path();
                    arr.moveTo(cx + s * 0.34f, cy - s * 0.22f);
                    arr.lineTo(cx + s * 0.34f, cy - s * 0.01f);
                    arr.lineTo(cx + s * 0.14f, cy - s * 0.07f);
                    arr.close();
                    canvas.drawPath(arr, fill);
                    break;
                }
                case ICON_MINIMIZE: {
                    stroke.setStrokeWidth(Math.max(2f, s * 0.13f));
                    Path ch = new Path();
                    ch.moveTo(cx - s * 0.28f, cy - s * 0.10f);
                    ch.lineTo(cx, cy + s * 0.18f);
                    ch.lineTo(cx + s * 0.28f, cy - s * 0.10f);
                    canvas.drawPath(ch, stroke);
                    break;
                }
                case ICON_SHIELD: {
                    Path sh = new Path();
                    sh.moveTo(cx, cy - s * 0.40f);
                    sh.lineTo(cx + s * 0.34f, cy - s * 0.26f);
                    sh.lineTo(cx + s * 0.30f, cy + s * 0.12f);
                    sh.lineTo(cx, cy + s * 0.42f);
                    sh.lineTo(cx - s * 0.30f, cy + s * 0.12f);
                    sh.lineTo(cx - s * 0.34f, cy - s * 0.26f);
                    sh.close();
                    canvas.drawPath(sh, stroke);
                    Path chk = new Path();
                    chk.moveTo(cx - s * 0.14f, cy + s * 0.02f);
                    chk.lineTo(cx - s * 0.02f, cy + s * 0.15f);
                    chk.lineTo(cx + s * 0.18f, cy - s * 0.10f);
                    canvas.drawPath(chk, stroke);
                    break;
                }
                case ICON_CHECK: {
                    canvas.drawCircle(cx, cy, s * 0.40f, fill);
                    Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    wp.setStyle(Paint.Style.STROKE);
                    wp.setStrokeCap(Paint.Cap.ROUND);
                    wp.setStrokeJoin(Paint.Join.ROUND);
                    wp.setColor(0xFFFFFFFF);
                    wp.setStrokeWidth(Math.max(1.5f, s * 0.11f));
                    Path chk = new Path();
                    chk.moveTo(cx - s * 0.18f, cy + s * 0.01f);
                    chk.lineTo(cx - s * 0.03f, cy + s * 0.16f);
                    chk.lineTo(cx + s * 0.21f, cy - s * 0.13f);
                    canvas.drawPath(chk, wp);
                    break;
                }
                case ICON_WARN: {
                    Path tr = new Path();
                    tr.moveTo(cx, cy - s * 0.38f);
                    tr.lineTo(cx + s * 0.38f, cy + s * 0.34f);
                    tr.lineTo(cx - s * 0.38f, cy + s * 0.34f);
                    tr.close();
                    canvas.drawPath(tr, fill);
                    Paint wp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    wp.setStyle(Paint.Style.STROKE);
                    wp.setStrokeCap(Paint.Cap.ROUND);
                    wp.setColor(0xFFFFFFFF);
                    wp.setStrokeWidth(Math.max(1.4f, s * 0.095f));
                    canvas.drawLine(cx, cy - s * 0.10f, cx, cy + s * 0.10f, wp);
                    accent.setColor(0xFFFFFFFF);
                    canvas.drawCircle(cx, cy + s * 0.22f, s * 0.048f, accent);
                    break;
                }
                case ICON_KEY: {
                    canvas.drawCircle(cx - s * 0.18f, cy, s * 0.18f, stroke);
                    canvas.drawLine(cx, cy, cx + s * 0.38f, cy, stroke);
                    canvas.drawLine(cx + s * 0.22f, cy, cx + s * 0.22f, cy + s * 0.16f, stroke);
                    canvas.drawLine(cx + s * 0.36f, cy, cx + s * 0.36f, cy + s * 0.16f, stroke);
                    break;
                }
                case ICON_CROWN: {
                    Path cr = new Path();
                    cr.moveTo(cx - s * 0.38f, cy + s * 0.26f);
                    cr.lineTo(cx - s * 0.38f, cy - s * 0.18f);
                    cr.lineTo(cx - s * 0.16f, cy + s * 0.04f);
                    cr.lineTo(cx, cy - s * 0.28f);
                    cr.lineTo(cx + s * 0.16f, cy + s * 0.04f);
                    cr.lineTo(cx + s * 0.38f, cy - s * 0.18f);
                    cr.lineTo(cx + s * 0.38f, cy + s * 0.26f);
                    cr.close();
                    canvas.drawPath(cr, fill);
                    break;
                }
                case ICON_SAVE: {
                    canvas.drawLine(cx, cy - s * 0.36f, cx, cy + s * 0.14f, stroke);
                    Path dArr = new Path();
                    dArr.moveTo(cx - s * 0.18f, cy - s * 0.02f);
                    dArr.lineTo(cx, cy + s * 0.16f);
                    dArr.lineTo(cx + s * 0.18f, cy - s * 0.02f);
                    canvas.drawPath(dArr, stroke);
                    Path tray = new Path();
                    tray.moveTo(cx - s * 0.34f, cy + s * 0.14f);
                    tray.lineTo(cx - s * 0.34f, cy + s * 0.34f);
                    tray.lineTo(cx + s * 0.34f, cy + s * 0.34f);
                    tray.lineTo(cx + s * 0.34f, cy + s * 0.14f);
                    canvas.drawPath(tray, stroke);
                    break;
                }
                case ICON_RESTORE: {
                    RectF arc = new RectF(cx - s * 0.30f, cy - s * 0.30f, cx + s * 0.30f, cy + s * 0.30f);
                    canvas.drawArc(arc, 145f, -275f, false, stroke);
                    Path arr = new Path();
                    arr.moveTo(cx - s * 0.34f, cy - s * 0.22f);
                    arr.lineTo(cx - s * 0.34f, cy);
                    arr.lineTo(cx - s * 0.14f, cy - s * 0.06f);
                    arr.close();
                    canvas.drawPath(arr, fill);
                    break;
                }
                case ICON_GLOBE: {
                    float r = s * 0.38f;
                    canvas.drawCircle(cx, cy, r, stroke);
                    canvas.drawOval(new RectF(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r), stroke);
                    canvas.drawLine(cx - r, cy, cx + r, cy, stroke);
                    break;
                }
                case ICON_GEAR: {
                    float out = s * 0.36f;
                    canvas.drawCircle(cx, cy, out * 0.64f, stroke);
                    canvas.drawCircle(cx, cy, s * 0.12f, stroke);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        canvas.drawLine(
                                cx + (float) (Math.cos(a) * out * 0.66f),
                                cy + (float) (Math.sin(a) * out * 0.66f),
                                cx + (float) (Math.cos(a) * out),
                                cy + (float) (Math.sin(a) * out), stroke);
                    }
                    break;
                }
                case ICON_CLOSE: {
                    canvas.drawLine(cx - s * 0.24f, cy - s * 0.24f, cx + s * 0.24f, cy + s * 0.24f, stroke);
                    canvas.drawLine(cx + s * 0.24f, cy - s * 0.24f, cx - s * 0.24f, cy + s * 0.24f, stroke);
                    break;
                }
                case ICON_EYE: {
                    Path eye = new Path();
                    eye.moveTo(cx - s * 0.40f, cy);
                    eye.quadTo(cx, cy - s * 0.32f, cx + s * 0.40f, cy);
                    eye.quadTo(cx, cy + s * 0.32f, cx - s * 0.40f, cy);
                    eye.close();
                    canvas.drawPath(eye, stroke);
                    canvas.drawCircle(cx, cy, s * 0.12f, fill);
                    break;
                }
                case ICON_COPY: {
                    canvas.drawRoundRect(new RectF(cx - s * 0.28f, cy - s * 0.20f, cx + s * 0.14f, cy + s * 0.34f), s * 0.06f, s * 0.06f, stroke);
                    canvas.drawRoundRect(new RectF(cx - s * 0.10f, cy - s * 0.34f, cx + s * 0.32f, cy + s * 0.20f), s * 0.06f, s * 0.06f, stroke);
                    break;
                }
                case ICON_PHONE: {
                    canvas.drawRoundRect(new RectF(cx - s * 0.24f, cy - s * 0.38f, cx + s * 0.24f, cy + s * 0.38f), s * 0.08f, s * 0.08f, stroke);
                    canvas.drawCircle(cx, cy + s * 0.24f, s * 0.045f, fill);
                    break;
                }
                case ICON_CALENDAR: {
                    canvas.drawRoundRect(new RectF(cx - s * 0.34f, cy - s * 0.26f, cx + s * 0.34f, cy + s * 0.36f), s * 0.07f, s * 0.07f, stroke);
                    canvas.drawLine(cx - s * 0.34f, cy - s * 0.06f, cx + s * 0.34f, cy - s * 0.06f, stroke);
                    canvas.drawLine(cx - s * 0.16f, cy - s * 0.36f, cx - s * 0.16f, cy - s * 0.18f, stroke);
                    canvas.drawLine(cx + s * 0.16f, cy - s * 0.36f, cx + s * 0.16f, cy - s * 0.18f, stroke);
                    break;
                }
                case ICON_INFINITY: {
                    canvas.drawCircle(cx - s * 0.19f, cy, s * 0.17f, stroke);
                    canvas.drawCircle(cx + s * 0.19f, cy, s * 0.17f, stroke);
                    break;
                }
                case ICON_SPARKLE: {
                    Path sp = new Path();
                    sp.moveTo(cx, cy - s * 0.42f);
                    sp.quadTo(cx + s * 0.06f, cy - s * 0.06f, cx + s * 0.42f, cy);
                    sp.quadTo(cx + s * 0.06f, cy + s * 0.06f, cx, cy + s * 0.42f);
                    sp.quadTo(cx - s * 0.06f, cy + s * 0.06f, cx - s * 0.42f, cy);
                    sp.quadTo(cx - s * 0.06f, cy - s * 0.06f, cx, cy - s * 0.42f);
                    sp.close();
                    canvas.drawPath(sp, fill);
                    break;
                }
                case ICON_LOGOUT: {
                    Path door = new Path();
                    door.moveTo(cx - s * 0.02f, cy - s * 0.34f);
                    door.lineTo(cx - s * 0.32f, cy - s * 0.34f);
                    door.lineTo(cx - s * 0.32f, cy + s * 0.34f);
                    door.lineTo(cx - s * 0.02f, cy + s * 0.34f);
                    canvas.drawPath(door, stroke);
                    canvas.drawLine(cx - s * 0.10f, cy, cx + s * 0.34f, cy, stroke);
                    Path arr = new Path();
                    arr.moveTo(cx + s * 0.18f, cy - s * 0.16f);
                    arr.lineTo(cx + s * 0.36f, cy);
                    arr.lineTo(cx + s * 0.18f, cy + s * 0.16f);
                    canvas.drawPath(arr, stroke);
                    break;
                }
                case ICON_SEARCH: {
                    float mr = s * 0.25f;
                    float mcx = cx - s * 0.08f;
                    float mcy = cy - s * 0.08f;
                    canvas.drawCircle(mcx, mcy, mr, stroke);
                    canvas.drawLine(mcx + mr * 0.72f, mcy + mr * 0.72f, cx + s * 0.36f, cy + s * 0.36f, stroke);
                    break;
                }
                case ICON_SPINNER: {
                    stroke.setStrokeWidth(Math.max(2f, s * 0.13f));
                    RectF ring = new RectF(cx - s * 0.36f, cy - s * 0.36f, cx + s * 0.36f, cy + s * 0.36f);
                    stroke.setColor((color & 0x00FFFFFF) | 0x33000000);
                    canvas.drawCircle(cx, cy, s * 0.36f, stroke);
                    stroke.setColor(color);
                    canvas.drawArc(ring, -85f, 130f, false, stroke);
                    break;
                }
                case ICON_POWER: {
                    stroke.setStrokeWidth(Math.max(1.8f, s * 0.11f));
                    RectF arc = new RectF(cx - s * 0.32f, cy - s * 0.30f, cx + s * 0.32f, cy + s * 0.34f);
                    canvas.drawArc(arc, -55f, 290f, false, stroke);
                    canvas.drawLine(cx, cy - s * 0.40f, cx, cy - s * 0.02f, stroke);
                    break;
                }
            }
        }

        @Override public void setAlpha(int alpha) {
            fill.setAlpha(alpha);
            stroke.setAlpha(alpha);
            accent.setAlpha(alpha);
        }

        @Override public void setColorFilter(ColorFilter cf) {
            fill.setColorFilter(cf);
            stroke.setColorFilter(cf);
            accent.setColorFilter(cf);
        }

        @Override @SuppressWarnings("deprecation") public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
