package com.example.lab6_iot;

import android.graphics.Color;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import com.example.lab6_iot.Data.Task;
import com.example.lab6_iot.databinding.FragmentSummaryBinding;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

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

        setupPieChart();
        loadSummary();

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupPieChart() {
        binding.pieChart.setUsePercentValues(true);
        binding.pieChart.getDescription().setEnabled(false);
        binding.pieChart.setExtraOffsets(5, 10, 5, 5);
        binding.pieChart.setDragDecelerationFrictionCoef(0.95f);
        binding.pieChart.setDrawHoleEnabled(true);
        binding.pieChart.setHoleColor(Color.WHITE);
        binding.pieChart.setTransparentCircleRadius(61f);
        binding.pieChart.getLegend().setEnabled(false);
        binding.pieChart.setEntryLabelColor(Color.BLACK);
    }

    private void loadSummary() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            if (binding != null) {
                binding.textSummary.setText("No hay usuario autenticado.");
            }
            return;
        }
        String userId = currentUser.getUid();

        db.collection("tasks")
                .whereEqualTo("userId", userId)
                .addSnapshotListener((snapshots, e) -> {
                    if (binding == null || getContext() == null) {
                        return;
                    }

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
                    updatePieChart(completedTasks, pendingTasks);
                });
    }

    private void updatePieChart(int completed, int pending) {
        if (binding == null || getContext() == null) {
            return;
        }

        if (completed == 0 && pending == 0) {
            binding.pieChart.setVisibility(View.GONE);
            return;
        }

        binding.pieChart.setVisibility(View.VISIBLE);

        List<PieEntry> entries = new ArrayList<>();
        if (completed > 0) {
            entries.add(new PieEntry(completed, "Completadas"));
        }
        if (pending > 0) {
            entries.add(new PieEntry(pending, "Pendientes"));
        }

        PieDataSet dataSet = new PieDataSet(entries, "Resumen de Tareas");
        dataSet.setSliceSpace(3f);
        dataSet.setSelectionShift(5f);

        ArrayList<Integer> colors = new ArrayList<>();
        colors.add(ContextCompat.getColor(getContext(), android.R.color.holo_green_light));
        colors.add(ContextCompat.getColor(getContext(), android.R.color.holo_orange_light));
        dataSet.setColors(colors);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(binding.pieChart));
        data.setValueTextSize(12f);
        data.setValueTextColor(Color.BLACK);

        binding.pieChart.setData(data);
        binding.pieChart.invalidate(); // Refresh chart
    }
}
