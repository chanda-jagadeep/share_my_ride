package com.example.sharemyride;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class RideHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private PastRidesAdapter adapter;
    private List<PastRide> pastRidesList;
    private FirebaseFirestore db;
    private ProgressBar progressBar;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_history);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.ride_history_recycler_view);
        progressBar = findViewById(R.id.progress_bar);
        emptyView = findViewById(R.id.empty_view);

        db = FirebaseFirestore.getInstance();
        pastRidesList = new ArrayList<>();
        adapter = new PastRidesAdapter(pastRidesList);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        loadRideHistory();
    }

    private void loadRideHistory() {
        progressBar.setVisibility(View.VISIBLE);
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            progressBar.setVisibility(View.GONE);
            emptyView.setText("Please log in to see your ride history.");
            emptyView.setVisibility(View.VISIBLE);
            return;
        }
        String currentUserId = currentUser.getUid();

        db.collection("rideHistory")
                .whereEqualTo("userId", currentUserId)
                .orderBy("date", Query.Direction.DESCENDING) // This line sorts the rides
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        pastRidesList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            PastRide ride = document.toObject(PastRide.class);
                            pastRidesList.add(ride);
                        }

                        if (pastRidesList.isEmpty()) {
                            emptyView.setVisibility(View.VISIBLE);
                            recyclerView.setVisibility(View.GONE);
                        } else {
                            emptyView.setVisibility(View.GONE);
                            recyclerView.setVisibility(View.VISIBLE);
                            adapter.notifyDataSetChanged();
                        }
                    } else {
                        emptyView.setText("Failed to load history.");
                        emptyView.setVisibility(View.VISIBLE);
                    }
                });
    }
}