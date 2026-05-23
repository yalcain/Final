package com.example.finals;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class BookingActivity extends AppCompatActivity {

    TextView tvRoomName, tvPrice, tvDetails, tvTerms, tvCheckInTime, tvCheckOutTime;
    Button btnProceedPayment;


    LinearLayout layoutEmergencyContact;
    EditText etEmergencyName, etEmergencyContact;

    String property, location, roomType, price, details;

    DatabaseReference paymentsDbRef;
    FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);

        paymentsDbRef = FirebaseDatabase.getInstance().getReference("payments");
        mAuth = FirebaseAuth.getInstance();

        tvRoomName = findViewById(R.id.tvRoomName);
        tvPrice = findViewById(R.id.tvPrice);
        tvDetails = findViewById(R.id.tvDetails);
        tvTerms = findViewById(R.id.tvTerms);
        tvCheckInTime = findViewById(R.id.tvCheckInTime);
        tvCheckOutTime = findViewById(R.id.tvCheckOutTime);
        btnProceedPayment = findViewById(R.id.btnProceedPayment);

        layoutEmergencyContact = findViewById(R.id.layoutEmergencyContact);
        etEmergencyName = findViewById(R.id.etEmergencyName);
        etEmergencyContact = findViewById(R.id.etEmergencyContact);

        Intent i = getIntent();
        property = i.getStringExtra("property");
        location = i.getStringExtra("location");
        roomType = i.getStringExtra("room_type");
        price = i.getStringExtra("price");
        details = i.getStringExtra("details");
        String checkin = i.getStringExtra("checkin_date");
        String checkout = i.getStringExtra("checkout_date");

        if (property != null) tvRoomName.setText(property);
        if (price != null) {
            if ("Transient".equals(roomType)) {
                tvPrice.setText("₱" + price + " / night");
            } else {
                tvPrice.setText("₱" + price + " / month");
            }
        }
        if (details != null) tvDetails.setText(details);

        setTermsAndSchedule();

        btnProceedPayment.setOnClickListener(v -> {

            String eName = etEmergencyName.getText().toString().trim();
            String eContact = etEmergencyContact.getText().toString().trim();

            if ("Bedspace".equalsIgnoreCase(roomType)) {
                if (eName.isEmpty() || eContact.isEmpty()) {
                    Toast.makeText(this, "Please fill up Emergency Contact Info for your safety!", Toast.LENGTH_LONG).show();
                    return;
                }
            }

            // Save inside "payments" schema branch
            saveBookingToFirebase(checkin, checkout, eName, eContact);

            Intent intent = new Intent(BookingActivity.this, UserPayment.class);
            intent.putExtra("property", property);
            intent.putExtra("location", location);
            intent.putExtra("room_type", roomType);
            intent.putExtra("price", price);

            // Pass down tracking states safely
            if (mAuth.getCurrentUser() != null) {
                intent.putExtra("user_uid", mAuth.getCurrentUser().getUid());
                intent.putExtra("username", mAuth.getCurrentUser().getEmail());
            }

            startActivity(intent);
        });
    }

    private void setTermsAndSchedule() {
        if ("Transient".equals(roomType)) {
            tvTerms.setText("Terms & Conditions (Transient):\n" +
                    "• Valid ID is required upon arrival.\n" +
                    "• No smoking, drinking, or pets allowed inside the premises.\n" +
                    "• Visitors are only allowed until 8:00 PM.\n" +
                    "• Strictly no parties or loud noises.");

            tvCheckInTime.setText("Check-In Time: 2:00 PM - 10:00 PM");
            tvCheckOutTime.setText("Check-Out Time: 11:00 AM (Next Day)");

            tvCheckInTime.setVisibility(View.VISIBLE);
            tvCheckOutTime.setVisibility(View.VISIBLE);

            layoutEmergencyContact.setVisibility(View.GONE);

        } else {
            tvTerms.setText("Terms & Conditions (Bedspace):\n" +
                    "• 1 Month Advance Payment is strictly required.\n" +
                    "• Valid ID and Proof of Enrollment / Employment needed.\n" +
                    "• Security Deposit is refundable upon end of contract.\n" +
                    "• Monthly rental is due every 1st day of the month.");

            tvCheckInTime.setVisibility(View.GONE);
            tvCheckOutTime.setVisibility(View.GONE);

            layoutEmergencyContact.setVisibility(View.VISIBLE);
        }
    }

    private void saveBookingToFirebase(String checkInDate, String checkOutDate, String emergencyName, String emergencyContact) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        String userEmailStr = currentUser != null ? currentUser.getEmail() : "anonymous";
        String userUidStr = currentUser != null ? currentUser.getUid() : "N/A";


        Map<String, Object> bookingData = new HashMap<>();
        bookingData.put("user_id", userUidStr);
        bookingData.put("username", userEmailStr);
        bookingData.put("property", property);
        bookingData.put("room_type", roomType);
        bookingData.put("amount", price);
        bookingData.put("date", checkInDate != null ? checkInDate : "N/A");
        bookingData.put("status", "Booking Pending");


        if ("Bedspace".equalsIgnoreCase(roomType)) {
            bookingData.put("emergency_name", emergencyName);
            bookingData.put("emergency_contact", emergencyContact);
        } else {
            bookingData.put("emergency_name", "N/A (Transient)");
            bookingData.put("emergency_contact", "N/A");
        }

        String key = paymentsDbRef.push().getKey();
        if (key != null) {
            paymentsDbRef.child(key).setValue(bookingData)
                    .addOnSuccessListener(aVoid -> Toast.makeText(BookingActivity.this, "Booking Details Saved!", Toast.LENGTH_SHORT).show())
                    .addOnFailureListener(e -> Toast.makeText(BookingActivity.this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }
}