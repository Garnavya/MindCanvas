package com.example.mindcanvas.data.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "canvas_objects")
public class CanvasObjectEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    
    public String type; // TEXT, TODO, SCRIBBLE, MINDMAP_NODE
    public float x;
    public float y;
    public float width;
    public float height;
    public int zIndex;
    
    public String serializedPayload; // JSON string for specific data
}
