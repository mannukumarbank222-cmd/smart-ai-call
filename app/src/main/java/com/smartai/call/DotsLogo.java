package com.smartai.call;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** V10: the six-dot assistant mark (2 rows x 3 dots), drawn in code so it stays sharp on every screen. */
public class DotsLogo extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public DotsLogo(Context c, int color) {
        super(c);
        paint.setColor(color);
    }

    @Override protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float r = Math.min(w / 6f, h / 4f) * 0.92f;
        float gap = r * 2f;
        float startX = (w - gap * 2) / 2f, startY = h / 2f - r;
        for (int row = 0; row < 2; row++)
            for (int col = 0; col < 3; col++)
                canvas.drawCircle(startX + col * gap, startY + row * gap, r, paint);
    }
}
