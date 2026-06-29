package com.example.mindcanvas;

import android.content.ClipData;
import android.content.ClipDescription;
import android.os.Bundle;
import android.view.DragEvent;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;
import com.example.mindcanvas.canvas.InfiniteCanvasSurfaceView;
import com.example.mindcanvas.data.db.AppDatabase;
import com.example.mindcanvas.data.repository.CanvasRepository;
import com.example.mindcanvas.models.CanvasObject;
import com.example.mindcanvas.models.TodoObject;
import com.example.mindcanvas.ui.TodoAdapter;
import com.tomroush.pdfbox.android.PDFBoxResourceLoader;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private AppDatabase db;
    private CanvasRepository canvasRepository;
    private TodoAdapter todoAdapter;
    private List<TodoObject> allTodos = new ArrayList<>();
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        // Initialize PDFBox
        PDFBoxResourceLoader.init(getApplicationContext());

        // Initialize Room DB
        db = Room.databaseBuilder(getApplicationContext(),
                AppDatabase.class, "mindcanvas-db").build();
        canvasRepository = new CanvasRepository(db.canvasDao());

        // Wire to canvas
        InfiniteCanvasSurfaceView canvasView = findViewById(R.id.infinite_canvas);
        if (canvasView != null) {
            canvasView.setRepository(canvasRepository);
            
            Button btnToggle = findViewById(R.id.btn_toggle_tool);
            btnToggle.setOnClickListener(v -> {
                if (canvasView.getCurrentTool() == InfiniteCanvasSurfaceView.ToolType.PAN) {
                    canvasView.setCurrentTool(InfiniteCanvasSurfaceView.ToolType.DRAW);
                    btnToggle.setText("Tool: Draw");
                } else {
                    canvasView.setCurrentTool(InfiniteCanvasSurfaceView.ToolType.PAN);
                    btnToggle.setText("Tool: Pan");
                }
            });
            
            findViewById(R.id.btn_undo).setOnClickListener(v -> canvasRepository.undo());
            findViewById(R.id.btn_redo).setOnClickListener(v -> canvasRepository.redo());
            
            canvasRepository.setCanvasRefreshListener(() -> {
                // Need to reload all objects into quadtree when undo/redo happens
                loadObjectsFromDb();
            });

            // Set up drag listener for dropping Todos on the canvas
            canvasView.setOnDragListener((v, event) -> {
                switch (event.getAction()) {
                    case DragEvent.ACTION_DRAG_STARTED:
                        return event.getClipDescription().hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN);
                    case DragEvent.ACTION_DROP:
                        ClipData.Item item = event.getClipData().getItemAt(0);
                        String todoId = item.getText().toString();
                        
                        // Find the todo and mark it as on canvas
                        for (TodoObject todo : allTodos) {
                            if (todo.getId().equals(todoId)) {
                                todo.setOnCanvas(true);
                                // A real app would map event.getX()/getY() through inverseViewportMatrix
                                // For now, just set basic coordinates for demo
                                todo.setX(event.getX());
                                todo.setY(event.getY());
                                canvasRepository.saveObjectDebounced(todo);
                                // The canvas will pick it up on next draw or we can force insert
                                canvasView.forceInsertObject(todo);
                                break;
                            }
                        }
                return true;
            });
            
            // Set up node click listener to show context and create children
            canvasView.setOnNodeClickListener(node -> {
                // Navigate the PDF Viewer
                if (pdfViewer != null && node.getSourceRef() != null) {
                    pdfViewer.showPage(node.getSourceRef().pageNumber - 1);
                    pdfViewer.highlightSourceBounds(node.getSourceRef().normalizedBoundingBoxes);
                }

                runOnUiThread(() -> {
                    android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_node_context, null);
                    android.widget.TextView contextText = dialogView.findViewById(R.id.node_context_text);
                    Button btnCreateChild = dialogView.findViewById(R.id.btn_create_child_node);
                    
                    contextText.setText(node.getSourceRef().extractedText);
                    
                    androidx.appcompat.app.AlertDialog dialog = new androidx.appcompat.app.AlertDialog.Builder(MainActivity.this)
                            .setView(dialogView)
                            .create();
                            
                    btnCreateChild.setOnClickListener(btnV -> {
                        int start = contextText.getSelectionStart();
                        int end = contextText.getSelectionEnd();
                        
                        if (start != -1 && end != -1 && start != end) {
                            String selectedText = contextText.getText().toString().substring(Math.min(start, end), Math.max(start, end));
                            
                            com.example.mindcanvas.models.MindMapNodeObject childNode = 
                                new com.example.mindcanvas.models.MindMapNodeObject(selectedText, node.getSourceRef(), node.getId());
                                
                            // Place slightly offset from parent
                            childNode.setX(node.getX() + 100f);
                            childNode.setY(node.getY() + 150f);
                            
                            canvasRepository.saveObjectDebounced(childNode);
                            canvasView.forceInsertObject(childNode);
                            dialog.dismiss();
                        } else {
                            android.widget.Toast.makeText(MainActivity.this, "Please select text first", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    });
                    
                    dialog.show();
                });
            });
        }

        // Wire to PDF viewer
        com.example.mindcanvas.pdf.PdfViewerLayout pdfViewer = findViewById(R.id.pdf_viewer);
        if (pdfViewer != null) {
            pdfViewer.setOnPromoteListener((words, pdfPath, pageNumber) -> {
                if (words.isEmpty()) return;
                
                // Combine words into extracted text
                StringBuilder sb = new StringBuilder();
                List<android.graphics.RectF> boundingBoxes = new ArrayList<>();
                for (com.example.mindcanvas.pdf.ExtractedWordBox wb : words) {
                    sb.append(wb.word).append(" ");
                    boundingBoxes.add(wb.boundingBox); // Already normalized to PDF coordinates!
                }
                
                String extractedText = sb.toString().trim();
                
                // Create a candidate reference
                com.example.mindcanvas.models.PdfSpanReference candidateSpan = 
                    new com.example.mindcanvas.models.PdfSpanReference(pdfPath, pageNumber, boundingBoxes, extractedText);
                    
                // Create root MindMapNodeObject
                com.example.mindcanvas.models.MindMapNodeObject node = 
                    new com.example.mindcanvas.models.MindMapNodeObject(extractedText, candidateSpan, null);
                
                // Place it in the center of the viewport (hardcoded to 500,500 for demo)
                node.setX(500f);
                node.setY(500f);
                
                canvasRepository.saveObjectDebounced(node);
                canvasView.forceInsertObject(node);
                
                android.widget.Toast.makeText(this, "Node created on canvas!", android.widget.Toast.LENGTH_SHORT).show();
            });
        }

        setupTodoList();
        loadTodosFromDb();
    }

    private void setupTodoList() {
        RecyclerView rv = findViewById(R.id.todo_recycler_view);
        rv.setLayoutManager(new LinearLayoutManager(this));
        todoAdapter = new TodoAdapter(new TodoAdapter.TodoInteractionListener() {
            @Override
            public void onTodoChanged(TodoObject todo) {
                canvasRepository.saveObjectDebounced(todo);
                // The canvas will redraw and show the updated state if it's on canvas
            }

            @Override
            public void onTodoDeleted(TodoObject todo) {
                // To be implemented: delete from DB and canvas
            }

            @Override
            public void onTodoDragStart(View view, TodoObject todo) {
                ClipData.Item item = new ClipData.Item(todo.getId());
                ClipData dragData = new ClipData("Todo", new String[]{ClipDescription.MIMETYPE_TEXT_PLAIN}, item);
                View.DragShadowBuilder myShadow = new View.DragShadowBuilder(view);
                view.startDragAndDrop(dragData, myShadow, null, 0);
            }
        });
        rv.setAdapter(todoAdapter);

        // Add swipe to delete and drag to reorder within list
        androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback touchHelperCallback = new androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(
            androidx.recyclerview.widget.ItemTouchHelper.UP | androidx.recyclerview.widget.ItemTouchHelper.DOWN, 
            androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT) {
            
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                todoAdapter.moveItem(viewHolder.getAdapterPosition(), target.getAdapterPosition());
                return true;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                TodoObject deleted = allTodos.remove(pos);
                todoAdapter.notifyItemRemoved(pos);
                // Real app: Delete from DB
            }
        };
        new androidx.recyclerview.widget.ItemTouchHelper(touchHelperCallback).attachToRecyclerView(rv);

        Button btnAdd = findViewById(R.id.btn_add_todo);
        btnAdd.setOnClickListener(v -> {
            TodoObject newTodo = new TodoObject("New Task");
            allTodos.add(newTodo);
            todoAdapter.setTodos(allTodos);
            canvasRepository.saveObjectDebounced(newTodo);
        });
    }
    
    private void loadObjectsFromDb() {
        canvasRepository.loadAllObjects(objects -> {
            // Re-initialize quadTree with objects
            InfiniteCanvasSurfaceView canvasView = findViewById(R.id.canvas_surface);
            if (canvasView != null) {
                canvasView.surfaceCreated(canvasView.getHolder());
            }
        });
    }

    private void loadTodosFromDb() {
        canvasRepository.loadAllObjects(objects -> {
            allTodos.clear();
            for (CanvasObject obj : objects) {
                if (obj instanceof TodoObject) {
                    allTodos.add((TodoObject) obj);
                }
            }
            todoAdapter.setTodos(allTodos);
        });
    }
}
