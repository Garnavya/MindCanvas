package com.example.mindcanvas.canvas;

import java.util.ArrayList;
import java.util.List;

public class PathSimplifier {

    public static float[] simplify(float[] points, float tolerance) {
        if (points == null || points.length <= 6) { // Need at least 3 points (x, y, p)
            return points;
        }

        List<Point> pointList = new ArrayList<>();
        for (int i = 0; i < points.length; i += 3) {
            pointList.add(new Point(points[i], points[i+1], points[i+2]));
        }

        List<Point> simplified = douglasPeucker(pointList, tolerance);
        
        float[] result = new float[simplified.size() * 3];
        for (int i = 0; i < simplified.size(); i++) {
            Point p = simplified.get(i);
            result[i*3] = p.x;
            result[i*3+1] = p.y;
            result[i*3+2] = p.pressure;
        }
        return result;
    }

    private static List<Point> douglasPeucker(List<Point> points, float epsilon) {
        if (points.size() <= 2) {
            return points;
        }

        float dmax = 0;
        int index = 0;
        int end = points.size() - 1;

        for (int i = 1; i < end; i++) {
            float d = perpendicularDistance(points.get(i), points.get(0), points.get(end));
            if (d > dmax) {
                index = i;
                dmax = d;
            }
        }

        List<Point> result = new ArrayList<>();
        if (dmax > epsilon) {
            List<Point> recResults1 = douglasPeucker(points.subList(0, index + 1), epsilon);
            List<Point> recResults2 = douglasPeucker(points.subList(index, end + 1), epsilon);

            result.addAll(recResults1.subList(0, recResults1.size() - 1));
            result.addAll(recResults2);
        } else {
            result.add(points.get(0));
            result.add(points.get(end));
        }

        return result;
    }

    private static float perpendicularDistance(Point pt, Point lineStart, Point lineEnd) {
        float dx = lineEnd.x - lineStart.x;
        float dy = lineEnd.y - lineStart.y;
        
        // Normalize
        float mag = (float) Math.sqrt(dx * dx + dy * dy);
        if (mag > 0.0) {
            dx /= mag;
            dy /= mag;
        }
        float pvx = pt.x - lineStart.x;
        float pvy = pt.y - lineStart.y;
        
        float pvdot = dx * pvx + dy * pvy;
        float dsx = pvdot * dx;
        float dsy = pvdot * dy;
        
        float ax = pvx - dsx;
        float ay = pvy - dsy;
        
        return (float) Math.sqrt(ax * ax + ay * ay);
    }

    private static class Point {
        float x, y, pressure;
        Point(float x, float y, float pressure) {
            this.x = x; this.y = y; this.pressure = pressure;
        }
    }
}
