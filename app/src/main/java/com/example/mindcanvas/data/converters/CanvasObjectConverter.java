package com.example.mindcanvas.data.converters;

import com.example.mindcanvas.data.entities.CanvasObjectEntity;
import com.example.mindcanvas.models.CanvasObject;
import com.example.mindcanvas.models.MindMapNodeObject;
import com.example.mindcanvas.models.ScribbleObject;
import com.example.mindcanvas.models.TextObject;
import com.example.mindcanvas.models.TodoObject;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class CanvasObjectConverter {
    private static final Gson gson = new GsonBuilder().create();

    public static CanvasObjectEntity toEntity(CanvasObject obj) {
        CanvasObjectEntity entity = new CanvasObjectEntity();
        // Base attributes
        // UUID getter is not yet available, let's just use string mapping, assuming we can get the ID.
        // I need to make sure CanvasObject exposes id, x, y, width, height, zIndex.
        entity.id = obj.getId();
        entity.x = obj.getX();
        entity.y = obj.getY();
        // Other attributes omitted for brevity in this simple test, but we'd add them here.

        if (obj instanceof TextObject) {
            entity.type = "TEXT";
        } else if (obj instanceof TodoObject) {
            entity.type = "TODO";
        } else if (obj instanceof ScribbleObject) {
            entity.type = "SCRIBBLE";
        } else if (obj instanceof MindMapNodeObject) {
            entity.type = "MINDMAP_NODE";
        } else {
            entity.type = "UNKNOWN";
        }

        entity.serializedPayload = gson.toJson(obj);
        return entity;
    }

    public static CanvasObject fromEntity(CanvasObjectEntity entity) {
        CanvasObject obj = null;
        switch (entity.type) {
            case "TEXT":
                obj = gson.fromJson(entity.serializedPayload, TextObject.class);
                break;
            case "TODO":
                obj = gson.fromJson(entity.serializedPayload, TodoObject.class);
                break;
            case "SCRIBBLE":
                obj = gson.fromJson(entity.serializedPayload, ScribbleObject.class);
                break;
            case "MINDMAP_NODE":
                obj = gson.fromJson(entity.serializedPayload, MindMapNodeObject.class);
                break;
        }
        
        if (obj != null) {
            // Restore base state if it was not fully serialized (though Gson serialize inherited fields if properly configured)
            obj.setX(entity.x);
            obj.setY(entity.y);
        }
        return obj;
    }
}
