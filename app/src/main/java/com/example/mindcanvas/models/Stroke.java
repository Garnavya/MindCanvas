package com.example.mindcanvas.models;

public class Stroke {
    public float[] points; // {x1, y1, pressure1, x2, y2, pressure2, ...}
    public int color;
    public float baseThickness;

    public Stroke(float[] points, int color, float baseThickness) {
        this.points = points;
        this.color = color;
        this.baseThickness = baseThickness;
    }
}
