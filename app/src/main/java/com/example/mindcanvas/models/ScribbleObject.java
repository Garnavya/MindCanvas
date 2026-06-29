package com.example.mindcanvas.models;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.util.ArrayList;
import java.util.List;
import com.example.mindcanvas.canvas.PathSimplifier;

public class ScribbleObject extends CanvasObject {
    private List<Stroke> strokes;
    private transient Paint paint; // transient to not serialize via Gson
    
    private transient Bitmap cachedBitmap;
    private transient Canvas cacheCanvas;
    private boolean cacheDirty = true;

    public ScribbleObject() {
        super();
        strokes = new ArrayList<>();
        paint = new Paint();
        paint.setStyle(Paint.Style.STROKE);
        paint.setAntiAlias(true);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void addStroke(Stroke stroke) {
        // Simplify the stroke using Douglas-Peucker
        stroke.points = PathSimplifier.simplify(stroke.points, 2.0f);
        strokes.add(stroke);
        cacheDirty = true;
        
        // Update bounding box width/height based on points
        updateBounds();
    }
    
    private void updateBounds() {
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = Float.MIN_VALUE;
        float maxY = Float.MIN_VALUE;
        
        for (Stroke s : strokes) {
            for (int i = 0; i < s.points.length; i += 3) {
                if (s.points[i] < minX) minX = s.points[i];
                if (s.points[i] > maxX) maxX = s.points[i];
                if (s.points[i+1] < minY) minY = s.points[i+1];
                if (s.points[i+1] > maxY) maxY = s.points[i+1];
            }
        }
        
        if (minX != Float.MAX_VALUE) {
            // Shift x, y so that local bounds start at 0,0 for the bitmap cache
            // But for simplicity, we just set the width and height
            this.width = (maxX - minX) + 20f;
            this.height = (maxY - minY) + 20f;
        }
    }

    @Override
    public void draw(Canvas canvas, Matrix viewportMatrix) {
        if (paint == null) {
            paint = new Paint();
            paint.setStyle(Paint.Style.STROKE);
            paint.setAntiAlias(true);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        canvas.save();
        canvas.translate(x, y);

        // Simple cache drawing
        if (cacheDirty || cachedBitmap == null) {
            if (width > 0 && height > 0) {
                cachedBitmap = Bitmap.createBitmap((int)width, (int)height, Bitmap.Config.ARGB_8888);
                cacheCanvas = new Canvas(cachedBitmap);
            }
            
            if (cacheCanvas != null) {
                cacheCanvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR);
                for (Stroke stroke : strokes) {
                    paint.setColor(stroke.color);
                    paint.setStrokeWidth(stroke.baseThickness);
                    if (stroke.points.length >= 3) {
                        Path path = new Path();
                        path.moveTo(stroke.points[0], stroke.points[1]);
                        for (int i = 3; i < stroke.points.length; i += 3) {
                            path.lineTo(stroke.points[i], stroke.points[i + 1]);
                        }
                        cacheCanvas.drawPath(path, paint);
                    }
                }
            }
            cacheDirty = false;
        }

        if (cachedBitmap != null) {
            canvas.drawBitmap(cachedBitmap, 0, 0, null);
        }

        canvas.restore();
    }

    @Override
    public boolean contains(float touchX, float touchY) {
        // Complex bounding box checking logic for scribbles
        return touchX >= x && touchX <= x + width && touchY >= y && touchY <= y + height;
    }
}
