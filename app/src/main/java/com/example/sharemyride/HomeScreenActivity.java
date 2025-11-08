package com.example.sharemyride;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.example.sharemyride.databinding.ActivityHomeScreenBinding;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.LocationSettingsStatusCodes;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.gms.tasks.Task;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.maps.android.PolyUtil;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeScreenActivity extends AppCompatActivity implements OnMapReadyCallback, NavigationView.OnNavigationItemSelectedListener {

    private ActivityHomeScreenBinding binding;
    private HomeViewModel viewModel;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationProviderClient;
    private PlacesClient placesClient;
    private LatLng startPoint;
    private LatLng destinationPoint;
    private String destinationName;
    private Polyline currentRoutePolyline;
    private final Handler riderStatusHandler = new Handler(Looper.getMainLooper());
    private Animation blinkAnimation;
    private AutocompleteSessionToken token;
    private static final int ALL_PERMISSIONS_REQUEST_CODE = 101;
    private static final int GPS_REQUEST_CODE = 102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeScreenBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        blinkAnimation = AnimationUtils.loadAnimation(this, R.anim.blink_animation);
        initializeMapAndLocation();
        setupClickListeners();
        observeViewModel();
        styleLogoutMenuItem();
        startRiderStatusSimulation();
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setMyLocationButtonEnabled(false);
        checkAndRequestPermissions();
        setupMapInteractions();
        setupAutocomplete();
    }

    private void initializeMapAndLocation() {
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), BuildConfig.MAPS_API_KEY);
        }
        placesClient = Places.createClient(this);
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this);
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void setupClickListeners() {
        binding.contentHome.menuButton.setOnClickListener(v -> binding.drawerLayout.openDrawer(GravityCompat.START));
        binding.navView.setNavigationItemSelectedListener(this);
        binding.contentHome.currentLocationButton.setOnClickListener(v -> {
            zoomToUserLocation();
            Toast.makeText(this, "Fetching current location...", Toast.LENGTH_SHORT).show();
        });
        binding.contentHome.addSavedLocationButton.setOnClickListener(v ->
                startActivity(new Intent(HomeScreenActivity.this, SavedLocationsActivity.class)));
        binding.contentHome.findRideButton.setOnClickListener(v -> {
            String destinationString = binding.contentHome.destinationPointAutocomplete.getText().toString();
            if (destinationPoint == null && !destinationString.isEmpty()) {
                fetchPlaceDetailsByAddress(destinationString);
            }
            if (startPoint == null || destinationPoint == null) {
                Toast.makeText(this, "Please set a start and destination point.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, RideOptionsActivity.class);
            intent.putExtra("start_point", startPoint);
            intent.putExtra("destination_point", destinationPoint);
            intent.putExtra("destination_name", destinationName);
            startActivity(intent);
        });
    }

    private void observeViewModel() {
        viewModel.getUserName().observe(this, name -> {
            TextView userNameTextView = binding.navView.getHeaderView(0).findViewById(R.id.nav_user_name);
            if (userNameTextView != null) userNameTextView.setText(name);
        });
        viewModel.getUserEmail().observe(this, email -> {
            TextView userEmailTextView = binding.navView.getHeaderView(0).findViewById(R.id.nav_user_email);
            if (userEmailTextView != null) userEmailTextView.setText(email);
        });
        viewModel.getProfileImageUrl().observe(this, imageUrl -> {
            ImageView profileImageView = binding.navView.getHeaderView(0).findViewById(R.id.nav_profile_image);
            if (profileImageView != null) {
                Glide.with(this).load(imageUrl).placeholder(R.drawable.ic_profile_placeholder).into(profileImageView);
            }
        });
        viewModel.getSavedLocations().observe(this, savedLocations -> {
            if (savedLocations != null) {
                if (savedLocations.containsKey("home")) {
                    binding.contentHome.chipHome.setVisibility(View.VISIBLE);
                    binding.contentHome.chipHome.setOnClickListener(v -> {
                        Map<String, Object> homeData = (Map<String, Object>) savedLocations.get("home");
                        if (homeData != null) {
                            String address = (String) homeData.get("address");
                            binding.contentHome.destinationPointAutocomplete.setText(address);
                            fetchPlaceDetailsByAddress(address);
                        }
                    });
                } else {
                    binding.contentHome.chipHome.setVisibility(View.GONE);
                }
                if (savedLocations.containsKey("work")) {
                    binding.contentHome.chipWork.setVisibility(View.VISIBLE);
                    binding.contentHome.chipWork.setOnClickListener(v -> {
                        Map<String, Object> workData = (Map<String, Object>) savedLocations.get("work");
                        if (workData != null) {
                            String address = (String) workData.get("address");
                            binding.contentHome.destinationPointAutocomplete.setText(address);
                            fetchPlaceDetailsByAddress(address);
                        }
                    });
                } else {
                    binding.contentHome.chipWork.setVisibility(View.GONE);
                }
            }
        });
        viewModel.getErrorMessage().observe(this, error -> Toast.makeText(this, error, Toast.LENGTH_SHORT).show());
    }

    private void styleLogoutMenuItem() {
        Menu navMenu = binding.navView.getMenu();
        MenuItem logoutItem = navMenu.findItem(R.id.nav_logout);
        SpannableString spannableString = new SpannableString(logoutItem.getTitle());
        spannableString.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.red_error)), 0, spannableString.length(), 0);
        logoutItem.setTitle(spannableString);
        if (logoutItem.getIcon() != null) {
            logoutItem.getIcon().setTint(ContextCompat.getColor(this, R.color.red_error));
        }
    }

    private void startRiderStatusSimulation() {
        riderStatusHandler.post(new Runnable() {
            @Override
            public void run() {
                Random random = new Random();
                int availableRiders = random.nextInt(10);
                binding.contentHome.ridersStatusText.setText("Riders Available: " + availableRiders);
                binding.contentHome.ridersDot.setImageResource(availableRiders > 0 ? R.drawable.green_dot : R.drawable.red_dot);
                binding.contentHome.ridersDot.startAnimation(blinkAnimation);
                riderStatusHandler.postDelayed(this, 10000);
            }
        });
    }

    private void setupMapInteractions() {
        mMap.setOnCameraIdleListener(() -> {
            if (binding.contentHome.startPointAutocomplete.isFocused()) return;
            startPoint = mMap.getCameraPosition().target;
            getAddressFromLatLng(startPoint, binding.contentHome.startPointAutocomplete);
            if (destinationPoint != null) {
                drawRoute();
            }
        });
    }

    private void setupAutocomplete() {
        token = AutocompleteSessionToken.newInstance();
        setupAutocompleteTextView(binding.contentHome.startPointAutocomplete, true);
        setupAutocompleteTextView(binding.contentHome.destinationPointAutocomplete, false);
    }

    private void setupAutocompleteTextView(AutoCompleteTextView textView, boolean isStart) {
        textView.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 2) getAutocompletePredictions(s.toString(), textView);
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });
        textView.setOnItemClickListener((parent, view, position, id) -> {
            AutocompletePrediction prediction = (AutocompletePrediction) parent.getAdapter().getItem(position);
            if (prediction == null) return;
            String formattedAddress = prediction.getPrimaryText(null) + ", " + prediction.getSecondaryText(null);
            textView.setText(formattedAddress);
            textView.clearFocus();
            fetchPlaceDetails(prediction.getPlaceId(), isStart);
        });
    }

    private void getAutocompletePredictions(String query, AutoCompleteTextView textView) {
        FindAutocompletePredictionsRequest request = FindAutocompletePredictionsRequest.builder()
                .setSessionToken(token)
                .setQuery(query)
                .setCountries("IN")
                .build();
        placesClient.findAutocompletePredictions(request).addOnSuccessListener((response) -> {
            AutocompletePredictionAdapter adapter = new AutocompletePredictionAdapter(this, response.getAutocompletePredictions());
            textView.setAdapter(adapter);
            adapter.notifyDataSetChanged();
        }).addOnFailureListener((exception) -> {
            if (exception instanceof ApiException) {
                Log.e("PlacesAPI", "Place not found: " + exception.getMessage());
            }
        });
    }

    private void fetchPlaceDetailsByAddress(String addressString) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocationName(addressString, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                LatLng point = new LatLng(address.getLatitude(), address.getLongitude());
                destinationPoint = point;
                destinationName = address.getFeatureName();
                drawRoute();
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Could not find location.", Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchPlaceDetails(String placeId, boolean isStart) {
        List<Place.Field> placeFields = Arrays.asList(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG, Place.Field.ADDRESS);
        FetchPlaceRequest request = FetchPlaceRequest.builder(placeId, placeFields).setSessionToken(token).build();
        placesClient.fetchPlace(request).addOnSuccessListener((response) -> {
            Place place = response.getPlace();
            LatLng placeLatLng = place.getLatLng();
            if (placeLatLng != null && !isLocationInGujarat(placeLatLng)) {
                Toast.makeText(this, "Sorry, we are not yet available in this location.", Toast.LENGTH_LONG).show();
                if (!isStart) {
                    binding.contentHome.destinationPointAutocomplete.setText("");
                    destinationPoint = null;
                    if (currentRoutePolyline != null) currentRoutePolyline.remove();
                }
                return;
            }
            if (isStart) {
                startPoint = placeLatLng;
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(startPoint, 15f));
            } else {
                destinationPoint = placeLatLng;
                destinationName = place.getName();
            }
            drawRoute();
        }).addOnFailureListener((exception) -> Log.e("PlacesAPI", "Error fetching place details", exception));
    }

    private boolean isLocationInGujarat(LatLng latLng) {
        if (latLng == null) return false;
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                String state = addresses.get(0).getAdminArea();
                return state != null && state.equalsIgnoreCase("Gujarat");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return false;
    }

    private void getAddressFromLatLng(LatLng latLng, AutoCompleteTextView view) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String featureName = address.getFeatureName();
                String thoroughfare = address.getThoroughfare();
                String locality = address.getLocality();
                String cleanAddress;
                if (featureName != null && !featureName.equals(address.getAddressLine(0))) {
                    cleanAddress = featureName + (locality != null ? ", " + locality : "");
                } else if (thoroughfare != null) {
                    cleanAddress = thoroughfare + (locality != null ? ", " + locality : "");
                } else {
                    cleanAddress = address.getAddressLine(0);
                }
                view.setText(cleanAddress);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void drawRoute() {
        if (startPoint == null || destinationPoint == null) return;
        if (currentRoutePolyline != null) currentRoutePolyline.remove();

        String url = getDirectionsUrl(startPoint, destinationPoint);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            String data = "";
            try {
                InputStream iStream = new URL(url).openStream();
                BufferedReader br = new BufferedReader(new InputStreamReader(iStream));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                data = sb.toString();
                br.close();
            } catch (Exception e) {
                Log.e("DirectionsAPI", "Error fetching directions", e);
            }
            String finalData = data;
            new Handler(Looper.getMainLooper()).post(() -> {
                if (finalData.isEmpty()) return;
                try {
                    JSONObject jObject = new JSONObject(finalData);
                    String encodedPolyline = jObject.getJSONArray("routes").getJSONObject(0).getJSONObject("overview_polyline").getString("points");
                    List<LatLng> routePoints = PolyUtil.decode(encodedPolyline);
                    currentRoutePolyline = mMap.addPolyline(new PolylineOptions().addAll(routePoints).width(12).color(Color.BLUE));
                    LatLngBounds.Builder builder = new LatLngBounds.Builder();
                    for (LatLng latLng : routePoints) builder.include(latLng);
                    mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 100));
                } catch (Exception e) {
                    Log.e("DirectionsAPI", "Error parsing directions", e);
                }
            });
        });
    }

    private String getDirectionsUrl(LatLng origin, LatLng dest) {
        String str_origin = "origin=" + origin.latitude + "," + origin.longitude;
        String str_dest = "destination=" + dest.latitude + "," + dest.longitude;
        String key = "key=" + BuildConfig.MAPS_API_KEY;
        return "https://maps.googleapis.com/maps/api/directions/json?" + str_origin + "&" + str_dest + "&" + key;
    }

    private void checkAndRequestPermissions() {
        List<String> permissionsNeeded = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsNeeded.toArray(new String[0]), ALL_PERMISSIONS_REQUEST_CODE);
        } else {
            checkGpsStatus();
        }
    }

    private void checkGpsStatus() {
        LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            enableMyLocation();
        } else {
            LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder()
                    .addLocationRequest(LocationRequest.create().setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY));
            Task<LocationSettingsResponse> result = LocationServices.getSettingsClient(this).checkLocationSettings(builder.build());
            result.addOnCompleteListener(task -> {
                try {
                    task.getResult(ApiException.class);
                } catch (ApiException exception) {
                    if (exception.getStatusCode() == LocationSettingsStatusCodes.RESOLUTION_REQUIRED) {
                        try {
                            ResolvableApiException resolvable = (ResolvableApiException) exception;
                            resolvable.startResolutionForResult(this, GPS_REQUEST_CODE);
                        } catch (IntentSender.SendIntentException | ClassCastException e) {
                            // Ignore
                        }
                    }
                }
            });
        }
    }

    private void enableMyLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (mMap != null) {
                mMap.setMyLocationEnabled(true);
                zoomToUserLocation();
            }
        }
    }

    private void zoomToUserLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationProviderClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15));
                getAddressFromLatLng(userLocation, binding.contentHome.startPointAutocomplete);
            } else {
                Toast.makeText(this, "Unable to get current location. Please ensure GPS is enabled.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == ALL_PERMISSIONS_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                checkGpsStatus();
            } else {
                Toast.makeText(this, "Permissions are required to use map features.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == GPS_REQUEST_CODE) {
            if (resultCode == RESULT_OK) {
                enableMyLocation();
            } else {
                Toast.makeText(this, "Location is required to use the map.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
        } else if (id == R.id.nav_ride_history) {
            startActivity(new Intent(this, RideHistoryActivity.class));
        } else if (id == R.id.nav_payments) {
            startActivity(new Intent(this, PaymentHistoryActivity.class));
        } else if (id == R.id.nav_offers) {
            startActivity(new Intent(this, OffersActivity.class));
        } else if (id == R.id.nav_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
        } else if (id == R.id.nav_support) {
            startActivity(new Intent(this, SupportActivity.class));
        } else if (id == R.id.nav_logout) {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
        binding.drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (binding.navView.getCheckedItem() != null) {
            binding.navView.getCheckedItem().setChecked(false);
        }
        viewModel.loadUserData();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        riderStatusHandler.removeCallbacksAndMessages(null);
    }
}