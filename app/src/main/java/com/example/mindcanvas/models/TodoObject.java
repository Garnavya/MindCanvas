package com.example.mindcanvas.models;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;

public class TodoObject extends CanvasObject {
    private String text;
    private boolean isCompleted;
    private Paint paint;
    private Paint boxPaint;

    private boolean isOnCanvas = false;

    public TodoObject() {
        this.id = UUID.randomUUID().toString();
    }
    
    public boolean isOnCanvas() { return isOnCanvas; }
    public void setOnCanvas(boolean onCanvas) { this.isOnCanvas = onCanvas; }

    public String getText() { return text; }

    public TodoObject(String text) {
        super();
        this.text = text;
        this.isCompleted = false;
        
        paint = new Paint();
        paint.setAntiAlias(true);
        paint.setTextSize(40f);
        paint.setColor(Color.DKGRAY);
        
        boxPaint = new Paint();
        boxPaint.setStyle(Paint.Style.STROKE);
        boxPaint.setStrokeWidth(4f);
        boxPaint.setColor(Color.BLACK);
        
        this.width = 60f + paint.measureText(text);
        this.height = 60f;
    }

    public void toggleCompleted() {
        this.isCompleted = !this.isCompleted;
    }

    @Override
    public void draw(Canvas canvas, Matrix viewportMatrix) {
        canvas.save();
        canvas.translate(x, y);
        
        // Draw checkbox
        canvas.drawRect(0, 0, 50, 50, boxPaint);
        if (isCompleted) {
            canvas.drawLine(0, 0, 50, 50, boxPaint);
            canvas.drawLine(50, 0, 0, 50, boxPaint);
        }
        
        // Draw text
        canvas.drawText(text, 70, 40, paint);
        
        canvas.restore();
    }

    @Override
    public boolean contains(float touchX, float touchY) {
        return touchX >= x && touchX <= x + width && touchY >= y && touchY <= y + height;
    }
}
