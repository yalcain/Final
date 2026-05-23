package com.example.finals;

import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

// Realtime Database imports
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;

public class PaymentHistoryActivity extends AppCompatActivity {

    ListView listPayments;
    DatabaseReference paymentsRef;

    ArrayList<String> paymentKeys;
    ArrayList<String> displayNames;
    ArrayList<String> propertyDetails;
    ArrayList<String> methodAndDates;
    ArrayList<String> amounts;
    ArrayList<String> statuses;

    String username = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_history);

        listPayments = findViewById(R.id.listPayments);

        paymentsRef = FirebaseDatabase.getInstance().getReference("payments");

        username = getIntent().getStringExtra("username");
        if (username == null) {
            username = "";
        }

        paymentKeys = new ArrayList<>();
        displayNames = new ArrayList<>();
        propertyDetails = new ArrayList<>();
        methodAndDates = new ArrayList<>();
        amounts = new ArrayList<>();
        statuses = new ArrayList<>();

        loadPaymentsFromRealtimeDatabase();

        listPayments.setOnItemClickListener((parent, view, position, id) -> {
            if (username.equalsIgnoreCase("admin") && paymentKeys.size() > position) {
                String targetKey = paymentKeys.get(position);
                if (targetKey != null && !targetKey.isEmpty()) {
                    showStatusEditDialog(targetKey);
                }
            }
        });
    }

    private void loadPaymentsFromRealtimeDatabase() {
        paymentsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                paymentKeys.clear();
                displayNames.clear();
                propertyDetails.clear();
                methodAndDates.clear();
                amounts.clear();
                statuses.clear();

                ArrayList<String> tempKeys = new ArrayList<>();
                ArrayList<String> tempNames = new ArrayList<>();
                ArrayList<String> tempDetails = new ArrayList<>();
                ArrayList<String> tempMeta = new ArrayList<>();
                ArrayList<String> tempAmounts = new ArrayList<>();
                ArrayList<String> tempStatuses = new ArrayList<>();

                if (!snapshot.exists()) {
                    Toast.makeText(PaymentHistoryActivity.this, "No payment history found in database.", Toast.LENGTH_SHORT).show();
                } else {
                    for (DataSnapshot doc : snapshot.getChildren()) {

                        String savedUsername = doc.child("username").getValue(String.class);
                        String refNo = doc.child("reference_number").getValue(String.class);

                        String nameToShow = (savedUsername != null && !savedUsername.isEmpty()) ? savedUsername : "Tenant (Ref: " + (refNo != null && !refNo.isEmpty() ? refNo : "N/A") + ")";

                        if (username.equalsIgnoreCase("admin") || (savedUsername != null && savedUsername.equalsIgnoreCase(username))) {

                            // Map fields directly base sa snapshot
                            Object amountObj = doc.child("amount").getValue();
                            String amount = amountObj != null ? String.valueOf(amountObj) : "0";

                            String method = doc.child("method").getValue(String.class);
                            String date   = doc.child("date").getValue(String.class);
                            String status = doc.child("status").getValue(String.class);
                            String room   = doc.child("room_type").getValue(String.class);
                            String property = doc.child("property").getValue(String.class);

                            tempNames.add("👤 User: " + nameToShow);
                            tempDetails.add("" + (property != null ? property : "N/A") + " (" + (room != null ? room : "N/A") + ")");
                            tempMeta.add("Method: " + (method != null ? method : "N/A") + "  ·  " + (date != null ? date : "N/A"));
                            tempAmounts.add("₱" + amount);
                            tempStatuses.add(status != null ? status : "Pending");
                            tempKeys.add(doc.getKey());
                        }
                    }

                    Collections.reverse(tempNames);
                    Collections.reverse(tempDetails);
                    Collections.reverse(tempMeta);
                    Collections.reverse(tempAmounts);
                    Collections.reverse(tempStatuses);
                    Collections.reverse(tempKeys);

                    displayNames.addAll(tempNames);
                    propertyDetails.addAll(tempDetails);
                    methodAndDates.addAll(tempMeta);
                    amounts.addAll(tempAmounts);
                    statuses.addAll(tempStatuses);
                    paymentKeys.addAll(tempKeys);
                }

                ArrayAdapter<String> adapter = new ArrayAdapter<String>(PaymentHistoryActivity.this, R.layout.item_payment, displayNames) {
                    @NonNull
                    @Override
                    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                        if (convertView == null) {
                            convertView = getLayoutInflater().inflate(R.layout.item_payment, parent, false);
                        }

                        TextView tvUser = convertView.findViewById(R.id.tvUser);
                        TextView tvPropertyDetails = convertView.findViewById(R.id.tvPropertyDetails);
                        TextView tvMethodAndDate = convertView.findViewById(R.id.tvMethodAndDate);
                        TextView tvAmount = convertView.findViewById(R.id.tvAmount);
                        TextView tvStatus = convertView.findViewById(R.id.tvStatus);

                        tvUser.setText(displayNames.get(position));
                        tvPropertyDetails.setText(propertyDetails.get(position));
                        tvMethodAndDate.setText(methodAndDates.get(position));
                        tvAmount.setText(amounts.get(position));

                        String currentStatus = statuses.get(position);
                        tvStatus.setText(currentStatus.toUpperCase());

                        if (currentStatus.equalsIgnoreCase("Paid")) {
                            tvStatus.setBackgroundColor(Color.parseColor("#48BB78"));
                        } else {
                            tvStatus.setBackgroundColor(Color.parseColor("#ECC94B"));
                        }

                        return convertView;
                    }
                };

                listPayments.setAdapter(adapter);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(PaymentHistoryActivity.this, "Firebase Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showStatusEditDialog(String paymentId) {
        String[] statusOptions = {"Mark as Paid ", "Mark as Pending"};

        new AlertDialog.Builder(this)
                .setTitle("Update Payment Status")
                .setItems(statusOptions, (dialog, which) -> {
                    String updatedStatusValue = (which == 0) ? "Paid" : "Pending";

                    paymentsRef.child(paymentId).child("status").setValue(updatedStatusValue)
                            .addOnSuccessListener(aVoid -> Toast.makeText(PaymentHistoryActivity.this, "Status successfully updated to: " + updatedStatusValue + "!", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(PaymentHistoryActivity.this, "Failed to update status: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}