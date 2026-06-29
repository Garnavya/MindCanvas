package com.example.mindcanvas.data.db;

import androidx.room.Database;
import androidx.room.RoomDatabase;
import com.example.mindcanvas.data.dao.CanvasDao;
import com.example.mindcanvas.data.dao.MindMapDao;
import com.example.mindcanvas.data.dao.PdfDao;
import com.example.mindcanvas.data.entities.CanvasObjectEntity;
import com.example.mindcanvas.data.entities.MindMapEdgeEntity;
import com.example.mindcanvas.data.entities.PdfDocumentEntity;
import com.example.mindcanvas.data.entities.PdfSpanReferenceEntity;

@Database(entities = {
        PdfDocumentEntity.class,
        CanvasObjectEntity.class,
        MindMapEdgeEntity.class,
        PdfSpanReferenceEntity.class
}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract CanvasDao canvasDao();
    public abstract PdfDao pdfDao();
    public abstract MindMapDao mindMapDao();
}
