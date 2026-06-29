package com.example.mindcanvas.models;

import android.graphics.Canvas;
import android.graphics.Matrix;
import java.util.UUID;

public abstract class CanvasObject {
    protected String id;
    protected float x, y;
    protected float width, height;
    protected int zIndex;
    protected boolean isSelected;

    public CanvasObject() {
        this.id = UUID.randomUUID().toString();
    }

    public abstract void draw(Canvas canvas, Matrix viewportMatrix);
    public abstract boolean contains(float touchX, float touchY);

    public String getId() { return id; }
    public float getX() { return x; }
    public void setX(float x) { this.x = x; }
    public float getY() { return y; }
    public void setY(float y) { this.y = y; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public boolean isSelected() { return isSelected; }
    public void setSelected(boolean selected) { isSelected = selected; }
}
