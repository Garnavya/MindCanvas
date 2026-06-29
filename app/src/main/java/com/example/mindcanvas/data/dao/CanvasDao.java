package com.example.mindcanvas.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.example.mindcanvas.data.entities.CanvasObjectEntity;
import java.util.List;

@Dao
public interface CanvasDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(CanvasObjectEntity entity);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<CanvasObjectEntity> entities);

    @Update
    void update(CanvasObjectEntity entity);

    @Query("SELECT * FROM canvas_objects")
    List<CanvasObjectEntity> getAll();

    @Query("SELECT * FROM canvas_objects WHERE id = :id")
    CanvasObjectEntity getById(String id);

    @Query("DELETE FROM canvas_objects WHERE id = :id")
    void deleteById(String id);
    
    @Query("DELETE FROM canvas_objects")
    void deleteAll();
}
