package com.example.mindcanvas.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.mindcanvas.R;
import com.example.mindcanvas.models.TodoObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TodoAdapter extends RecyclerView.Adapter<TodoAdapter.TodoViewHolder> {

    private List<TodoObject> todoList = new ArrayList<>();
    private final TodoInteractionListener listener;

    public interface TodoInteractionListener {
        void onTodoChanged(TodoObject todo);
        void onTodoDeleted(TodoObject todo);
        void onTodoDragStart(View view, TodoObject todo);
    }

    public TodoAdapter(TodoInteractionListener listener) {
        this.listener = listener;
    }

    public void setTodos(List<TodoObject> todos) {
        this.todoList = new ArrayList<>(todos);
        notifyDataSetChanged();
    }

    public void addTodo(TodoObject todo) {
        todoList.add(todo);
        notifyItemInserted(todoList.size() - 1);
        listener.onTodoChanged(todo);
    }

    public void moveItem(int fromPosition, int toPosition) {
        if (fromPosition < toPosition) {
            for (int i = fromPosition; i < toPosition; i++) {
                Collections.swap(todoList, i, i + 1);
            }
        } else {
            for (int i = fromPosition; i > toPosition; i--) {
                Collections.swap(todoList, i, i - 1);
            }
        }
        notifyItemMoved(fromPosition, toPosition);
        // Note: In a real app we'd save the new order indices to Room here
    }

    @NonNull
    @Override
    public TodoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_todo, parent, false);
        return new TodoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TodoViewHolder holder, int position) {
        TodoObject todo = todoList.get(position);
        holder.bind(todo);
    }

    @Override
    public int getItemCount() {
        return todoList.size();
    }

    class TodoViewHolder extends RecyclerView.ViewHolder {
        CheckBox checkBox;
        EditText editText;
        ImageView dragHandle;

        public TodoViewHolder(@NonNull View itemView) {
            super(itemView);
            checkBox = itemView.findViewById(R.id.todo_checkbox);
            editText = itemView.findViewById(R.id.todo_text);
            dragHandle = itemView.findViewById(R.id.todo_drag_handle);

            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    TodoObject todo = todoList.get(pos);
                    todo.setCompleted(isChecked);
                    listener.onTodoChanged(todo);
                }
            });

            editText.setOnFocusChangeListener((v, hasFocus) -> {
                if (!hasFocus) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        TodoObject todo = todoList.get(pos);
                        todo.setText(editText.getText().toString());
                        listener.onTodoChanged(todo);
                    }
                }
            });
            
            dragHandle.setOnLongClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    listener.onTodoDragStart(itemView, todoList.get(pos));
                }
                return true;
            });
        }

        public void bind(TodoObject todo) {
            // Unregister listener to prevent false fires during bind
            checkBox.setOnCheckedChangeListener(null);
            checkBox.setChecked(todo.isCompleted());
            editText.setText(todo.getText());
            
            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    TodoObject t = todoList.get(pos);
                    t.setCompleted(isChecked);
                    listener.onTodoChanged(t);
                }
            });
        }
    }
}
