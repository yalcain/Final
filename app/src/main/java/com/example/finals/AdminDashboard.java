package com.example.finals;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class AdminDashboard extends AppCompatActivity {

    CardView cardViewPayments, cardReports, cardAnnouncements, cardManageRooms,
            cardManageUsers, cardMaintenance, cardVisitors;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        Toast.makeText(this, "WELCOME ADMIN!", Toast.LENGTH_SHORT).show();

        initViews();
        setupClicks();
    }

    private void initViews() {
        cardViewPayments  = findViewById(R.id.cardViewPayments);
        cardReports       = findViewById(R.id.cardReports);
        cardAnnouncements = findViewById(R.id.cardAnnouncements);
        cardManageRooms   = findViewById(R.id.cardManageRooms);
        cardManageUsers   = findViewById(R.id.cardManageUsers);
        cardMaintenance   = findViewById(R.id.cardMaintenance);
        cardVisitors      = findViewById(R.id.cardVisitors);
    }

    private void setupClicks() {
        cardViewPayments.setOnClickListener(v ->
                startActivity(new Intent(this, PaymentHistoryActivity.class).putExtra("username", "admin")));

        cardReports.setOnClickListener(v ->
                startActivity(new Intent(this, AdminReportActivity.class)));

        cardAnnouncements.setOnClickListener(v ->
                startActivity(new Intent(this, PostAnnouncementActivity.class)));

        cardManageRooms.setOnClickListener(v ->
                startActivity(new Intent(this, ManageRoomsActivity.class)));

        cardManageUsers.setOnClickListener(v ->
                startActivity(new Intent(this, ManageUsersActivity.class)));

        cardMaintenance.setOnClickListener(v ->
                startActivity(new Intent(this, AdminMaintenanceLog.class)));

        cardVisitors.setOnClickListener(v ->
                startActivity(new Intent(this, AdminVisitorLogs.class)));
    }
}