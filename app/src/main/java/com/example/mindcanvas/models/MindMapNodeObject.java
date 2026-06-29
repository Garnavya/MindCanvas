package com.example.mindcanvas.models;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;

public class MindMapNodeObject extends CanvasObject {
    private String textContent;
    private PdfSpanReference sourceRef;
    private String parentNodeId;
    
    private Paint bgPaint;
    private Paint textPaint;

    public MindMapNodeObject(String textContent, PdfSpanReference sourceRef, String parentNodeId) {
        super();
        this.textContent = textContent;
        this.sourceRef = sourceRef;
        this.parentNodeId = parentNodeId;

        bgPaint = new Paint();
        bgPaint.setColor(Color.LTGRAY);
        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setAntiAlias(true);

        textPaint = new Paint();
        textPaint.setColor(Color.BLACK);
        textPaint.setTextSize(36f);
        textPaint.setAntiAlias(true);

        // Calculate size based on text length (simplified)
        this.width = textPaint.measureText(textContent) + 40f;
        this.height = 80f;
    }

    public String getParentNodeId() {
        return parentNodeId;
    }

    public PdfSpanReference getSourceRef() {
        return sourceRef;
    }

    @Override
    public void draw(Canvas canvas, Matrix viewportMatrix) {
        canvas.save();
        canvas.translate(x, y);

        // Draw bubble
        RectF rect = new RectF(0, 0, width, height);
        canvas.drawRoundRect(rect, 20f, 20f, bgPaint);

        // Draw text
        canvas.drawText(textContent, 20f, 50f, textPaint);

        canvas.restore();
    }

    @Override
    public boolean contains(float touchX, float touchY) {
        return touchX >= x && touchX <= x + width && touchY >= y && touchY <= y + height;
    }
}
