package com.example.ont;


import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.ImageView;

public class MovableResizableImageView extends androidx.appcompat.widget.AppCompatImageView {
    private RectF imageRect;
    private Paint borderPaint, handlePaint;
    private static final float HANDLE_RADIUS = 30f;
    private static final float MIN_SIZE = 100f;
    private float lastX, lastY;
    private enum Mode { NONE, MOVE, RESIZE_TL, RESIZE_TR, RESIZE_BL, RESIZE_BR }
    private Mode mode = Mode.NONE;

    public MovableResizableImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        borderPaint = new Paint();
        borderPaint.setColor(0x80FF0000);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(5);

        handlePaint = new Paint();
        handlePaint.setColor(0xFFFFFFFF);
        handlePaint.setStyle(Paint.Style.FILL);

        imageRect = new RectF(200, 100, 600, 400);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.save();
        canvas.clipRect(imageRect);
        super.onDraw(canvas);
        canvas.restore();

        // Draw border and handles
        canvas.drawRect(imageRect, borderPaint);
        canvas.drawCircle(imageRect.left, imageRect.top, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(imageRect.right, imageRect.top, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(imageRect.left, imageRect.bottom, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(imageRect.right, imageRect.bottom, HANDLE_RADIUS, handlePaint);
        canvas.drawCircle(imageRect.left, imageRect.top, HANDLE_RADIUS, borderPaint);
        canvas.drawCircle(imageRect.right, imageRect.top, HANDLE_RADIUS, borderPaint);
        canvas.drawCircle(imageRect.left, imageRect.bottom, HANDLE_RADIUS, borderPaint);
        canvas.drawCircle(imageRect.right, imageRect.bottom, HANDLE_RADIUS, borderPaint);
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
                        imageRect.offset(dx, dy);
                        constrainRect();
                        break;
                    case RESIZE_TL:
                        imageRect.left = Math.min(x, imageRect.right - MIN_SIZE);
                        imageRect.top = Math.min(y, imageRect.bottom - MIN_SIZE);
                        constrainRect();
                        break;
                    case RESIZE_TR:
                        imageRect.right = Math.max(x, imageRect.left + MIN_SIZE);
                        imageRect.top = Math.min(y, imageRect.bottom - MIN_SIZE);
                        constrainRect();
                        break;
                    case RESIZE_BL:
                        imageRect.left = Math.min(x, imageRect.right - MIN_SIZE);
                        imageRect.bottom = Math.max(y, imageRect.top + MIN_SIZE);
                        constrainRect();
                        break;
                    case RESIZE_BR:
                        imageRect.right = Math.max(x, imageRect.left + MIN_SIZE);
                        imageRect.bottom = Math.max(y, imageRect.top + MIN_SIZE);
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
        if (distance(x, y, imageRect.left, imageRect.top) < HANDLE_RADIUS) return Mode.RESIZE_TL;
        if (distance(x, y, imageRect.right, imageRect.top) < HANDLE_RADIUS) return Mode.RESIZE_TR;
        if (distance(x, y, imageRect.left, imageRect.bottom) < HANDLE_RADIUS) return Mode.RESIZE_BL;
        if (distance(x, y, imageRect.right, imageRect.bottom) < HANDLE_RADIUS) return Mode.RESIZE_BR;
        if (imageRect.contains(x, y)) return Mode.MOVE;
        return Mode.NONE;
    }

    private float distance(float x1, float y1, float x2, float y2) {
        return (float)Math.hypot(x2 - x1, y2 - y1);
    }

    private void constrainRect() {
        imageRect.left = Math.max(0, imageRect.left);
        imageRect.top = Math.max(0, imageRect.top);
        imageRect.right = Math.min(getWidth(), imageRect.right);
        imageRect.bottom = Math.min(getHeight(), imageRect.bottom);
        if (imageRect.width() < MIN_SIZE) imageRect.right = imageRect.left + MIN_SIZE;
        if (imageRect.height() < MIN_SIZE) imageRect.bottom = imageRect.top + MIN_SIZE;
    }
}
