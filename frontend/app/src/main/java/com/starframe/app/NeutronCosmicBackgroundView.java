package com.starframe.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * High-realism animated magnetar / neutron-star cosmic background for SplashActivity.
 * Features a layered deep-field starfield with subtle drift, realistic blackbody star
 * colors, optical diffraction spikes, a tilted plasma halo, layered relativistic pulsar
 * jets, anamorphic cinema lens streak, and organic branching lightning filaments.
 */
public class NeutronCosmicBackgroundView extends View {

    private static final int DUST_STARS = 150;
    private static final int MID_STARS = 55;
    private static final int HERO_STARS = 18;
    private static final int BOLT_COUNT = 5;

    private static class Star {
        float x;
        float y;
        float size;
        float phase;
        float speed;
        float drift;
        int color;
        boolean hero;
    }

    private static class LightningBolt {
        final List<Path> branches = new ArrayList<>();
        float birthTime;
        float lifeDuration;
        int tintColor;
    }

    private final Star[] stars = new Star[DUST_STARS + MID_STARS + HERO_STARS];
    private final LightningBolt[] bolts = new LightningBolt[BOLT_COUNT];

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nebulaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint beamPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint streakPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltBloomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltMidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint boltCorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tempPath = new Path();

    private final Random random = new Random(1337L);
    private final Random boltRandom = new Random();

    private ValueAnimator animator;
    private float time = 0f;

    public NeutronCosmicBackgroundView(Context context) {
        super(context);
        init();
    }

    public NeutronCosmicBackgroundView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public NeutronCosmicBackgroundView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        // Real astrophysical blackbody star color distribution (blue-white, white, warm gold, soft amber)
        int[] starPalette = {
                Color.parseColor("#E0F2FE"), // O/B blue-white
                Color.parseColor("#FFFFFF"), // A pure white
                Color.parseColor("#F8FAFC"), // F soft white
                Color.parseColor("#FEF3C7"), // G warm solar white
                Color.parseColor("#FDE68A"), // K golden star
                Color.parseColor("#C4B5FD")  // Subtle ionized violet
        };

        int idx = 0;
        for (int i = 0; i < DUST_STARS; i++, idx++) {
            Star s = new Star();
            s.x = random.nextFloat();
            s.y = random.nextFloat();
            s.size = 0.55f + random.nextFloat() * 0.9f;
            s.phase = random.nextFloat() * 6.283f;
            s.speed = 0.8f + random.nextFloat() * 2.2f;
            s.drift = 0.00018f;
            s.color = starPalette[random.nextInt(starPalette.length)];
            s.hero = false;
            stars[idx] = s;
        }
        for (int i = 0; i < MID_STARS; i++, idx++) {
            Star s = new Star();
            s.x = random.nextFloat();
            s.y = random.nextFloat();
            s.size = 1.1f + random.nextFloat() * 1.4f;
            s.phase = random.nextFloat() * 6.283f;
            s.speed = 1.6f + random.nextFloat() * 3.1f;
            s.drift = 0.00042f;
            s.color = starPalette[random.nextInt(starPalette.length)];
            s.hero = false;
            stars[idx] = s;
        }
        for (int i = 0; i < HERO_STARS; i++, idx++) {
            Star s = new Star();
            s.x = random.nextFloat();
            s.y = random.nextFloat();
            s.size = 2.0f + random.nextFloat() * 1.8f;
            s.phase = random.nextFloat() * 6.283f;
            s.speed = 2.2f + random.nextFloat() * 3.5f;
            s.drift = 0.00075f;
            s.color = (i % 3 == 0) ? Color.parseColor("#38BDF8") : starPalette[random.nextInt(starPalette.length)];
            s.hero = true;
            stars[idx] = s;
        }

        for (int i = 0; i < BOLT_COUNT; i++) {
            LightningBolt bolt = new LightningBolt();
            bolt.birthTime = i * 0.22f;
            bolt.lifeDuration = 0.35f + boltRandom.nextFloat() * 0.35f;
            bolt.tintColor = (i % 2 == 0)
                    ? Color.rgb(56, 189, 248)   // Ionized cyan
                    : Color.rgb(167, 139, 250); // Magnetar violet
            bolts[i] = bolt;
        }

        boltBloomPaint.setStyle(Paint.Style.STROKE);
        boltBloomPaint.setStrokeCap(Paint.Cap.ROUND);
        boltBloomPaint.setStrokeJoin(Paint.Join.ROUND);

        boltMidPaint.setStyle(Paint.Style.STROKE);
        boltMidPaint.setStrokeCap(Paint.Cap.ROUND);
        boltMidPaint.setStrokeJoin(Paint.Join.ROUND);

