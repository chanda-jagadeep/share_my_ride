package com.example.sharemyride;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar; // Import Toolbar
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class PaymentHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private PastRidesAdapter adapter;
    private List<PastRide> paymentHistoryList;
    private FirebaseFirestore db;
    private ProgressBar progressBar;
    private TextView emptyView;
    private TextView totalRidesTextView;
    private TextView totalSpentTextView;
    private Spinner monthSpinner;

    private int selectedMonth; // Calendar.MONTH (0-11)
    private int selectedYear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_history);

        // Initialize UI components
        Toolbar toolbar = findViewById(R.id.toolbar); // Get the toolbar
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.payment_history_title); // Set title from resources
        }
        toolbar.setNavigationOnClickListener(v -> finish()); // Set back button click listener on toolbar

        recyclerView = findViewById(R.id.payments_recycler_view);
        progressBar = findViewById(R.id.progress_bar);
        emptyView = findViewById(R.id.empty_view);
        totalRidesTextView = findViewById(R.id.total_rides_text);
        totalSpentTextView = findViewById(R.id.total_spent_text);
        monthSpinner = findViewById(R.id.month_spinner);

        db = FirebaseFirestore.getInstance();
        paymentHistoryList = new ArrayList<>();
        adapter = new PastRidesAdapter(paymentHistoryList);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Setup month spinner
        setupMonthSpinner();

        // Load history for the initially selected month/year
        loadPaymentHistory();
    }

    private void setupMonthSpinner() {
        List<String> months = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        selectedMonth = calendar.get(Calendar.MONTH); // Current month
        selectedYear = calendar.get(Calendar.YEAR); // Current year

        // Add current month and previous 11 months to the spinner
        for (int i = 0; i < 12; i++) {
            months.add(getMonthYearString(calendar.get(Calendar.MONTH), calendar.get(Calendar.YEAR)));
            calendar.add(Calendar.MONTH, -1); // Go back one month
        }

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, months);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(spinnerAdapter);

        monthSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // When an item is selected, update selectedMonth and selectedYear
                Calendar tempCal = Calendar.getInstance();
                tempCal.add(Calendar.MONTH, -position); // Go back 'position' months from current
                selectedMonth = tempCal.get(Calendar.MONTH);
                selectedYear = tempCal.get(Calendar.YEAR);
                loadPaymentHistory(); // Reload data for the new month
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Do nothing
            }
        });
    }

    private String getMonthYearString(int month, int year) {
        // Format month and year for display (e.g., "August 2025")
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MONTH, month);
        cal.set(Calendar.YEAR, year);
        return String.format(Locale.getDefault(), "%tB %tY", cal, cal);
    }

    private void loadPaymentHistory() {
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        emptyView.setVisibility(View.GONE);

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            progressBar.setVisibility(View.GONE);
            emptyView.setText(getString(R.string.login_to_see_history)); // Use string resource
            emptyView.setVisibility(View.VISIBLE);
            totalRidesTextView.setText(getString(R.string.default_zero_rides)); // Use string resource
            totalSpentTextView.setText(getString(R.string.default_zero_currency)); // Use string resource
            return;
        }
        String currentUserId = currentUser.getUid();

        // Calculate start and end timestamps for the selected month
        Calendar startOfMonth = Calendar.getInstance();
        startOfMonth.set(selectedYear, selectedMonth, 1, 0, 0, 0);
        startOfMonth.set(Calendar.MILLISECOND, 0);

        Calendar endOfMonth = Calendar.getInstance();
        endOfMonth.set(selectedYear, selectedMonth, startOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59);
        endOfMonth.set(Calendar.MILLISECOND, 999);

        db.collection("rideHistory")
                .whereEqualTo("userId", currentUserId)
                .whereGreaterThanOrEqualTo("date", new com.google.firebase.Timestamp(startOfMonth.getTime()))
                .whereLessThanOrEqualTo("date", new com.google.firebase.Timestamp(endOfMonth.getTime()))
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        paymentHistoryList.clear();
                        double monthlySpent = 0.0;
                        int monthlyRides = 0;

                        for (QueryDocumentSnapshot document : task.getResult()) {
                            PastRide ride = document.toObject(PastRide.class);
                            paymentHistoryList.add(ride);
                            // Ensure fare is not null before adding
                            if (ride.getFare() != null) {
                                monthlySpent += ride.getFare();
                            }
                            monthlyRides++;
                        }

                        totalRidesTextView.setText(String.valueOf(monthlyRides));
                        totalSpentTextView.setText(String.format(Locale.US, "₹%.2f", monthlySpent));

                        if (paymentHistoryList.isEmpty()) {
                            emptyView.setText(getString(R.string.no_payment_history_found_monthly)); // Use string resource
                            emptyView.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            emptyView.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                            adapter.notifyDataSetChanged();
                        }
                    } else {
                        emptyView.setText(getString(R.string.failed_to_load_history)); // Use string resource
                        emptyView.setVisibility(View.VISIBLE);
                        totalRidesTextView.setText(getString(R.string.default_zero_rides)); // Use string resource
                        totalSpentTextView.setText(getString(R.string.default_zero_currency)); // Use string resource
                    }
                });
    }
}
