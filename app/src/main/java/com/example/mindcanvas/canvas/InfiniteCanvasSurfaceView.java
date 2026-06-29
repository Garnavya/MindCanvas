package com.example.mindcanvas.canvas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.graphics.RectF;
import com.example.mindcanvas.canvas.spatial.QuadTree;
import com.example.mindcanvas.data.repository.CanvasRepository;
import com.example.mindcanvas.models.CanvasObject;
import com.example.mindcanvas.models.MindMapNodeObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InfiniteCanvasSurfaceView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    private Thread renderThread;
    private volatile boolean isRunning = false;
    private SurfaceHolder surfaceHolder;

    private CanvasRepository repository;
    private QuadTree quadTree;
    private final Object treeLock = new Object();
    private final Map<String, CanvasObject> allObjectsMap = new HashMap<>();
    
    public interface OnNodeClickListener {
        void onNodeClicked(MindMapNodeObject node);
    }
    
    private OnNodeClickListener nodeClickListener;
    
    public void setOnNodeClickListener(OnNodeClickListener listener) {
        this.nodeClickListener = listener;
    }

    // Viewport transform
    private Matrix viewportMatrix;
    private Matrix inverseViewportMatrix;
    private float scaleFactor = 1.0f;
    private float translateX = 0.0f;
    private float translateY = 0.0f;

    // Gesture detectors
    private ScaleGestureDetector scaleGestureDetector;
    private GestureDetector gestureDetector;

    public InfiniteCanvasSurfaceView(Context context) {
        super(context);
        init(context);
    }

    public InfiniteCanvasSurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        surfaceHolder = getHolder();
        surfaceHolder.addCallback(this);
        viewportMatrix = new Matrix();
        inverseViewportMatrix = new Matrix();

        // Initialize QuadTree with a large root bounds
        quadTree = new QuadTree(0, new RectF(-10000, -10000, 10000, 10000));

        setupGestureDetectors(context);
    }

    public void setRepository(CanvasRepository repository) {
        this.repository = repository;
    }

    private void setupGestureDetectors(Context context) {
        scaleGestureDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                scaleFactor *= detector.getScaleFactor();
                // Don't let the object get too small or too large.
                scaleFactor = Math.max(0.1f, Math.min(scaleFactor, 10.0f));
                
                // Keep the scale centered on the focal point
                float focusX = detector.getFocusX();
                float focusY = detector.getFocusY();
                
                updateViewportMatrix();
                return true;
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
                // Determine if it's a finger pan or drawing.
                // For now, let's treat all as pan if not explicitly handled
                translateX -= distanceX / scaleFactor;
                translateY -= distanceY / scaleFactor;
                updateViewportMatrix();
                return true;
            }
        });
    }

    private void updateViewportMatrix() {
        viewportMatrix.reset();
        viewportMatrix.postTranslate(translateX, translateY);
        viewportMatrix.postScale(scaleFactor, scaleFactor);
        viewportMatrix.invert(inverseViewportMatrix);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Handle multi-touch zooming and panning
        boolean handled = scaleGestureDetector.onTouchEvent(event);
        if (!scaleGestureDetector.isInProgress()) {
            handled = gestureDetector.onTouchEvent(event) || handled;
        }

        // Handle specific tool inputs (e.g., stylus drawing)
        if (event.getToolType(0) == MotionEvent.TOOL_TYPE_STYLUS) {
            handleStylusEvent(event);
            handled = true;
        }
        
        return handled || super.onTouchEvent(event);
    }

    private com.example.mindcanvas.models.ScribbleObject currentScribble;

    private void handleStylusEvent(MotionEvent event) {
        // Map screen coordinates to world coordinates
        float[] pts = {event.getX(), event.getY()};
        inverseViewportMatrix.mapPoints(pts);
        float worldX = pts[0];
        float worldY = pts[1];
        float pressure = event.getPressure();

        int action = event.getActionMasked();
        
        if (action == MotionEvent.ACTION_DOWN) {
            // Check for node clicks first
            boolean nodeClicked = false;
            synchronized (treeLock) {
                // simple hit test against all visible objects
                List<CanvasObject> hitObjects = new ArrayList<>();
                // search with small rect
                quadTree.retrieve(hitObjects, new RectF(worldX-1, worldY-1, worldX+1, worldY+1));
                for (CanvasObject obj : hitObjects) {
                    if (obj instanceof MindMapNodeObject && obj.contains(worldX, worldY)) {
                        if (nodeClickListener != null) {
                            nodeClickListener.onNodeClicked((MindMapNodeObject) obj);
                            nodeClicked = true;
                            break;
                        }
                    }
                }
            }
            if (nodeClicked) {
                return; // Handled
            }
        }
        
        if (action == MotionEvent.ACTION_DOWN || currentScribble == null) {
            currentScribble = new com.example.mindcanvas.models.ScribbleObject();
            currentScribble.setX(0); // We're using world coordinates for strokes, so keep base x,y at 0
            currentScribble.setY(0);
            synchronized (treeLock) {
                quadTree.insert(currentScribble);
            }
        }

        // Add a simple stroke point. In a real app we'd collect multiple points per stroke.
        // This is a simplified 1-point stroke for demonstration of the event.
        float[] strokePts = {worldX, worldY, pressure, worldX + 1, worldY + 1, pressure}; 
        currentScribble.addStroke(new com.example.mindcanvas.models.Stroke(strokePts, Color.BLACK, pressure * 10f));

        if (repository != null) {
            repository.saveObjectDebounced(currentScribble);
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            currentScribble = null;
        }
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        if (repository != null) {
            repository.loadAllObjects(objects -> {
                synchronized (treeLock) {
                    quadTree.clear();
                    allObjectsMap.clear();
                    for (CanvasObject obj : objects) {
                        allObjectsMap.put(obj.getId(), obj);
                        if (obj instanceof com.example.mindcanvas.models.TodoObject) {
                            if (!((com.example.mindcanvas.models.TodoObject) obj).isOnCanvas()) {
                                continue;
                            }
                        }
                        quadTree.insert(obj);
                    }
                }
            });
        }
        isRunning = true;
        renderThread = new Thread(this);
        renderThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        // Handle surface changes if needed
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        boolean retry = true;
        isRunning = false;
        while (retry) {
            try {
                renderThread.join();
                retry = false;
            } catch (InterruptedException e) {
                // Retry
            }
        }
    }

    @Override
    public void run() {
        while (isRunning) {
            if (!surfaceHolder.getSurface().isValid()) {
                continue;
            }

            Canvas canvas = surfaceHolder.lockCanvas();
            if (canvas != null) {
                try {
                    // 1. Clear background
                    canvas.drawColor(Color.WHITE);

                    // 2. Apply viewport transform
                    canvas.save();
                    canvas.concat(viewportMatrix);

                    // 3. Draw objects
                    drawObjects(canvas);

                    canvas.restore();
                } finally {
                    surfaceHolder.unlockCanvasAndPost(canvas);
                }
            }
        }
    }

    private void drawObjects(Canvas canvas) {
        List<CanvasObject> visibleObjects = new ArrayList<>();
        
        // Calculate the visible bounds based on the inverse viewport matrix
        float[] corners = {0, 0, getWidth(), getHeight()};
        inverseViewportMatrix.mapPoints(corners);
        RectF viewBounds = new RectF(
            Math.min(corners[0], corners[2]),
            Math.min(corners[1], corners[3]),
            Math.max(corners[0], corners[2]),
            Math.max(corners[1], corners[3])
        );

        synchronized (treeLock) {
            quadTree.retrieve(visibleObjects, viewBounds);
        }
        
        android.graphics.Paint linePaint = new android.graphics.Paint();
        linePaint.setColor(android.graphics.Color.GRAY);
        linePaint.setStrokeWidth(4f);
        linePaint.setStyle(android.graphics.Paint.Style.STROKE);

        // Draw connections first so they appear behind nodes
        for (CanvasObject obj : visibleObjects) {
            if (obj instanceof MindMapNodeObject) {
                MindMapNodeObject node = (MindMapNodeObject) obj;
                if (node.getParentNodeId() != null) {
                    CanvasObject parent = allObjectsMap.get(node.getParentNodeId());
                    if (parent != null) {
                        float[] pts = {
                            node.getX() + node.getWidth()/2, node.getY() + node.getHeight()/2,
                            parent.getX() + parent.getWidth()/2, parent.getY() + parent.getHeight()/2
                        };
                        viewportMatrix.mapPoints(pts);
                        canvas.drawLine(pts[0], pts[1], pts[2], pts[3], linePaint);
                    }
                }
            }
        }

        for (CanvasObject obj : visibleObjects) {
            obj.draw(canvas, viewportMatrix);
        }
    }
    
    public void forceInsertObject(CanvasObject obj) {
        synchronized (treeLock) {
            quadTree.insert(obj);
            allObjectsMap.put(obj.getId(), obj);
        }
    }
}
