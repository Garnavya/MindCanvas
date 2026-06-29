package com.example.mindcanvas.data;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import com.example.mindcanvas.data.converters.CanvasObjectConverter;
import com.example.mindcanvas.data.dao.CanvasDao;
import com.example.mindcanvas.data.db.AppDatabase;
import com.example.mindcanvas.data.entities.CanvasObjectEntity;
import com.example.mindcanvas.models.CanvasObject;
import com.example.mindcanvas.models.MindMapNodeObject;
import com.example.mindcanvas.models.PdfSpanReference;
import com.example.mindcanvas.models.ScribbleObject;
import com.example.mindcanvas.models.Stroke;
import com.example.mindcanvas.models.TextObject;
import com.example.mindcanvas.models.TodoObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 32)
public class DbVerificationTest {

    private AppDatabase db;
    private CanvasDao canvasDao;

    @Before
    public void createDb() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        canvasDao = db.canvasDao();
    }

    @After
    public void closeDb() {
        db.close();
    }

    @Test
    public void testRoundTripSerialization() {
        // 1. Create dummy instances
        TextObject textObj = new TextObject("Hello World");
        textObj.setX(10f);
        textObj.setY(20f);

        TodoObject todoObj = new TodoObject("Buy groceries");
        todoObj.toggleCompleted();
        todoObj.setX(30f);
        todoObj.setY(40f);

        ScribbleObject scribbleObj = new ScribbleObject();
        float[] pts = {1f, 1f, 1f, 2f, 2f, 1f};
        scribbleObj.addStroke(new Stroke(pts, 0xFF0000, 5f));
        scribbleObj.setX(50f);
        scribbleObj.setY(60f);

        PdfSpanReference ref = new PdfSpanReference("hash123", 1, Collections.emptyList(), "Some pdf text");
        MindMapNodeObject nodeObj = new MindMapNodeObject("Node", ref, null);
        nodeObj.setX(70f);
        nodeObj.setY(80f);

        // 2. Convert to Entities and Save
        canvasDao.insert(CanvasObjectConverter.toEntity(textObj));
        canvasDao.insert(CanvasObjectConverter.toEntity(todoObj));
        canvasDao.insert(CanvasObjectConverter.toEntity(scribbleObj));
        canvasDao.insert(CanvasObjectConverter.toEntity(nodeObj));

        // 3. Verify they were saved
        assertEquals(4, canvasDao.getAll().size());

        // 4. Load and convert back
        CanvasObjectEntity textEntity = canvasDao.getById(textObj.getId());
        CanvasObject loadedText = CanvasObjectConverter.fromEntity(textEntity);
        assertNotNull(loadedText);
        assertTrue(loadedText instanceof TextObject);
        assertEquals(10f, loadedText.getX(), 0.001);
        assertEquals(20f, loadedText.getY(), 0.001);
        
        CanvasObjectEntity todoEntity = canvasDao.getById(todoObj.getId());
        CanvasObject loadedTodo = CanvasObjectConverter.fromEntity(todoEntity);
        assertTrue(loadedTodo instanceof TodoObject);
        assertEquals(30f, loadedTodo.getX(), 0.001);

        CanvasObjectEntity scribbleEntity = canvasDao.getById(scribbleObj.getId());
        CanvasObject loadedScribble = CanvasObjectConverter.fromEntity(scribbleEntity);
        assertTrue(loadedScribble instanceof ScribbleObject);
        assertEquals(50f, loadedScribble.getX(), 0.001);

        CanvasObjectEntity nodeEntity = canvasDao.getById(nodeObj.getId());
        CanvasObject loadedNode = CanvasObjectConverter.fromEntity(nodeEntity);
        assertTrue(loadedNode instanceof MindMapNodeObject);
        assertEquals(70f, loadedNode.getX(), 0.001);
        
        // Ensure child fields survived
        MindMapNodeObject recoveredNode = (MindMapNodeObject) loadedNode;
        assertEquals("hash123", recoveredNode.getSourceRef().pdfDocumentHash);
    }
}
