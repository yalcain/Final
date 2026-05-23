package com.example.finals;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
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
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AdminVisitorLogs extends AppCompatActivity {

    EditText etVisitorName, etVisitorPurpose, etVisitorUnit;
    Button btnLogEntry, btnScanQr;
    ListView lvLogs;
    ProgressBar progressBar;

    DatabaseReference logsRef;
    ArrayList<String> logDisplayList = new ArrayList<>();
    ArrayList<String> logKeysList = new ArrayList<>();
    ArrayAdapter<String> adapter;

    // Activity Result Launcher para sa QR Scanner Camera
    private final androidx.activity.result.ActivityResultLauncher<ScanOptions> qrScannerLauncher =
            registerForActivityResult(new ScanContract(), result -> {
                if (result.getContents() != null) {
                    String scannedRequestId = result.getContents();
                    fetchScannedVisitorDetails(scannedRequestId);
                } else {
                    Toast.makeText(this, "Scan Cancelled", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_visitor_log);

        logsRef = FirebaseDatabase.getInstance().getReference("visitor_requests");

        etVisitorName    = findViewById(R.id.etVisitorName);
        etVisitorPurpose = findViewById(R.id.etVisitorPurpose);
        etVisitorUnit    = findViewById(R.id.etVisitorUnit);
        btnLogEntry      = findViewById(R.id.btnLogEntry);
        btnScanQr        = findViewById(R.id.btnScanQr);
        lvLogs           = findViewById(R.id.lvLogs);
        progressBar      = findViewById(R.id.progressBar);

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, logDisplayList);
        lvLogs.setAdapter(adapter);

        btnLogEntry.setOnClickListener(v -> logWalkInVisitor());
        btnScanQr.setOnClickListener(v -> startQrScanner());

        lvLogs.setOnItemClickListener((parent, view, position, id) -> {
            if (logKeysList.isEmpty() || position >= logKeysList.size()) return;
            String selectedKey = logKeysList.get(position);
            showActionDialog(selectedKey);
        });

        loadLogs();
    }

    private void startQrScanner() {
        ScanOptions options = new ScanOptions();
        options.setPrompt("Align the visitor request QR code inside the frame");
        options.setCameraId(0);
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        qrScannerLauncher.launch(options);
    }

    private void fetchScannedVisitorDetails(String requestId) {
        progressBar.setVisibility(View.VISIBLE);

        logsRef.child(requestId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                progressBar.setVisibility(View.GONE);
                if (snapshot.exists()) {
                    String name = snapshot.child("visitor_name").getValue(String.class);
                    String unit = snapshot.child("unit").getValue(String.class);
                    String purpose = snapshot.child("purpose").getValue(String.class);
                    String status = snapshot.child("status").getValue(String.class);

                    AlertDialog.Builder builder = new AlertDialog.Builder(AdminVisitorLogs.this);
                    builder.setTitle("QR Code Verified! ");
                    builder.setMessage("Visitor: " + name +
                            "\nRoom Target: " + unit +
                            "\nPurpose: " + purpose +
                            "\n⚠Status: " + (status != null ? status.toUpperCase() : "PENDING"));

                    builder.setPositiveButton("Approve Entry", (dialog, which) -> updateStatus(requestId, "Entered (Approved via QR)"));
                    builder.setNegativeButton("Deny Entry", (dialog, which) -> updateStatus(requestId, "Denied"));
                    builder.setNeutralButton("Close", (dialog, which) -> dialog.dismiss());
                    builder.create().show();
                } else {
                    Toast.makeText(AdminVisitorLogs.this, "Invalid or Expired QR Code ", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void logWalkInVisitor() {
        String name    = etVisitorName.getText().toString().trim();
        String purpose = etVisitorPurpose.getText().toString().trim();
        String unit    = etVisitorUnit.getText().toString().trim();

        if (name.isEmpty() || unit.isEmpty() || purpose.isEmpty()) {
            Toast.makeText(this, "Fill up walk-in fields", Toast.LENGTH_SHORT).show();
            return;
        }

        btnLogEntry.setEnabled(false);
        String displayDate = new SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault()).format(new Date());

        Map<String, Object> entry = new HashMap<>();
        entry.put("visitor_name", name);
        entry.put("purpose",      purpose);
        entry.put("unit",         unit);
        entry.put("date_string",  displayDate);
        entry.put("timestamp",    System.currentTimeMillis());
        entry.put("status",       "Entered (Walk-In)");

        String logId = logsRef.push().getKey();
        if (logId != null) {
            logsRef.child(logId).setValue(entry).addOnSuccessListener(aVoid -> {
                Toast.makeText(this, "Walk-in Visitor Logged! ", Toast.LENGTH_SHORT).show();
                etVisitorName.setText(""); etVisitorPurpose.setText(""); etVisitorUnit.setText("");
                btnLogEntry.setEnabled(true);
                loadLogs();
            });
        }
    }

    private void loadLogs() {
        progressBar.setVisibility(View.VISIBLE);

        logsRef.orderByChild("timestamp").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                logDisplayList.clear();
                logKeysList.clear();

                if (dataSnapshot.exists()) {
                    ArrayList<String> tempDisplay = new ArrayList<>();
                    ArrayList<String> tempKeys = new ArrayList<>();

                    for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                        String name = snapshot.child("visitor_name").getValue(String.class);
                        String unit = snapshot.child("unit").getValue(String.class);
                        String purpose = snapshot.child("purpose").getValue(String.class);
                        String date = snapshot.child("date_string").getValue(String.class);
                        String status = snapshot.child("status").getValue(String.class);
                        if (status == null) status = "Pending";

                        String row =
                                "Name:   " + name +
                                        "\nRoom:   " + unit +
                                        "\nReason: " + purpose +
                                        "\nTime:   " + date +
                                        "\nStatus: " + status.toUpperCase();


                        tempDisplay.add(row);
                        tempKeys.add(snapshot.getKey());
                    }

                    Collections.reverse(tempDisplay);
                    Collections.reverse(tempKeys);

                    logDisplayList.addAll(tempDisplay);
                    logKeysList.addAll(tempKeys);
                } else {
                    logDisplayList.add("No visitor logs found.");
                }

                adapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void showActionDialog(String key) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Manual Visitor Action Panel");
        builder.setMessage("Select action for this selected list item:");

        builder.setPositiveButton("Approve Entry", (dialog, which) -> updateStatus(key, "Entered (Approved)"));
        builder.setNegativeButton("Deny / Decline", (dialog, which) -> updateStatus(key, "Denied"));
        builder.setNeutralButton("Cancel", (dialog, which) -> dialog.dismiss());

        builder.create().show();
    }

    private void updateStatus(String key, String newStatus) {
        logsRef.child(key).child("status").setValue(newStatus)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(AdminVisitorLogs.this, "Status updated to: " + newStatus, Toast.LENGTH_SHORT).show();
                    loadLogs();
                })
                .addOnFailureListener(e -> Toast.makeText(AdminVisitorLogs.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}