package com.example.mindcanvas.data.entities;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "pdf_documents")
public class PdfDocumentEntity {
    @PrimaryKey
    @NonNull
    public String hash = "";
    
    public String filePath;
    public String title;
    public long addedTimestamp;
}
