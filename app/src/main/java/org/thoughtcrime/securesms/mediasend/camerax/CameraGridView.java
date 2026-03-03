package org.thoughtcrime.securesms.mediasend.camerax;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import org.thoughtcrime.securesms.R;
import org.thoughtcrime.securesms.util.ViewUtil;

public class CameraGridView extends View {

    private Paint gridPaint;

    public CameraGridView(Context context) {
        this(context, null);
    }

    public CameraGridView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CameraGridView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gridPaint = new Paint();
        gridPaint.setColor(ContextCompat.getColor(getContext(), R.color.white));
        gridPaint.setAlpha(179); // 70% opacity for better visibility
        gridPaint.setStrokeWidth(ViewUtil.dpToPx(getContext(), 2)); // 2dp for visibility across densities
        gridPaint.setStyle(Paint.Style.STROKE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int width = getWidth();
        int height = getHeight();

        // Draws Vertical lines
        canvas.drawLine(width / 3f, 0, width / 3f, height, gridPaint);
        canvas.drawLine(2 * width / 3f, 0, 2 * width / 3f, height, gridPaint);

        // Draws horizontal lines
        canvas.drawLine(0, height / 3f, width, height / 3f, gridPaint);
        canvas.drawLine(0, 2 * height / 3f, width, 2 * height / 3f, gridPaint);
    }
}
