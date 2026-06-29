package com.example.mindcanvas.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.mindcanvas.data.entities.MindMapEdgeEntity;
import com.example.mindcanvas.data.entities.PdfSpanReferenceEntity;
import java.util.List;

@Dao
public interface MindMapDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertEdge(MindMapEdgeEntity entity);

    @Query("SELECT * FROM mind_map_edges")
    List<MindMapEdgeEntity> getAllEdges();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertSpanRef(PdfSpanReferenceEntity entity);

    @Query("SELECT * FROM pdf_span_references WHERE nodeId = :nodeId")
    PdfSpanReferenceEntity getSpanRefForNode(String nodeId);
}
