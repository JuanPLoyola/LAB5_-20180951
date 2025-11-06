package com.example.lab6_iot;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import com.example.lab6_iot.Data.Task;
import com.example.lab6_iot.databinding.FragmentTasksBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class TasksFragment extends Fragment implements TasksAdapter.OnItemClickListener {
    private static final String TAG = "TasksFragment";
    private FragmentTasksBinding binding;
    private FirebaseFirestore db;
    private CollectionReference tasksCollection;
    private FirebaseAuth mAuth;

    private List<Task> taskList;
    private TasksAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentTasksBinding.inflate(inflater, container, false);

        db = FirebaseFirestore.getInstance();
        tasksCollection = db.collection("tasks");
        mAuth = FirebaseAuth.getInstance();

        setupRecyclerView();
        loadTasks();

        binding.fabAddTask.setOnClickListener(v -> showTaskDialog(null));

        return binding.getRoot();
    }

    private void setupRecyclerView() {
        taskList = new ArrayList<>();
        adapter = new TasksAdapter(taskList, this);
        binding.recyclerViewTasks.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerViewTasks.setAdapter(adapter);
    }

    private void loadTasks() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.w(TAG, "No hay usuario autenticado para cargar tareas.");
            return;
        }
        String userId = currentUser.getUid();

        Log.d(TAG, "Iniciando la carga de tareas desde Firestore para el usuario: " + userId);
        tasksCollection.whereEqualTo("userId", userId).addSnapshotListener((snapshots, e) -> {
            if (e != null) {
                Log.w(TAG, "Error al escuchar los cambios.", e);
                return;
            }

            taskList.clear();
            for (QueryDocumentSnapshot doc : snapshots) {
                Task task = doc.toObject(Task.class);
                task.setId(doc.getId());
                taskList.add(task);
            }
            adapter.notifyDataSetChanged();
            Log.d(TAG, "Lista de tareas actualizada desde Firestore. Tamaño: " + taskList.size());
        });
    }

    private void showTaskDialog(final Task task) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        LayoutInflater inflater = requireActivity().getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_task, null);
        builder.setView(dialogView);

        final EditText editTextTitle = dialogView.findViewById(R.id.editTextTitle);
        final EditText editTextDescription = dialogView.findViewById(R.id.editTextDescription);
        final EditText editTextDueDate = dialogView.findViewById(R.id.editTextDueDate);
        final Calendar calendar = Calendar.getInstance();

        editTextDueDate.setOnClickListener(v -> {
            DatePickerDialog datePickerDialog = new DatePickerDialog(getContext(), (view, year, month, dayOfMonth) -> {
                calendar.set(year, month, dayOfMonth);
                editTextDueDate.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
            datePickerDialog.show();
        });

        if (task != null) {
            builder.setTitle("Editar Tarea");
            editTextTitle.setText(task.getTitulo());
            editTextDescription.setText(task.getDescripcion());
            calendar.setTimeInMillis(task.getFechaLimite());
            editTextDueDate.setText(android.text.format.DateFormat.format("dd/MM/yyyy", new java.util.Date(task.getFechaLimite())));
        } else {
            builder.setTitle("Nueva Tarea");
        }

        builder.setPositiveButton(task == null ? "Guardar" : "Actualizar", (dialog, which) -> {
            String title = editTextTitle.getText().toString();
            String description = editTextDescription.getText().toString();

            if (title.isEmpty()) {
                Toast.makeText(getContext(), "El título no puede estar vacío", Toast.LENGTH_SHORT).show();
                return;
            }

            FirebaseUser currentUser = mAuth.getCurrentUser();
            if (currentUser == null) {
                Toast.makeText(getContext(), "No estás autenticado", Toast.LENGTH_SHORT).show();
                return;
            }
            String userId = currentUser.getUid();

            Task taskToSave = new Task(null, title, description, calendar.getTimeInMillis(), false, userId);

            if (task == null) { // Nueva tarea
                 Log.d(TAG, "Intentando guardar nueva tarea en Firestore | Título: " + title);
                tasksCollection.add(taskToSave)
                        .addOnSuccessListener(documentReference -> {
                            Log.d(TAG, "¡Éxito! Tarea guardada con ID: " + documentReference.getId());
                            Toast.makeText(getContext(), "Tarea guardada", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error al guardar la tarea en Firestore", e);
                            Toast.makeText(getContext(), "Error al guardar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
            } else { // Actualizar tarea
                Log.d(TAG, "Intentando actualizar tarea con ID: " + task.getId());
                taskToSave.setId(task.getId());
                tasksCollection.document(task.getId()).set(taskToSave)
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "¡Éxito! Tarea actualizada correctamente.");
                            Toast.makeText(getContext(), "Tarea actualizada", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error al actualizar la tarea", e);
                            Toast.makeText(getContext(), "Error al actualizar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
            }
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    @Override
    public void onItemClick(Task task) {
        final CharSequence[] options = {"Editar", "Eliminar", "Marcar como completada", "Cancelar"};

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("Opciones de Tarea");
        builder.setItems(options, (dialog, item) -> {
            if (options[item].equals("Editar")) {
                showTaskDialog(task);
            } else if (options[item].equals("Eliminar")) {
                showDeleteConfirmationDialog(task);
            } else if (options[item].equals("Marcar como completada")) {
                 task.setCompletada(!task.isCompletada()); // Cambiar estado
                tasksCollection.document(task.getId()).set(task)
                        .addOnSuccessListener(aVoid -> Log.d(TAG, "Estado de la tarea actualizado."))
                        .addOnFailureListener(e -> Log.w(TAG, "Error al actualizar estado.", e));
            } else if (options[item].equals("Cancelar")) {
                dialog.dismiss();
            }
        });
        builder.show();
    }

    private void showDeleteConfirmationDialog(final Task task) {
        new AlertDialog.Builder(getContext())
                .setTitle("Confirmar Eliminación")
                .setMessage("¿Estás seguro de que deseas eliminar esta tarea?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    tasksCollection.document(task.getId()).delete()
                            .addOnSuccessListener(aVoid -> {
                                Log.d(TAG, "Tarea eliminada con éxito.");
                                Toast.makeText(getContext(), "Tarea eliminada", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Error al eliminar la tarea", e);
                                Toast.makeText(getContext(), "Error al eliminar", Toast.LENGTH_SHORT).show();
                            });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
