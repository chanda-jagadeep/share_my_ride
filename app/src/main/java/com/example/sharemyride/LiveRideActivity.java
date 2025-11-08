package com.example.sharemyride;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.maps.android.PolyUtil;
import com.google.maps.android.SphericalUtil;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LiveRideActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Marker vehicleMarker;
    private LatLng startPoint;
    private LatLng destinationPoint;
    private String vehicleType;
    private Button reachedDestinationButton;

    private Polyline remainingRoutePolyline;
    private Polyline travelledRoutePolyline;

    private ValueAnimator rideAnimator;
    private static final int RIDE_ANIMATION_DURATION_MS = 20000;

    public static final String EXTRA_START_POINT = "start_point";
    public static final String EXTRA_DESTINATION_POINT = "destination_point";
    public static final String EXTRA_FARE = "EXTRA_FARE";
    public static final String EXTRA_VEHICLE_TYPE = "EXTRA_VEHICLE_TYPE";
    public static final String EXTRA_DESTINATION_NAME = "EXTRA_DESTINATION_NAME";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_live_ride);

        Intent intent = getIntent();
        startPoint = intent.getParcelableExtra(EXTRA_START_POINT);
        destinationPoint = intent.getParcelableExtra(EXTRA_DESTINATION_POINT);
        vehicleType = intent.getStringExtra(EXTRA_VEHICLE_TYPE);

        if (startPoint == null || destinationPoint == null) {
            Toast.makeText(this, "Error: Location data not found.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        findViewById(R.id.sos_button).setOnClickListener(v -> {
            Intent dialerIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"));
            startActivity(dialerIntent);
        });

        reachedDestinationButton = findViewById(R.id.reached_destination_button);
        reachedDestinationButton.setOnClickListener(v -> completeRide());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        setupMapAndRoute();
    }

    private void setupMapAndRoute() {
        mMap.addMarker(new MarkerOptions()
                .position(startPoint)
                .title("Start Point")
                .icon(MapUtils.bitmapDescriptorFromVector(this, R.drawable.ic_start_marker)));
        mMap.addMarker(new MarkerOptions().position(destinationPoint).title("Destination"));

        vehicleMarker = mMap.addMarker(new MarkerOptions()
                .position(startPoint)
                .title("Your Ride")
                .icon(MapUtils.bitmapDescriptorFromVector(this, getVehicleIcon(vehicleType)))
                .anchor(0.5f, 0.5f)
                .flat(true));

        fetchAndDrawRoute(startPoint, destinationPoint);
    }

    private int getVehicleIcon(String type) {
        if (type == null) return R.drawable.ic_car_marker_yellow;
        switch (type.toLowerCase()) {
            case "bike": return R.drawable.ic_bike;
            case "suv": return R.drawable.ic_suv;
            default: return R.drawable.ic_car_marker_yellow;
        }
    }

    private void fetchAndDrawRoute(LatLng start, LatLng end) {
        String url = getDirectionsUrl(start, end);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            String data = "";
            try (InputStream iStream = new URL(url).openStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(iStream))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) { sb.append(line); }
                data = sb.toString();
            } catch (Exception e) {
                Log.e("DirectionsAPI", "Error fetching directions", e);
            }

            String finalData = data;
            handler.post(() -> {
                if (finalData.isEmpty()) {
                    Toast.makeText(this, "Could not get directions. Check API key and internet.", Toast.LENGTH_LONG).show();
                    return;
                }
                try {
                    JSONObject jObject = new JSONObject(finalData);
                    if (!jObject.getString("status").equals("OK")) {
                        Toast.makeText(this, "API Error: " + jObject.optString("error_message"), Toast.LENGTH_LONG).show();
                        return;
                    }

                    String encodedPolyline = jObject.getJSONArray("routes").getJSONObject(0)
                            .getJSONObject("overview_polyline").getString("points");
                    List<LatLng> routePoints = PolyUtil.decode(encodedPolyline);

                    if (routePoints.size() < 2) {
                        return; // Not enough points to draw or animate
                    }

                    remainingRoutePolyline = mMap.addPolyline(new PolylineOptions()
                            .addAll(routePoints)
                            .width(15)
                            .color(Color.BLUE));

                    travelledRoutePolyline = mMap.addPolyline(new PolylineOptions()
                            .width(15)
                            .color(Color.LTGRAY));

                    // THIS IS THE LINE THAT FIXES THE ZOOM
                    LatLngBounds.Builder builder = new LatLngBounds.Builder();
                    for (LatLng point : routePoints) {
                        builder.include(point);
                    }
                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 200));


                    new Handler(Looper.getMainLooper()).postDelayed(() ->
                            animateVehicleOnRoute(routePoints), 1000);

                } catch (Exception e) {
                    Log.e("DirectionsAPI", "Error parsing directions", e);
                }
            });
        });
    }

    private void animateVehicleOnRoute(List<LatLng> routePoints) {
        if (vehicleMarker == null) return;

        rideAnimator = ValueAnimator.ofInt(0, 100);
        rideAnimator.setDuration(RIDE_ANIMATION_DURATION_MS);
        rideAnimator.setInterpolator(new LinearInterpolator());

        rideAnimator.addUpdateListener(animation -> {
            try {
                int progress = (Integer) animation.getAnimatedValue();
                float pointIndex = ((float) progress / 100) * (routePoints.size() - 1);
                int segmentIndex = (int) pointIndex;

                if (segmentIndex + 1 < routePoints.size()) {
                    float segmentFraction = pointIndex - segmentIndex;
                    LatLng startPosition = routePoints.get(segmentIndex);
                    LatLng endPosition = routePoints.get(segmentIndex + 1);
                    LatLng newPosition = SphericalUtil.interpolate(startPosition, endPosition, segmentFraction);

                    vehicleMarker.setPosition(newPosition);
                    mMap.animateCamera(CameraUpdateFactory.newLatLng(newPosition), 100, null);
                    vehicleMarker.setRotation((float) SphericalUtil.computeHeading(startPosition, endPosition));

                    List<LatLng> travelledPoints = routePoints.subList(0, segmentIndex + 1);
                    ArrayList<LatLng> travelledPointsPlusCurrent = new ArrayList<>(travelledPoints);
                    travelledPointsPlusCurrent.add(newPosition);

                    List<LatLng> remainingPoints = routePoints.subList(segmentIndex, routePoints.size());
                    ArrayList<LatLng> remainingPointsPlusCurrent = new ArrayList<>(remainingPoints);
                    remainingPointsPlusCurrent.add(0, newPosition);

                    travelledRoutePolyline.setPoints(travelledPointsPlusCurrent);
                    remainingRoutePolyline.setPoints(remainingPointsPlusCurrent);
                }
            } catch (Exception e) {
                Log.e("AnimationError", "Error during animation update", e);
            }
        });

        rideAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                completeRide();
            }
        });

        rideAnimator.start();
    }

    private void completeRide() {
        if (rideAnimator != null && rideAnimator.isRunning()) {
            rideAnimator.cancel();
        }
        if (remainingRoutePolyline != null) remainingRoutePolyline.remove();
        if (travelledRoutePolyline != null) travelledRoutePolyline.remove();

        reachedDestinationButton.setEnabled(false);
        reachedDestinationButton.setText("RIDE COMPLETED");
        Toast.makeText(this, "Destination Reached!", Toast.LENGTH_SHORT).show();
        saveRideToHistory();
    }

    private String getDirectionsUrl(LatLng origin, LatLng dest) {
        String str_origin = "origin=" + origin.latitude + "," + origin.longitude;
        String str_dest = "destination=" + dest.latitude + "," + dest.longitude;
        String key = "key=" + BuildConfig.MAPS_API_KEY;
        String parameters = str_origin + "&" + str_dest + "&" + key;
        String output = "json";
        return "https://maps.googleapis.com/maps/api/directions/" + output + "?" + parameters;
    }

    private void saveRideToHistory() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) { return; }

        Intent intent = getIntent();
        double fare = intent.getDoubleExtra(EXTRA_FARE, 0.0);
        String destinationName = intent.getStringExtra(EXTRA_DESTINATION_NAME);

        Map<String, Object> rideData = new HashMap<>();
        rideData.put("userId", currentUser.getUid());
        rideData.put("startLat", startPoint.latitude);
        rideData.put("startLng", startPoint.longitude);
        rideData.put("endLat", destinationPoint.latitude);
        rideData.put("endLng", destinationPoint.longitude);
        rideData.put("destinationName", destinationName);
        rideData.put("fare", fare);
        rideData.put("vehicleType", vehicleType);
        rideData.put("timestamp", System.currentTimeMillis());

        FirebaseFirestore.getInstance().collection("rideHistory")
                .add(rideData)
                .addOnSuccessListener(documentReference -> {
                    Log.d("Firestore", "Ride history saved successfully!");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        Intent paymentIntent = new Intent(LiveRideActivity.this, PaymentsActivity.class);
                        paymentIntent.putExtra(PaymentsActivity.EXTRA_FARE, fare);
                        startActivity(paymentIntent);
                        finish();
                    }, 1500);
                })
                .addOnFailureListener(e -> Log.e("Firestore", "Error saving ride history", e));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (rideAnimator != null) {
            rideAnimator.cancel();
        }
    }
}