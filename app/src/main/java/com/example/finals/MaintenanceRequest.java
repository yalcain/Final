package com.example.finals;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MaintenanceRequest extends AppCompatActivity {

    DatabaseReference maintenanceRef;
    EditText etIssue, etCategory, etPriority;
    ImageView imgPreview;
    TextView txtList;
    String imagePath = "";

    String currentTenantUsername = "UnknownUser";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maintenance);

        if (getIntent().hasExtra("username")) {
            currentTenantUsername = getIntent().getStringExtra("username");
        }

        maintenanceRef = FirebaseDatabase.getInstance().getReference("maintenance_requests");

        etIssue = findViewById(R.id.etIssue);
        etCategory = findViewById(R.id.etCategory);
        etPriority = findViewById(R.id.etPriority);
        txtList = findViewById(R.id.txtList);

        findViewById(R.id.btnImage).setOnClickListener(v -> {
            imagePath = "sample.jpg";
            if (imgPreview != null) {
                imgPreview.setImageResource(android.R.drawable.ic_menu_camera);
            }
        });

        findViewById(R.id.btnSubmit).setOnClickListener(v -> submitRequest());
        loadRequests();
    }

    private void submitRequest() {
        String issue = etIssue.getText().toString().trim();
        String category = etCategory.getText().toString().trim();
        String priority = etPriority.getText().toString().trim();

        if (issue.isEmpty() || category.isEmpty() || priority.isEmpty()) {
            Toast.makeText(this, "Pakisagutan ang lahat ng field.", Toast.LENGTH_SHORT).show();
            return;
        }

        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());

        Map<String, Object> maintenance = new HashMap<>();
        maintenance.put("tenant_username", currentTenantUsername);
        maintenance.put("issue", issue);
        maintenance.put("category", category);
        maintenance.put("priority", priority);
        maintenance.put("image", imagePath);
        maintenance.put("status", "Pending");
        maintenance.put("date_created", date);
        maintenance.put("timestamp", System.currentTimeMillis());

        String requestId = maintenanceRef.push().getKey();

        if (requestId != null) {
            maintenanceRef.child(requestId).setValue(maintenance)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Request Sent to Admin Desk!", Toast.LENGTH_SHORT).show();
                        etIssue.setText("");
                        etCategory.setText("");
                        etPriority.setText("");
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    private void loadRequests() {
        maintenanceRef.orderByChild("tenant_username").equalTo(currentTenantUsername)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                        StringBuilder sb = new StringBuilder();
                        if (!dataSnapshot.exists()) {
                            sb.append("No maintenance requests submitted yet.");
                        } else {
                            for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                                String issue = snapshot.child("issue").getValue(String.class);
                                String category = snapshot.child("category").getValue(String.class);
                                String priority = snapshot.child("priority").getValue(String.class);
                                String status = snapshot.child("status").getValue(String.class);
                                String date = snapshot.child("date_created").getValue(String.class);

                                sb.append("Issue: ").append(issue).append("\n")
                                        .append("Category: ").append(category).append("\n")
                                        .append("Priority: ").append(priority).append("\n")
                                        .append("Status: ").append(status != null ? status.toUpperCase() : "PENDING").append("\n")
                                        .append("Date: ").append(date).append("\n\n");
                            }
                        }
                        txtList.setText(sb.toString());
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError databaseError) {
                        Toast.makeText(MaintenanceRequest.this, "Error syncing logs: " + databaseError.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}