package com.example.mindcanvas.data.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pdf_span_references")
public class PdfSpanReferenceEntity {
    @PrimaryKey
    @NonNull
    public String id = "";
    
    public String nodeId; // Foreign Key to canvas_objects
    public String pdfHash;
    public int pageNumber;
    public String boundingBoxesJson;
}