        boltCorePaint.setStyle(Paint.Style.STROKE);
        boltCorePaint.setStrokeCap(Paint.Cap.ROUND);
        boltCorePaint.setStrokeJoin(Paint.Join.ROUND);
        boltCorePaint.setColor(Color.WHITE);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        float maxRadius = (float) Math.hypot(cx, cy);

        // True deep-space void radial gradient
        bgPaint.setShader(new RadialGradient(
                cx, cy, maxRadius,
                new int[]{
                        Color.parseColor("#0E1A36"), // Ionized inner magnetosphere
                        Color.parseColor("#070B18"), // Midnight deep space
                        Color.parseColor("#020308"), // Outer cosmic void
                        Color.parseColor("#000000")
                },
                new float[]{0f, 0.32f, 0.72f, 1f},
                Shader.TileMode.CLAMP
        ));

        for (int i = 0; i < BOLT_COUNT; i++) {
            regenerateBolt(bolts[i], w, h, i);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }

    private void startAnimation() {
        if (animator != null && animator.isRunning()) {
            return;
        }
        animator = ValueAnimator.ofFloat(0f, 1000f);
        animator.setDuration(1_000_000L);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            time = (float) animation.getAnimatedValue();
            updateBolts();
            invalidate();
        });
        animator.start();
    }

    private void updateBolts() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        for (int i = 0; i < BOLT_COUNT; i++) {
            LightningBolt bolt = bolts[i];
            if (time - bolt.birthTime > bolt.lifeDuration + 0.18f + boltRandom.nextFloat() * 0.35f) {
                bolt.birthTime = time;
                bolt.lifeDuration = 0.24f + boltRandom.nextFloat() * 0.32f;
                regenerateBolt(bolt, w, h, i);
            }
        }
    }

    private void regenerateBolt(LightningBolt bolt, int w, int h, int index) {
        bolt.branches.clear();
        float cx = w / 2f;
        float cy = h / 2f;
        float maxReach = Math.min(w, h) * (0.42f + boltRandom.nextFloat() * 0.20f);

        // Spread magnetic discharge arcs organically around the pulsar
        double baseAngle = (index * (Math.PI * 2.0 / BOLT_COUNT))
                + (boltRandom.nextDouble() * 0.9 - 0.45)
                + (time * 0.15);

        float endX = cx + (float) Math.cos(baseAngle) * maxReach;
        float endY = cy + (float) Math.sin(baseAngle) * maxReach;

        Path mainBranch = new Path();
        buildFractalSegment(mainBranch, cx, cy, endX, endY, 52f, 4, bolt.branches, true);
        bolt.branches.add(0, mainBranch);
    }

    /**
     * Generates realistic jagged lightning using recursive midpoint displacement
     * with subtle forked secondary sub-branches.
     */
    private void buildFractalSegment(Path path,
                                     float x1, float y1,
                                     float x2, float y2,
                                     float displacement,
                                     int depth,
                                     List<Path> outBranches,
                                     boolean allowFork) {
        List<float[]> pts = new ArrayList<>();
        pts.add(new float[]{x1, y1});
        pts.add(new float[]{x2, y2});

        float disp = displacement;
        for (int d = 0; d < depth; d++) {
            List<float[]> next = new ArrayList<>(pts.size() * 2);
            for (int i = 0; i < pts.size() - 1; i++) {
                float[] a = pts.get(i);
                float[] b = pts.get(i + 1);
                float mx = (a[0] + b[0]) * 0.5f;
                float my = (a[1] + b[1]) * 0.5f;

                float dx = b[0] - a[0];
                float dy = b[1] - a[1];
                float len = (float) Math.hypot(dx, dy);
                if (len > 1f) {
                    float nx = -dy / len;
                    float ny = dx / len;
                    float offset = (boltRandom.nextFloat() - 0.5f) * 2f * disp;
                    mx += nx * offset;
                    my += ny * offset;
                }
                next.add(a);
                next.add(new float[]{mx, my});

                // Spawn organic forked sub-branch near middle segments
                if (allowFork && d == 1 && outBranches.size() < 3 && boltRandom.nextFloat() < 0.55f) {
                    double forkAngle = Math.atan2(dy, dx) + (boltRandom.nextBoolean() ? 0.52 : -0.52);
                    float forkLen = len * (0.65f + boltRandom.nextFloat() * 0.35f);
                    float fx = mx + (float) Math.cos(forkAngle) * forkLen;
                    float fy = my + (float) Math.sin(forkAngle) * forkLen;
                    Path sub = new Path();
                    buildFractalSegment(sub, mx, my, fx, fy, displacement * 0.35f, 3, outBranches, false);
                    outBranches.add(sub);
                }
            }
            next.add(pts.get(pts.size() - 1));
            pts = next;
            disp *= 0.52f;
        }

        path.moveTo(pts.get(0)[0], pts.get(0)[1]);
        for (int i = 1; i < pts.size(); i++) {
            path.lineTo(pts.get(i)[0], pts.get(i)[1]);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        float minDim = Math.min(w, h);
        float density = getResources().getDisplayMetrics().density;

        // 1. Deep cosmic void backdrop
        canvas.drawRect(0, 0, w, h, bgPaint);

        // 2. Subtle volumetric nebula clouds
        float pulse = 0.88f + 0.12f * (float) Math.sin(time * 2.0f);
        drawNebula(canvas, cx, cy, minDim * 0.56f * pulse, Color.argb(72, 14, 165, 233));
        drawNebula(canvas, cx * 0.45f, cy * 0.48f, minDim * 0.48f, Color.argb(46, 109, 40, 217));
        drawNebula(canvas, cx * 1.48f, cy * 1.44f, minDim * 0.46f, Color.argb(40, 217, 119, 6));
        drawNebula(canvas, cx * 1.40f, cy * 0.62f, minDim * 0.34f, Color.argb(28, 236, 72, 153));

        // 3. Layered deep-field starfield with subtle parallax drift
        drawStarfield(canvas, w, h, density);

        // 4. Tilted magnetar plasma accretion ring around core
        drawAccretionHalo(canvas, cx, cy, minDim * 0.34f, pulse);

        // 5. Layered relativistic pulsar twin jets
        drawPulsarJets(canvas, cx, cy, Math.max(w, h) * 0.78f, pulse);

        // 6. Branching organic electric lightning filaments
        drawLightningBolts(canvas, density);

        // 7. Thin cinema anamorphic horizontal lens flare streak
        drawAnamorphicFlare(canvas, cx, cy, w * 0.92f, density, pulse);

        // 8. Hot neutron-star core glow
        drawNebula(canvas, cx, cy, minDim * 0.13f * pulse, Color.argb(175, 224, 242, 254));
        drawNebula(canvas, cx, cy, minDim * 0.055f * pulse, Color.argb(225, 255, 255, 255));
    }

    private void drawStarfield(Canvas canvas, int w, int h, float density) {
        for (Star s : stars) {
            float twinkle = 0.28f + 0.72f * (float) Math.pow(
                    0.5 + 0.5 * Math.sin(time * s.speed + s.phase), 2.2);
            int alpha = Math.min(255, (int) (255 * twinkle));

            // Gentle continuous horizontal/radial parallax drift
            float px = ((s.x + time * s.drift) % 1f) * w;
            float py = ((s.y - time * s.drift * 0.35f + 1f) % 1f) * h;
            float r = s.size * density * 0.5f * (0.8f + 0.35f * twinkle);

            int c = s.color;
            int red = Color.red(c);
            int green = Color.green(c);
            int blue = Color.blue(c);

            // Soft Airy halo
            if (r > 0.7f) {
                glowPaint.setShader(new RadialGradient(
                        px, py, r * 4.2f,
                        new int[]{Color.argb(alpha / 2, red, green, blue), Color.TRANSPARENT},
                        new float[]{0f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawCircle(px, py, r * 4.2f, glowPaint);
            }

            // Star core
            starPaint.setColor(Color.argb(alpha, 255, 255, 255));
            canvas.drawCircle(px, py, r, starPaint);

            // Crisp optical diffraction spikes on bright hero stars (JWST style)
            if (s.hero && twinkle > 0.45f) {
                float spikeLen = r * 7.2f * twinkle;
                starPaint.setStrokeWidth(0.95f * density);
                starPaint.setShader(new LinearGradient(
                        px - spikeLen, py, px + spikeLen, py,
                        new int[]{Color.TRANSPARENT, Color.argb((int) (alpha * 0.9f), red, green, blue), Color.TRANSPARENT},
                        new float[]{0f, 0.5f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawLine(px - spikeLen, py, px + spikeLen, py, starPaint);

                starPaint.setShader(new LinearGradient(
                        px, py - spikeLen, px, py + spikeLen,
                        new int[]{Color.TRANSPARENT, Color.argb((int) (alpha * 0.9f), red, green, blue), Color.TRANSPARENT},
                        new float[]{0f, 0.5f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawLine(px, py - spikeLen, px, py + spikeLen, starPaint);
                starPaint.setShader(null);
            }
        }
    }

    private void drawAccretionHalo(Canvas canvas, float cx, float cy, float radius, float pulse) {
        canvas.save();
        canvas.rotate(-18f, cx, cy);
        canvas.scale(1.35f, 0.34f, cx, cy);
        nebulaPaint.setShader(new RadialGradient(
                cx, cy, radius * pulse,
                new int[]{
                        Color.TRANSPARENT,
                        Color.argb(65, 56, 189, 248),
                        Color.argb(52, 245, 158, 11),
                        Color.argb(28, 124, 58, 237),
                        Color.TRANSPARENT
                },
                new float[]{0.32f, 0.58f, 0.72f, 0.86f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, cy, radius * pulse, nebulaPaint);
        canvas.restore();
    }

    private void drawPulsarJets(Canvas canvas, float cx, float cy, float length, float pulse) {
        canvas.save();
        float rotationDeg = (time * 9.5f - 28f) % 360f;
        canvas.rotate(rotationDeg, cx, cy);

        // Soft wide outer ionized cone
        drawJetPair(canvas, cx, cy, length, 92f * pulse,
                Color.argb(72, 56, 189, 248),
                Color.argb(22, 124, 58, 237));

        // Razor bright relativistic inner jet core
        drawJetPair(canvas, cx, cy, length * 0.88f, 22f * pulse,
                Color.argb(140, 224, 242, 254),
                Color.argb(42, 56, 189, 248));

        canvas.restore();
    }

    private void drawJetPair(Canvas canvas, float cx, float cy, float length, float halfSpread,
                             int startColor, int midColor) {
        beamPaint.setShader(new RadialGradient(
                cx, cy, length,
                new int[]{startColor, midColor, Color.TRANSPARENT},
                new float[]{0f, 0.34f, 1f},
                Shader.TileMode.CLAMP
        ));

        tempPath.reset();
        tempPath.moveTo(cx, cy);
        tempPath.lineTo(cx - halfSpread, cy - length);
        tempPath.lineTo(cx + halfSpread, cy - length);
        tempPath.close();
        canvas.drawPath(tempPath, beamPaint);

        tempPath.reset();
        tempPath.moveTo(cx, cy);
        tempPath.lineTo(cx - halfSpread, cy + length);
        tempPath.lineTo(cx + halfSpread, cy + length);
        tempPath.close();
        canvas.drawPath(tempPath, beamPaint);
    }

    private void drawLightningBolts(Canvas canvas, float density) {
        for (LightningBolt bolt : bolts) {
            float age = time - bolt.birthTime;
            if (age < 0f || age > bolt.lifeDuration || bolt.branches.isEmpty()) {
                continue;
            }
            float norm = age / bolt.lifeDuration;
            // Sharp strike flash followed by organic decay
            float fade = (norm < 0.15f) ? (norm / 0.15f) : (float) Math.pow(1f - ((norm - 0.15f) / 0.85f), 1.6);
            int r = Color.red(bolt.tintColor);
            int g = Color.green(bolt.tintColor);
            int b = Color.blue(bolt.tintColor);

            for (int idx = 0; idx < bolt.branches.size(); idx++) {
                Path path = bolt.branches.get(idx);
                boolean isMain = (idx == 0);
                float thicknessScale = isMain ? 1f : 0.52f;

                // Outer atmospheric plasma bloom
                boltBloomPaint.setStrokeWidth(9.5f * density * thicknessScale);
                boltBloomPaint.setColor(Color.argb((int) (68 * fade), r, g, b));
                canvas.drawPath(path, boltBloomPaint);

                // Intense mid-glow
                boltMidPaint.setStrokeWidth(3.4f * density * thicknessScale);
                boltMidPaint.setColor(Color.argb((int) (145 * fade), r, g, b));
                canvas.drawPath(path, boltMidPaint);

                // Hot white filament core
                boltCorePaint.setStrokeWidth(1.25f * density * thicknessScale);
                boltCorePaint.setAlpha((int) (220 * fade));
                canvas.drawPath(path, boltCorePaint);
            }
        }
    }

    private void drawAnamorphicFlare(Canvas canvas, float cx, float cy, float halfWidth,
                                     float density, float pulse) {
        float streakW = halfWidth * 0.52f * pulse;
        streakPaint.setShader(new LinearGradient(
                cx - streakW, cy, cx + streakW, cy,
                new int[]{
                        Color.TRANSPARENT,
                        Color.argb(42, 56, 189, 248),
                        Color.argb(150, 224, 242, 254),
                        Color.argb(42, 245, 158, 11),
                        Color.TRANSPARENT
                },
                new float[]{0f, 0.32f, 0.5f, 0.68f, 1f},
                Shader.TileMode.CLAMP
        ));
        streakPaint.setStrokeWidth(2.6f * density);
        canvas.drawLine(cx - streakW, cy, cx + streakW, cy, streakPaint);
    }

    private void drawNebula(Canvas canvas, float cx, float cy, float radius, int color) {
        nebulaPaint.setShader(new RadialGradient(
                cx, cy, radius,
                new int[]{color, Color.TRANSPARENT},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, cy, radius, nebulaPaint);
    }
}
