package com.example.mindcanvas.canvas.spatial;

import android.graphics.RectF;
import com.example.mindcanvas.models.CanvasObject;
import java.util.ArrayList;
import java.util.List;

public class QuadTree {
    private final int MAX_OBJECTS = 10;
    private final int MAX_LEVELS = 5;

    private int level;
    private List<CanvasObject> objects;
    private RectF bounds;
    private QuadTree[] nodes;

    public QuadTree(int level, RectF bounds) {
        this.level = level;
        this.bounds = bounds;
        this.objects = new ArrayList<>();
        this.nodes = new QuadTree[4];
    }

    public void clear() {
        objects.clear();
        for (int i = 0; i < nodes.length; i++) {
            if (nodes[i] != null) {
                nodes[i].clear();
                nodes[i] = null;
            }
        }
    }

    private void split() {
        float subWidth = bounds.width() / 2;
        float subHeight = bounds.height() / 2;
        float x = bounds.left;
        float y = bounds.top;

        nodes[0] = new QuadTree(level + 1, new RectF(x + subWidth, y, x + subWidth * 2, y + subHeight));
        nodes[1] = new QuadTree(level + 1, new RectF(x, y, x + subWidth, y + subHeight));
        nodes[2] = new QuadTree(level + 1, new RectF(x, y + subHeight, x + subWidth, y + subHeight * 2));
        nodes[3] = new QuadTree(level + 1, new RectF(x + subWidth, y + subHeight, x + subWidth * 2, y + subHeight * 2));
    }

    private int getIndex(CanvasObject obj) {
        int index = -1;
        double verticalMidpoint = bounds.left + (bounds.width() / 2);
        double horizontalMidpoint = bounds.top + (bounds.height() / 2);

        boolean topQuadrant = (obj.getY() < horizontalMidpoint && obj.getY() + obj.getHeight() < horizontalMidpoint);
        boolean bottomQuadrant = (obj.getY() > horizontalMidpoint);

        if (obj.getX() < verticalMidpoint && obj.getX() + obj.getWidth() < verticalMidpoint) {
            if (topQuadrant) {
                index = 1;
            } else if (bottomQuadrant) {
                index = 2;
            }
        } else if (obj.getX() > verticalMidpoint) {
            if (topQuadrant) {
                index = 0;
            } else if (bottomQuadrant) {
                index = 3;
            }
        }
        return index;
    }

    public void insert(CanvasObject obj) {
        if (nodes[0] != null) {
            int index = getIndex(obj);
            if (index != -1) {
                nodes[index].insert(obj);
                return;
            }
        }

        objects.add(obj);

        if (objects.size() > MAX_OBJECTS && level < MAX_LEVELS) {
            if (nodes[0] == null) {
                split();
            }
            int i = 0;
            while (i < objects.size()) {
                int index = getIndex(objects.get(i));
                if (index != -1) {
                    nodes[index].insert(objects.remove(i));
                } else {
                    i++;
                }
            }
        }
    }

    public List<CanvasObject> retrieve(List<CanvasObject> returnObjects, RectF searchBounds) {
        // Simplified retrieval: if it intersects, check deeper or add
        if (bounds.intersect(searchBounds) || bounds.contains(searchBounds)) {
            if (nodes[0] != null) {
                for (int i = 0; i < 4; i++) {
                    nodes[i].retrieve(returnObjects, searchBounds);
                }
            }
            returnObjects.addAll(objects);
        }
        return returnObjects;
    }
    
    public List<CanvasObject> getAll() {
        List<CanvasObject> all = new ArrayList<>(objects);
        if (nodes[0] != null) {
            for (int i = 0; i < 4; i++) {
                all.addAll(nodes[i].getAll());
            }
        }
        return all;
    }
}
