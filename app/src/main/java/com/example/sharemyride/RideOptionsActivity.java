package com.example.sharemyride;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class RideOptionsActivity extends AppCompatActivity {

    private RideOptionsAdapter adapter;
    private LatLng startPoint;
    private LatLng destinationPoint;
    private String destinationName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_options);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        startPoint = getIntent().getParcelableExtra("start_point");
        destinationPoint = getIntent().getParcelableExtra("destination_point");
        destinationName = getIntent().getStringExtra("destination_name");

        RecyclerView recyclerView = findViewById(R.id.ride_options_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        LinearLayout loadingPanel = findViewById(R.id.loading_panel);

        List<RideOption> rideOptions = generateRideOptions();

        if (rideOptions.isEmpty()) {
            Toast.makeText(this, "Sorry, no rides available right now.", Toast.LENGTH_LONG).show();
        } else {
            adapter = new RideOptionsAdapter(rideOptions, this);
            recyclerView.setAdapter(adapter);
        }

        MaterialButton confirmRideButton = findViewById(R.id.confirm_ride_button);
        confirmRideButton.setOnClickListener(v -> {
            if (adapter == null || adapter.getSelectedRide() == null) {
                Toast.makeText(this, "Please select a ride option.", Toast.LENGTH_SHORT).show();
                return;
            }

            RideOption selectedRide = adapter.getSelectedRide();
            loadingPanel.setVisibility(View.VISIBLE);

            new Handler().postDelayed(() -> {
                loadingPanel.setVisibility(View.GONE);
                Intent intent = new Intent(this, RideConfirmationActivity.class);
                intent.putExtra(LiveRideActivity.EXTRA_START_POINT, startPoint);
                intent.putExtra(LiveRideActivity.EXTRA_DESTINATION_POINT, destinationPoint);
                intent.putExtra(LiveRideActivity.EXTRA_FARE, selectedRide.getFare());
                intent.putExtra(LiveRideActivity.EXTRA_VEHICLE_TYPE, selectedRide.getVehicleName());
                intent.putExtra(LiveRideActivity.EXTRA_DESTINATION_NAME, destinationName);
                startActivity(intent);
                finish();
            }, 2000);
        });
    }

    private List<RideOption> generateRideOptions() {
        List<RideOption> options = new ArrayList<>();
        if (startPoint == null || destinationPoint == null) return options;

        Random random = new Random();
        float[] results = new float[1];
        Location.distanceBetween(startPoint.latitude, startPoint.longitude, destinationPoint.latitude, destinationPoint.longitude, results);
        float distanceInKm = results[0] / 1000;

        // Bike
        if (random.nextBoolean()) {
            double bikeFare = 15 + (distanceInKm * 8);
            int bikeEta = 2 + random.nextInt(5);
            options.add(new RideOption("Bike", R.drawable.ic_bike, String.format(Locale.getDefault(), "%d min", bikeEta), bikeFare, true));
        }

        // Car
        if (random.nextBoolean()) {
            double carFare = 40 + (distanceInKm * 15);
            int carEta = 5 + random.nextInt(7);
            options.add(new RideOption("Car", R.drawable.ic_car, String.format(Locale.getDefault(), "%d min", carEta), carFare, true));
        }

        // SUV
        if (distanceInKm > 5 && random.nextBoolean()) {
            double suvFare = 60 + (distanceInKm * 20);
            int suvEta = 8 + random.nextInt(8);
            options.add(new RideOption("SUV", R.drawable.ic_suv, String.format(Locale.getDefault(), "%d min", suvEta), suvFare, true));
        }

        return options;
    }
}