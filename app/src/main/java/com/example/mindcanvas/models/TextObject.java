package com.example.mindcanvas.models;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;

public class TextObject extends CanvasObject {
    private String text;
    private float textSize;
    private int color;
    private Paint paint;

    public TextObject(String text) {
        super();
        this.text = text;
        this.textSize = 48f;
        this.color = Color.BLACK;
        
        paint = new Paint();
        paint.setAntiAlias(true);
        paint.setTextSize(textSize);
        paint.setColor(color);
        
        // Basic width/height calc
        this.width = paint.measureText(text);
        this.height = textSize;
    }

    @Override
    public void draw(Canvas canvas, Matrix viewportMatrix) {
        canvas.save();
        canvas.translate(x, y);
        canvas.drawText(text, 0, height, paint);
        canvas.restore();
    }

    @Override
    public boolean contains(float touchX, float touchY) {
        return touchX >= x && touchX <= x + width && touchY >= y && touchY <= y + height;
    }
}
