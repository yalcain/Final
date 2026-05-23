package com.example.finals;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class TenantVisitorRequestActivity extends AppCompatActivity {

    EditText etVisitorName, etVisitorPurpose, etVisitorUnit;
    Button btnSubmitRequest;
    ImageView ivQrCode;

    DatabaseReference databaseReference;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tenant_visitor_request);

        databaseReference = FirebaseDatabase.getInstance().getReference("visitor_requests");

        etVisitorName = findViewById(R.id.etVisitorName);
        etVisitorPurpose = findViewById(R.id.etVisitorPurpose);
        etVisitorUnit = findViewById(R.id.etVisitorUnit);
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest);
        ivQrCode = findViewById(R.id.ivQrCode);

        btnSubmitRequest.setOnClickListener(v -> submitRequest());
    }

    private void submitRequest() {
        String name = etVisitorName.getText().toString().trim();
        String purpose = etVisitorPurpose.getText().toString().trim();
        String unit = etVisitorUnit.getText().toString().trim();

        if (name.isEmpty() || purpose.isEmpty() || unit.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String dateNow = new SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault()).format(new Date());

        String requestId = databaseReference.push().getKey();

        if (requestId != null) {
            Map<String, Object> requestData = new HashMap<>();
            requestData.put("visitor_name", name);
            requestData.put("purpose", purpose);
            requestData.put("unit", unit);
            requestData.put("date_string", dateNow);
            requestData.put("timestamp", System.currentTimeMillis());
            requestData.put("status", "Pending");

            databaseReference.child(requestId).setValue(requestData)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Request Saved! Generating QR... ", Toast.LENGTH_SHORT).show();
                        generateQRCode(requestId);
                    })
                    .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    private void generateQRCode(String dataToEncode) {
        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(dataToEncode, BarcodeFormat.QR_CODE, 500, 500);

            ivQrCode.setImageBitmap(bitmap);
            ivQrCode.setVisibility(View.VISIBLE);

            findViewById(R.id.tvQrInstruction).setVisibility(View.VISIBLE);

            btnSubmitRequest.setEnabled(false);
            btnSubmitRequest.setText("QR Code Active");
        } catch (Exception e) {
            Toast.makeText(this, "Failed to generate QR", Toast.LENGTH_SHORT).show();
        }
    }
}