package com.example.finals;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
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

public class PostAnnouncementActivity extends AppCompatActivity {

    EditText etTitle, etMessage;
    Spinner spnType;
    String selectedType = "info";


    DatabaseReference rootRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_post_announcement);

        rootRef = FirebaseDatabase.getInstance().getReference();

        etTitle = findViewById(R.id.etTitle);
        etMessage = findViewById(R.id.etMessage);
        spnType = findViewById(R.id.spnType);

        String[] types = {"info", "payment", "maintenance", "alert"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, types);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnType.setAdapter(adapter);

        spnType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedType = types[position];
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        findViewById(R.id.btnSend).setOnClickListener(v -> sendAnnouncement());
    }

    private void sendAnnouncement() {
        String title = etTitle.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (title.isEmpty() || message.isEmpty()) {
            Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentDateStr = new SimpleDateFormat("MMMM dd, yyyy · hh:mm a", Locale.getDefault()).format(new Date());


        Map<String, Object> announcement = new HashMap<>();
        announcement.put("title", title);
        announcement.put("message", message);
        announcement.put("type", selectedType);
        announcement.put("date", currentDateStr);
        announcement.put("timestamp", System.currentTimeMillis());

        String announcementId = rootRef.child("Announcements").push().getKey();

        if (announcementId != null) {
            rootRef.child("Announcements").child(announcementId).setValue(announcement)
                    .addOnSuccessListener(aVoid -> {
                        distributeToTenants(title, message, selectedType, currentDateStr);
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(PostAnnouncementActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void distributeToTenants(String title, String message, String type, String formattedDate) {
        // Kunin ang lahat ng listahan ng mga User
        rootRef.child("Users").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    int counter = 0;

                    for (DataSnapshot userSnapshot : snapshot.getChildren()) {
                        String role = userSnapshot.child("role").getValue(String.class);

                        // I-filter kung ang user ay isang Tenant
                        if ("tenant".equalsIgnoreCase(role)) {

                            Integer tenantIdVal = userSnapshot.child("tenantId").getValue(Integer.class);
                            int tenantId = (tenantIdVal != null) ? tenantIdVal : 1;


                            Map<String, Object> notification = new HashMap<>();
                            notification.put("tenantId", tenantId);
                            notification.put("title", "Admin: " + title);
                            notification.put("message", message);
                            notification.put("type", type);
                            notification.put("date", formattedDate);
                            notification.put("isRead", false);


                            rootRef.child("notifications").push().setValue(notification);
                            counter++;
                        }
                    }
                    Toast.makeText(PostAnnouncementActivity.this, "Broadcasted to " + counter + " tenants!", Toast.LENGTH_SHORT).show();
                    finish();
                } else {

                    sendFallbackNotification(title, message, type, formattedDate);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                sendFallbackNotification(title, message, type, formattedDate);
            }
        });
    }

    private void sendFallbackNotification(String title, String message, String type, String formattedDate) {
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("tenantId", 1);
        fallback.put("title", "Admin: " + title);
        fallback.put("message", message);
        fallback.put("type", type);
        fallback.put("date", formattedDate);
        fallback.put("isRead", false);

        rootRef.child("notifications").push().setValue(fallback).addOnCompleteListener(task -> {
            Toast.makeText(PostAnnouncementActivity.this, "Announcement Sent to Default Node!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}