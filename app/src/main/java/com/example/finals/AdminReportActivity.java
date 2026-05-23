package com.example.finals;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AdminReportActivity extends AppCompatActivity {

    TextView txtTotalTenants;
    TextView txtTotalRooms, txtOccupied, txtAvailable;
    TextView txtPaid, txtPending, txtTotalRevenue;
    TextView txtMaintTotal, txtMaintPending, txtMaintProgress, txtMaintDone;
    ProgressBar progressBar;

    DatabaseReference rootRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_report);

        rootRef = FirebaseDatabase.getInstance().getReference();

        txtTotalTenants  = findViewById(R.id.txtTotalTenants);
        txtTotalRooms    = findViewById(R.id.txtTotalRooms);
        txtOccupied      = findViewById(R.id.txtOccupied);
        txtAvailable     = findViewById(R.id.txtAvailable);
        txtPaid          = findViewById(R.id.txtPaid);
        txtPending       = findViewById(R.id.txtPending);
        txtTotalRevenue  = findViewById(R.id.txtTotalRevenue);
        txtMaintTotal    = findViewById(R.id.txtMaintTotal);
        txtMaintPending  = findViewById(R.id.txtMaintPending);
        txtMaintProgress = findViewById(R.id.txtMaintProgress);
        txtMaintDone     = findViewById(R.id.txtMaintDone);
        progressBar      = findViewById(R.id.progressBar);

        loadDashboardData();
    }

    private void loadDashboardData() {
        progressBar.setVisibility(View.VISIBLE);

        rootRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);


                int totalTenants = 0;
                DataSnapshot usersSnapshot = snapshot.child("Users");
                for (DataSnapshot userDoc : usersSnapshot.getChildren()) {
                    String role = userDoc.child("role").getValue(String.class);
                    if (role == null || "tenant".equalsIgnoreCase(role)) {
                        totalTenants++;
                    }
                }
                txtTotalTenants.setText("Total Tenants: " + totalTenants);


                int totalRooms = 0;
                int totalBedsOccupied = 0;
                int totalBedsAvailable = 0;

                DataSnapshot roomsSnapshot = snapshot.child("Rooms");
                for (DataSnapshot roomDoc : roomsSnapshot.getChildren()) {
                    totalRooms++;

                    // Safe Parsing para sa numeric slot capacity at current occupied counter values
                    Object capObj = roomDoc.child("capacity").getValue();
                    Object occObj = roomDoc.child("occupied").getValue();

                    int capacity = 0;
                    int occupied = 0;

                    if (capObj != null) {
                        try { capacity = Integer.parseInt(String.valueOf(capObj)); } catch (NumberFormatException ignored) {}
                    }
                    if (occObj != null) {
                        try { occupied = Integer.parseInt(String.valueOf(occObj)); } catch (NumberFormatException ignored) {}
                    }

                    totalBedsOccupied += occupied;
                    int slotsLeft = capacity - occupied;
                    if (slotsLeft > 0) {
                        totalBedsAvailable += slotsLeft;
                    }
                }
                txtTotalRooms.setText("Total Rooms Listed: " + totalRooms);
                txtOccupied.setText("Total Occupied Beds: " + totalBedsOccupied);
                txtAvailable.setText("Available Slots Left: " + totalBedsAvailable);

                int paid = 0;
                int pending = 0;
                double totalRevenue = 0;
                DataSnapshot paymentsSnapshot = snapshot.child("payments");
                for (DataSnapshot paymentDoc : paymentsSnapshot.getChildren()) {
                    String status = paymentDoc.child("status").getValue(String.class);
                    if (status == null) status = "";

                    Object amtObj = paymentDoc.child("amount").getValue();
                    double amount = 0;
                    if (amtObj != null) {
                        try {
                            amount = Double.parseDouble(String.valueOf(amtObj).replaceAll("[^0-9.]", ""));
                        } catch (NumberFormatException ignored) {}
                    }

                    if (status.equalsIgnoreCase("Paid") || status.equalsIgnoreCase("Approved")) {
                        paid++;
                        totalRevenue += amount;
                    } else {
                        pending++;
                    }
                }
                txtPaid.setText("Paid: " + paid);
                txtPending.setText("Pending: " + pending);
                txtTotalRevenue.setText("Total Revenue: ₱" + String.format("%,.2f", totalRevenue));

                int maintTotal = 0;
                int maintPending = 0;
                int maintProgress = 0;
                int maintDone = 0;
                DataSnapshot maintenanceSnapshot = snapshot.child("maintenance");
                for (DataSnapshot ticketDoc : maintenanceSnapshot.getChildren()) {
                    maintTotal++;
                    String status = ticketDoc.child("status").getValue(String.class);
                    if (status == null) status = "";

                    switch (status.toLowerCase()) {
                        case "pending":
                            maintPending++;
                            break;
                        case "in progress":
                        case "processing":
                            maintProgress++;
                            break;
                        case "done":
                        case "resolved":
                        case "completed":
                            maintDone++;
                            break;
                    }
                }
                txtMaintTotal.setText("Total Requests: " + maintTotal);
                txtMaintPending.setText("Pending: " + maintPending);
                txtMaintProgress.setText("In Progress: " + maintProgress);
                txtMaintDone.setText("Resolved: " + maintDone);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(AdminReportActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}