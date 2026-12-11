package com.studiospace.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import com.studiospace.app.R;

import java.util.Random;

/**
 * Декоративный фон входа: частицы, вращающиеся спиральными рукавами,
 * с мягкой реакцией на касание.
 */
public final class NanoFieldView extends View {
    private static final int PARTICLES = 240;
    private static final float[] ARMS = {0f, 2.094f, 4.188f};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] angles = new float[PARTICLES];
    private final float[] radii = new float[PARTICLES];
    private final float[] speeds = new float[PARTICLES];
    private final float[] sizes = new float[PARTICLES];
    private final float[] alphas = new float[PARTICLES];
    private final long started = SystemClock.uptimeMillis();

    private float touchX = -1f;
    private float touchY = -1f;
    private long touchAt;

    public NanoFieldView(Context context) {
        this(context, null);
    }

    public NanoFieldView(Context context, AttributeSet attrs) {
        super(context, attrs);
        Random random = new Random(42);
        for (int index = 0; index < PARTICLES; index++) {
            float arm = ARMS[index % ARMS.length];
            float spiral = random.nextFloat() * 5.2f;
            angles[index] = arm + spiral;
            radii[index] = 0.12f + random.nextFloat() * 1.15f;
            speeds[index] = 0.55f + random.nextFloat() * 0.9f;
            sizes[index] = dp(1.1f) + random.nextFloat() * dp(2.6f);
            alphas[index] = 40 + random.nextInt(110);
        }
        paint.setStyle(Paint.Style.FILL);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    public void pointer(float x, float y) {
        touchX = x;
        touchY = y;
        touchAt = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = SystemClock.uptimeMillis();
        float time = now - started;
        float cx = getWidth() * 0.5f;
        float cy = getHeight() * 0.40f;
        float base = Math.max(getWidth(), getHeight()) * 0.55f;
        boolean touching = touchX >= 0 && now - touchAt < 1200;

        int teal = getContext().getColor(R.color.accent_bright);
        for (int index = 0; index < PARTICLES; index++) {
            float angle = angles[index] + time * 0.00007f * speeds[index];
            float radius = radii[index] * base * (1f + 0.035f * (float) Math.sin(time * 0.0008 + index));
            float x = cx + (float) Math.cos(angle) * radius;
            float y = cy + (float) Math.sin(angle) * radius;
            if (touching) {
                float dx = x - touchX;
                float dy = y - touchY;
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                float reach = dp(150);
                if (distance < reach && distance > 0.01f) {
                    float push = (1f - distance / reach) * dp(26);
                    x += dx / distance * push;
                    y += dy / distance * push;
                }
            }
            int alpha = (int) alphas[index];
            if (touching) alpha = Math.min(200, alpha + 40);
            paint.setColor((alpha << 24) | (teal & 0x00FFFFFF));
            canvas.drawCircle(x, y, sizes[index], paint);
        }
        postInvalidateOnAnimation();
    }
}
