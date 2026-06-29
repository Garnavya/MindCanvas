package com.example.mindcanvas.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.mindcanvas.data.entities.PdfDocumentEntity;
import java.util.List;

@Dao
public interface PdfDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(PdfDocumentEntity entity);

    @Query("SELECT * FROM pdf_documents")
    List<PdfDocumentEntity> getAll();

    @Query("SELECT * FROM pdf_documents WHERE hash = :hash")
    PdfDocumentEntity getByHash(String hash);
}
