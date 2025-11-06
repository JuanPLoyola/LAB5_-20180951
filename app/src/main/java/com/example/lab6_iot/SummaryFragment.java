package com.example.lab6_iot;

import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import com.example.lab6_iot.Data.Task;
import com.example.lab6_iot.databinding.FragmentSummaryBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class SummaryFragment extends Fragment {
    private static final String TAG = "SummaryFragment";
    private FragmentSummaryBinding binding;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSummaryBinding.inflate(inflater, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        loadSummary();

        return binding.getRoot();
    }

    private void loadSummary() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            binding.textSummary.setText("No hay usuario autenticado.");
            return;
        }
        String userId = currentUser.getUid();

        db.collection("tasks")
                .whereEqualTo("userId", userId)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.w(TAG, "Error al cargar el resumen de tareas.", e);
                        binding.textSummary.setText("Error al cargar el resumen.");
                        return;
                    }

                    int totalTasks = 0;
                    int completedTasks = 0;
                    long currentTime = System.currentTimeMillis();
                    int overdueTasks = 0;

                    if (snapshots != null) {
                        totalTasks = snapshots.size();
                        for (QueryDocumentSnapshot doc : snapshots) {
                            Task task = doc.toObject(Task.class);
                            if (task.isCompletada()) {
                                completedTasks++;
                            }
                            if (!task.isCompletada() && task.getFechaLimite() < currentTime) {
                                overdueTasks++;
                            }
                        }
                    }

                    int pendingTasks = totalTasks - completedTasks;

                    String summary = "Resumen de Tareas:\n\n" +
                            "Total de tareas: " + totalTasks + "\n" +
                            "Tareas completadas: " + completedTasks + "\n" +
                            "Tareas pendientes: " + pendingTasks + "\n" +
                            "Tareas vencidas: " + overdueTasks;

                    binding.textSummary.setText(summary);
                });
    }
}
