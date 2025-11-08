package com.example.sharemyride;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import java.util.Locale;

public class PaymentsActivity extends AppCompatActivity {

    public static final String EXTRA_FARE = "EXTRA_FARE";
    private double totalBill = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payments);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Payment Details");
        }
        toolbar.setNavigationOnClickListener(v -> navigateToHome());

        double rideFare = getIntent().getDoubleExtra(EXTRA_FARE, 0.0);

        double taxesAndFees = rideFare * 0.12;
        totalBill = rideFare + taxesAndFees;

        TextView rideFareText = findViewById(R.id.ride_fare_text);
        TextView feesText = findViewById(R.id.fees_text);
        TextView totalAmountText = findViewById(R.id.total_amount_text);

        rideFareText.setText(String.format(Locale.getDefault(), "₹%.2f", rideFare));
        feesText.setText(String.format(Locale.getDefault(), "₹%.2f", taxesAndFees));
        totalAmountText.setText(String.format(Locale.getDefault(), "₹%.2f", totalBill));

        LinearLayout cashPaymentButton = findViewById(R.id.cash_payment_button);
        cashPaymentButton.setOnClickListener(v -> processPayment("Cash"));
    }

    private void processPayment(String method) {
        Toast.makeText(this, "Paid " + String.format(Locale.getDefault(), "₹%.2f", totalBill) + " via " + method, Toast.LENGTH_LONG).show();

        Intent intent = new Intent(this, RatingActivity.class);
        startActivity(intent);
        finish();
    }

    private void navigateToHome() {
        Intent intent = new Intent(this, HomeScreenActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        navigateToHome();
    }
}