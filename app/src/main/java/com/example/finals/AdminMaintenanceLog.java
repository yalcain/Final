package com.example.finals;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;

public class AdminMaintenanceLog extends AppCompatActivity {

    ListView lvMaintenance;
    ProgressBar progressBar;

    DatabaseReference maintenanceRef;
    ArrayList<String> displayList = new ArrayList<>();
    ArrayList<String> keysList = new ArrayList<>();
    ArrayList<String> statusList = new ArrayList<>();

    ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_maintenance_log);

        maintenanceRef = FirebaseDatabase.getInstance().getReference("maintenance_requests");

        lvMaintenance = findViewById(R.id.lvMaintenance);
        progressBar   = findViewById(R.id.progressBarAdminMain);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        lvMaintenance.setAdapter(adapter);

        lvMaintenance.setOnItemClickListener((parent, view, position, id) -> {
            if (keysList.isEmpty() || position >= keysList.size()) return;

            String selectedKey = keysList.get(position);
            String currentStatus = statusList.get(position);

            showUpdateStatusDialog(selectedKey, currentStatus);
        });

        loadAllTenantRequests();
    }

    private void loadAllTenantRequests() {
        progressBar.setVisibility(View.VISIBLE);

        maintenanceRef.orderByChild("timestamp").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                displayList.clear();
                keysList.clear();
                statusList.clear();

                if (dataSnapshot.exists()) {
                    ArrayList<String> tempDisplay = new ArrayList<>();
                    ArrayList<String> tempKeys = new ArrayList<>();
                    ArrayList<String> tempStatus = new ArrayList<>();

                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        Object tenantIdObj = snapshot.child("users").getValue();
                        String tenantId = (tenantIdObj != null) ? tenantIdObj.toString() : "Unknown";

                        String issue = snapshot.child("issue").getValue(String.class);
                        String category = snapshot.child("category").getValue(String.class);
                        String priority = snapshot.child("priority").getValue(String.class);
                        String status = snapshot.child("status").getValue(String.class);
                        String date = snapshot.child("date_created").getValue(String.class);
                        if (status == null) status = "Pending";

                        String row =
                                "👤 Tenant ID: " + tenantId +
                                        "\nIssue:     " + issue +
                                        "\nCategory:  " + category +
                                        "\nPriority:  " + priority +
                                        "\nDate:      " + date +
                                        "\nStatus:    " + status.toUpperCase();

                        tempDisplay.add(row);
                        tempKeys.add(snapshot.getKey());
                        tempStatus.add(status);
                    }

                    Collections.reverse(tempDisplay);
                    Collections.reverse(tempKeys);
                    Collections.reverse(tempStatus);

                    displayList.addAll(tempDisplay);
                    keysList.addAll(tempKeys);
                    statusList.addAll(tempStatus);
                } else {
                    displayList.add("No tenant maintenance requests reported yet.");
                }

                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(AdminMaintenanceLog.this, "Database Error: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showUpdateStatusDialog(String key, String currentStatus) {
        String[] statusOptions = {"Pending", "In Progress", "Resolved"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Update Status (Current: " + currentStatus.toUpperCase() + ")");

        builder.setItems(statusOptions, (dialog, which) -> {
            String selectedStatus = statusOptions[which];
            updateJobStatus(key, selectedStatus);
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void updateJobStatus(String key, String newStatus) {
        maintenanceRef.child(key).child("status").setValue(newStatus)
                .addOnSuccessListener(aVoid -> Toast.makeText(AdminMaintenanceLog.this, "Status updated to: " + newStatus, Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(AdminMaintenanceLog.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}