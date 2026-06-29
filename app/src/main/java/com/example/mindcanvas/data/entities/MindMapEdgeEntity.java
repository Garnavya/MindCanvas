package com.example.mindcanvas.data.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "mind_map_edges")
public class MindMapEdgeEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    
    public String parentNodeId;
    public String childNodeId;
}
