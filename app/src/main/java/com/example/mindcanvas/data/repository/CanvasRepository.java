package com.example.mindcanvas.data.repository;

import android.os.Handler;
import android.os.Looper;
import com.example.mindcanvas.data.converters.CanvasObjectConverter;
import com.example.mindcanvas.data.dao.CanvasDao;
import com.example.mindcanvas.data.entities.CanvasObjectEntity;
import com.example.mindcanvas.models.CanvasObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CanvasRepository {
    private final CanvasDao canvasDao;
    private final ExecutorService executorService;
    private final Handler mainHandler;
    
    // Simple debounce logic
    private Runnable pendingSaveTask;
    private final List<CanvasObject> objectsToSave;
    
    // Undo / Redo Stacks
    private final Stack<UndoAction> undoStack = new Stack<>();
    private final Stack<UndoAction> redoStack = new Stack<>();
    
    public enum ActionType {
        ADD, MODIFY, DELETE
    }

    public static class UndoAction {
        public ActionType type;
        public CanvasObject oldState;
        public CanvasObject newState;
        
        public UndoAction(ActionType type, CanvasObject oldState, CanvasObject newState) {
            this.type = type;
            this.oldState = oldState;
            this.newState = newState;
        }
    }

    public CanvasRepository(CanvasDao canvasDao) {
        this.canvasDao = canvasDao;
        this.executorService = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.objectsToSave = new ArrayList<>();
    }

    public void saveObjectDebounced(CanvasObject obj) {
        saveObjectDebounced(obj, true);
    }
    
    public void saveObjectDebounced(CanvasObject obj, boolean recordUndo) {
        if (recordUndo) {
            // In a real app we'd deep copy obj. For demo, we assume obj is the new state.
            // A more robust approach requires cloning to capture true 'oldState' vs 'newState'.
            // Here we just record an ADD/MODIFY action (treating as MODIFY for simplicity).
            undoStack.push(new UndoAction(ActionType.MODIFY, null, obj));
            redoStack.clear();
        }

        synchronized (objectsToSave) {
            // Update or add
            boolean found = false;
            for (int i = 0; i < objectsToSave.size(); i++) {
                if (objectsToSave.get(i).getId().equals(obj.getId())) {
                    objectsToSave.set(i, obj);
                    found = true;
                    break;
                }
            }
            if (!found) {
                objectsToSave.add(obj);
            }
        }

        if (pendingSaveTask != null) {
            mainHandler.removeCallbacks(pendingSaveTask);
        }

        pendingSaveTask = () -> {
            List<CanvasObject> toSaveNow;
            synchronized (objectsToSave) {
                toSaveNow = new ArrayList<>(objectsToSave);
                objectsToSave.clear();
            }
            
            executorService.execute(() -> {
                List<CanvasObjectEntity> entities = new ArrayList<>();
                for (CanvasObject canvasObject : toSaveNow) {
                    entities.add(CanvasObjectConverter.toEntity(canvasObject));
                }
                canvasDao.insertAll(entities);
            });
        };
        
        mainHandler.postDelayed(pendingSaveTask, 1000); // 1 second debounce
    }

    public interface LoadCallback {
        void onLoaded(List<CanvasObject> objects);
    }

    public void loadAllObjects(LoadCallback callback) {
        executorService.execute(() -> {
            List<CanvasObjectEntity> entities = canvasDao.getAll();
            List<CanvasObject> objects = new ArrayList<>();
            for (CanvasObjectEntity entity : entities) {
                CanvasObject obj = CanvasObjectConverter.fromEntity(entity);
                if (obj != null) {
                    objects.add(obj);
                }
            }
            mainHandler.post(() -> callback.onLoaded(objects));
        });
    }
    
    // UI callbacks for canvas refresh
    public interface CanvasRefreshListener {
        void onRefreshRequested();
    }
    private CanvasRefreshListener refreshListener;
    
    public void setCanvasRefreshListener(CanvasRefreshListener listener) {
        this.refreshListener = listener;
    }
    
    public void undo() {
        if (!undoStack.isEmpty()) {
            UndoAction action = undoStack.pop();
            redoStack.push(action);
            
            // Revert action logic... (simplified)
            // If it was a MODIFY, we'd restore oldState. Since we only have newState in this demo,
            // we simulate undo by removing the object.
            executorService.execute(() -> {
                if (action.newState != null) {
                    canvasDao.delete(CanvasObjectConverter.toEntity(action.newState));
                }
                if (refreshListener != null) {
                    mainHandler.post(() -> refreshListener.onRefreshRequested());
                }
            });
        }
    }
    
    public void redo() {
        if (!redoStack.isEmpty()) {
            UndoAction action = redoStack.pop();
            undoStack.push(action);
            
            // Reapply action logic
            if (action.newState != null) {
                saveObjectDebounced(action.newState, false);
            }
            if (refreshListener != null) {
                mainHandler.post(() -> refreshListener.onRefreshRequested());
            }
        }
    }
}
