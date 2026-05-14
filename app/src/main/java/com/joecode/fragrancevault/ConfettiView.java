package com.joecode.fragrancevault;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ConfettiView extends View {

    public interface OnFinish { void onFinish(); }

    private final List<Particle> particles = new ArrayList<>();
    private final Paint paint = new Paint();
    private final Random random = new Random();

    private static final int[] COLORS = {
            0xFFC9A96E, 0xFFFFFFFF, 0xFFE53935,
            0xFF4CAF50, 0xFF2196F3, 0xFFFFC107
    };

    public ConfettiView(Context context) {
        super(context);
        setLayoutParams(new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        setClickable(false);
    }

    public void start(OnFinish onFinish) {
        for (int i = 0; i < 80; i++) {
            particles.add(new Particle());
        }

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(2500);
        animator.addUpdateListener(a -> {
            for (Particle p : particles) p.update();
            invalidate();
        });
        animator.start();

        new Handler(Looper.getMainLooper())
                .postDelayed(onFinish::onFinish, 2600);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (Particle p : particles) {
            paint.setColor(p.color);
            paint.setAlpha(p.alpha);
            canvas.save();
            canvas.rotate(p.rotation, p.x, p.y);
            canvas.drawRect(p.x - p.size / 2f, p.y - p.size / 2f,
                    p.x + p.size / 2f, p.y + p.size / 2f, paint);
            canvas.restore();
        }
    }

    class Particle {
        float x, y, speedX, speedY, rotation, rotationSpeed, size;
        int color, alpha;

        Particle() {
            x             = random.nextFloat() * getResources().getDisplayMetrics().widthPixels;
            y             = -20;
            speedX        = (random.nextFloat() - 0.5f) * 8f;
            speedY        = random.nextFloat() * 12f + 4f;
            rotation      = random.nextFloat() * 360f;
            rotationSpeed = (random.nextFloat() - 0.5f) * 10f;
            size          = random.nextFloat() * 16f + 8f;
            color         = COLORS[random.nextInt(COLORS.length)];
            alpha         = 255;
        }

        void update() {
            x         += speedX;
            y         += speedY;
            rotation  += rotationSpeed;
            speedY    += 0.3f;
            if (y > getResources().getDisplayMetrics().heightPixels * 0.7f) {
                alpha = Math.max(0, alpha - 8);
            }
        }
    }
}