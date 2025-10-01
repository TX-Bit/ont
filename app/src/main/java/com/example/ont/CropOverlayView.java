// app/src/main/java/com/example/ont/CropOverlayView.java
package com.example.ont;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class CropOverlayView extends View {
    private RectF cropRect;
    private Paint paint, handlePaint;
    private static final float HANDLE_RADIUS = 30f;
    private static final float MIN_SIZE = 100f;
    private float lastX, lastY;
    private enum Mode { NONE, MOVE, RESIZE_TL, RESIZE_TR, RESIZE_BL, RESIZE_BR }
    private Mode mode = Mode.NONE;

    public CropOverlayView(Context context, AttributeSet attrs) {
        super(context, attrs);
        cropRect = new RectF(200, 100, 600, 400);
        paint = new Paint();
        paint.setColor(0x80FF0000);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(5);

        handlePaint = new Paint();
        handlePaint.setColor(0xFFFFFFFF);
        handlePaint.setStyle(Paint.Style.FILL);
        handlePaint.setStrokeWidth(5);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawRect(cropRect, paint);
        // Draw handles (white filled circles)
        canvas.drawCircle(cropRect.left, cropRect.top, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(cropRect.right, cropRect.top, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(cropRect.left, cropRect.bottom, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(cropRect.right, cropRect.bottom, HANDLE_RADIUS, handlePaint);
        // Draw handle borders
        canvas.drawCircle(cropRect.left, cropRect.top, HANDLE_RADIUS, paint);
        canvas.drawCircle(cropRect.right, cropRect.top, HANDLE_RADIUS, paint);
        canvas.drawCircle(cropRect.left, cropRect.bottom, HANDLE_RADIUS, paint);
        canvas.drawCircle(cropRect.right, cropRect.bottom, HANDLE_RADIUS, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX(), y = event.getY();
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                mode = getTouchMode(x, y);
                lastX = x;
                lastY = y;
                break;
            case MotionEvent.ACTION_MOVE:
                float dx = x - lastX;
                float dy = y - lastY;
                switch (mode) {
                    case MOVE:
                        cropRect.offset(dx, dy);
                        constrainRect();
                        break;
                    case RESIZE_TL:
                        cropRect.left = Math.min(x, cropRect.right - MIN_SIZE);
                        cropRect.top = Math.min(y, cropRect.bottom - MIN_SIZE);
                        constrainRect();
                        break;
                    case RESIZE_TR:
                        cropRect.right = Math.max(x, cropRect.left + MIN_SIZE);
                        cropRect.top = Math.min(y, cropRect.bottom - MIN_SIZE);
                        constrainRect();
                        break;
                    case RESIZE_BL:
                        cropRect.left = Math.min(x, cropRect.right - MIN_SIZE);
                        cropRect.bottom = Math.max(y, cropRect.top + MIN_SIZE);
                        constrainRect();
                        break;
                    case RESIZE_BR:
                        cropRect.right = Math.max(x, cropRect.left + MIN_SIZE);
                        cropRect.bottom = Math.max(y, cropRect.top + MIN_SIZE);
                        constrainRect();
                        break;
                }
                lastX = x;
                lastY = y;
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
                mode = Mode.NONE;
                break;
        }
        return true;
    }

    private Mode getTouchMode(float x, float y) {
        if (distance(x, y, cropRect.left, cropRect.top) < HANDLE_RADIUS) return Mode.RESIZE_TL;
        if (distance(x, y, cropRect.right, cropRect.top) < HANDLE_RADIUS) return Mode.RESIZE_TR;
        if (distance(x, y, cropRect.left, cropRect.bottom) < HANDLE_RADIUS) return Mode.RESIZE_BL;
        if (distance(x, y, cropRect.right, cropRect.bottom) < HANDLE_RADIUS) return Mode.RESIZE_BR;
        if (cropRect.contains(x, y)) return Mode.MOVE;
        return Mode.NONE;
    }

    private float distance(float x1, float y1, float x2, float y2) {
        return (float)Math.hypot(x2 - x1, y2 - y1);
    }

    private void constrainRect() {
        cropRect.left = Math.max(0, cropRect.left);
        cropRect.top = Math.max(0, cropRect.top);
        cropRect.right = Math.min(getWidth(), cropRect.right);
        cropRect.bottom = Math.min(getHeight(), cropRect.bottom);
        if (cropRect.width() < MIN_SIZE) cropRect.right = cropRect.left + MIN_SIZE;
        if (cropRect.height() < MIN_SIZE) cropRect.bottom = cropRect.top + MIN_SIZE;
    }

    public RectF getCropRect() {
        return cropRect;
    }
}
