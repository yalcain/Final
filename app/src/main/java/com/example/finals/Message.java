package com.example.finals;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Message extends AppCompatActivity {

    private EditText etMessageInput;
    private ImageButton btnSendMessage;
    private RecyclerView rvChatMessages;

    private DatabaseReference messageDatabaseReference;
    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_message);

        username = getIntent().getStringExtra("username");
        if (username == null || username.isEmpty()) {
            username = "Anonymous User";
        }

        etMessageInput = findViewById(R.id.etMessageInput);
        btnSendMessage = findViewById(R.id.btnSendMessage);
        rvChatMessages = findViewById(R.id.rvChatMessages);

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvChatMessages.setLayoutManager(layoutManager);

        messageDatabaseReference = FirebaseDatabase.getInstance().getReference("ChatRooms");
        Toast.makeText(this, "Connected to ChatRooms Table", Toast.LENGTH_SHORT).show();

        btnSendMessage.setOnClickListener(v -> {
            String messageText = etMessageInput.getText().toString().trim();
            if (!messageText.isEmpty()) {
                sendMessageToFirebase(messageText);
            }
        });

        listenForMessages();
    }

    private void sendMessageToFirebase(String text) {
        String messageId = messageDatabaseReference.push().getKey();

        if (messageId != null) {
            Map<String, Object> messageMap = new HashMap<>();
            messageMap.put("sender", username);
            messageMap.put("message", text);
            messageMap.put("timestamp", System.currentTimeMillis());

            messageDatabaseReference.child(messageId).setValue(messageMap)
                    .addOnSuccessListener(aVoid -> {
                        etMessageInput.setText("");
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(Message.this, "Failed to send: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }


    private void listenForMessages() {
        messageDatabaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {

                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(Message.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}