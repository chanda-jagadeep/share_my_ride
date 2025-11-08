// Paste the final code with the automatic fallback from the previous response here.
// No changes are needed to this code.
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
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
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
import com.google.maps.android.PolyUtil;
import com.google.maps.android.SphericalUtil;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RideConfirmationActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private Marker driverMarker;
    private LatLng pickupLocation;
    private String vehicleType;
    private LinearLayout searchingPanel;
    private View driverDetailsPanel;
    private TextView otpTextView, driverNameTextView, vehicleDetailsTextView;
    private ImageView driverImageView;
    private ImageButton messageButton, callButton;
    private Button cancelRideButton;
    private final String simulatedDriverPhone = "1234567890";
    private ValueAnimator carAnimator;
    private Polyline routePolyline;
    private final int DRIVER_ARRIVAL_ANIMATION_DURATION_MS = 15000;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_confirmation);

        if (getIntent().getExtras() != null) {
            pickupLocation = getIntent().getParcelableExtra(LiveRideActivity.EXTRA_START_POINT);
            vehicleType = getIntent().getStringExtra(LiveRideActivity.EXTRA_VEHICLE_TYPE);
        }

        searchingPanel = findViewById(R.id.searching_panel);
        driverDetailsPanel = findViewById(R.id.driver_details_panel);
        otpTextView = findViewById(R.id.otp_text);
        driverNameTextView = findViewById(R.id.driver_name_text);
        vehicleDetailsTextView = findViewById(R.id.vehicle_details_text);
        driverImageView = findViewById(R.id.driver_image);
        messageButton = findViewById(R.id.message_button);
        callButton = findViewById(R.id.call_button);
        cancelRideButton = findViewById(R.id.cancel_ride_button);

        cancelRideButton.setOnClickListener(v -> {
            if (carAnimator != null) {
                carAnimator.cancel();
            }
            if (routePolyline != null) {
                routePolyline.remove();
            }
            Toast.makeText(this, "Ride Cancelled", Toast.LENGTH_SHORT).show();
            finish();
        });

        if (pickupLocation == null) {
            Toast.makeText(this, "Location data error. Please try again.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.addMarker(new MarkerOptions().position(pickupLocation).title("Your Location"));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pickupLocation, 14));
        simulateDriverSearch();
    }

    private void simulateDriverSearch() {
        searchingPanel.setVisibility(View.VISIBLE);
        driverDetailsPanel.setVisibility(View.GONE);
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            searchingPanel.setVisibility(View.GONE);
            driverDetailsPanel.setVisibility(View.VISIBLE);
            setupDriverDetails();
            Toast.makeText(this, "Driver found!", Toast.LENGTH_SHORT).show();
            simulateDriverArrival();
        }, 3000);
    }

    private void setupDriverDetails() {
        int otp = 1000 + new Random().nextInt(9000);
        otpTextView.setText(String.valueOf(otp));
        driverNameTextView.setText("Rajesh Sharma");
        vehicleDetailsTextView.setText("Maruti Swift - GJ 05 XY 1234");
        Glide.with(this).load(R.drawable.ic_profile_placeholder).circleCrop().into(driverImageView);
        callButton.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + simulatedDriverPhone));
            startActivity(intent);
        });
        messageButton.setOnClickListener(v -> Toast.makeText(this, "In-app chat coming soon!", Toast.LENGTH_SHORT).show());
    }


    private void simulateDriverArrival() {
        LatLng driverStartPosition = new LatLng(pickupLocation.latitude + 0.02, pickupLocation.longitude + 0.02);
        int iconRes = getVehicleIcon(vehicleType);

        if (mMap == null) return;

        driverMarker = mMap.addMarker(new MarkerOptions()
                .position(driverStartPosition)
                .title("Driver")
                .icon(MapUtils.bitmapDescriptorFromVector(this, iconRes))
                .anchor(0.5f, 0.5f)
                .flat(true));

        fetchAndDrawRoute(driverStartPosition, pickupLocation);
    }

    private void animateCarOnRoute(List<LatLng> routePoints, boolean isStraightLine) {
        if (driverMarker == null || routePoints == null || routePoints.size() < 2) return;

        routePolyline = mMap.addPolyline(new PolylineOptions()
                .addAll(routePoints)
                .width(12)
                .color(Color.BLUE)
                .geodesic(true));

        carAnimator = ValueAnimator.ofInt(0, 100);
        carAnimator.setDuration(DRIVER_ARRIVAL_ANIMATION_DURATION_MS);
        carAnimator.setInterpolator(new LinearInterpolator());

        carAnimator.addUpdateListener(animation -> {
            try {
                int progress = (Integer) animation.getAnimatedValue();
                float pointIndex = ((float) progress / 100) * (routePoints.size() - 1);
                int segmentIndex = (int) pointIndex;
                float segmentFraction = pointIndex - segmentIndex;

                if (segmentIndex + 1 < routePoints.size()) {
                    LatLng startPosition = routePoints.get(segmentIndex);
                    LatLng endPosition = routePoints.get(segmentIndex + 1);
                    LatLng newPosition = SphericalUtil.interpolate(startPosition, endPosition, segmentFraction);

                    driverMarker.setPosition(newPosition);
                    mMap.animateCamera(CameraUpdateFactory.newLatLng(newPosition), 50, null);
                    driverMarker.setRotation((float) SphericalUtil.computeHeading(startPosition, endPosition));

                    if (!isStraightLine) {
                        List<LatLng> remainingRoute = new ArrayList<>();
                        remainingRoute.add(newPosition);
                        for (int i = segmentIndex + 1; i < routePoints.size(); i++) {
                            remainingRoute.add(routePoints.get(i));
                        }
                        routePolyline.setPoints(remainingRoute);
                    }
                }
            } catch (Exception e) {
                Log.e("AnimationError", "Error during animation update: " + e.getMessage());
            }
        });

        carAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                if (!isFinishing()) {
                    Toast.makeText(RideConfirmationActivity.this, "Your driver has arrived!", Toast.LENGTH_SHORT).show();
                    if (routePolyline != null) routePolyline.remove();
                    Intent liveRideIntent = new Intent(RideConfirmationActivity.this, LiveRideActivity.class);
                    if (getIntent().getExtras() != null) liveRideIntent.putExtras(getIntent().getExtras());
                    startActivity(liveRideIntent);
                    finish();
                }
            }
        });

        carAnimator.start();
    }

    private String getDirectionsUrl(LatLng origin, LatLng dest) {
        String str_origin = "origin=" + origin.latitude + "," + origin.longitude;
        String str_dest = "destination=" + dest.latitude + "," + dest.longitude;
        String key = "key=" + BuildConfig.MAPS_API_KEY;
        String parameters = str_origin + "&" + str_dest + "&" + key;
        String output = "json";
        return "https://maps.googleapis.com/maps/api/directions/" + output + "?" + parameters;
    }

    private void fetchAndDrawRoute(LatLng start, LatLng end) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler handler = new Handler(Looper.getMainLooper());

        executor.execute(() -> {
            String data = "";
            try (InputStream iStream = new URL(getDirectionsUrl(start, end)).openStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(iStream))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) { sb.append(line); }
                data = sb.toString();
            } catch (Exception e) {
                Log.e("DirectionsAPI", "Error fetching directions", e);
                handler.post(() -> simulateStraightLineArrival(start, end));
                return;
            }

            String finalData = data;
            handler.post(() -> {
                if (finalData.isEmpty()) {
                    simulateStraightLineArrival(start, end);
                    return;
                }
                try {
                    JSONObject jObject = new JSONObject(finalData);
                    if (!jObject.getString("status").equals("OK")) {
                        String errorMessage = jObject.optString("error_message", "API error");
                        Toast.makeText(this, "API Error: " + errorMessage, Toast.LENGTH_LONG).show();
                        simulateStraightLineArrival(start, end);
                        return;
                    }

                    String encodedPolyline = jObject.getJSONArray("routes").getJSONObject(0)
                            .getJSONObject("overview_polyline").getString("points");
                    List<LatLng> routePoints = PolyUtil.decode(encodedPolyline);

                    LatLngBounds.Builder builder = new LatLngBounds.Builder();
                    for(LatLng point : routePoints) builder.include(point);
                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 200));

                    new Handler(Looper.getMainLooper()).postDelayed(() -> animateCarOnRoute(routePoints, false), 1000);

                } catch (Exception e) {
                    Log.e("DirectionsAPI", "Error parsing directions", e);
                    simulateStraightLineArrival(start, end);
                }
            });
        });
    }

    private void simulateStraightLineArrival(LatLng startPoint, LatLng endPoint) {
        Toast.makeText(this, "Could not get road data. Using straight line.", Toast.LENGTH_SHORT).show();
        List<LatLng> straightLineRoute = new ArrayList<>();
        straightLineRoute.add(startPoint);
        straightLineRoute.add(endPoint);

        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        builder.include(startPoint).include(endPoint);
        mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 200));

        new Handler(Looper.getMainLooper()).postDelayed(() -> animateCarOnRoute(straightLineRoute, true), 1000);
    }

    private int getVehicleIcon(String type) {
        if (type == null) return R.drawable.ic_car_marker_yellow;
        switch (type.toLowerCase()) {
            case "bike": return R.drawable.ic_bike;
            case "suv": return R.drawable.ic_suv;
            default: return R.drawable.ic_car_marker_yellow;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (carAnimator != null) carAnimator.cancel();
        if (routePolyline != null) routePolyline.remove();
    }
}