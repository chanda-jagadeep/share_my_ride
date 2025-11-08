package com.example.sharemyride;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.TextView; // Import TextView
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SavedLocationsActivity extends AppCompatActivity {

    private AutoCompleteTextView homeAutocomplete;
    private AutoCompleteTextView workAutocomplete;
    private TextView currentHomeAddress; // TextView for displaying saved home address
    private TextView currentWorkAddress; // TextView for displaying saved work address
    private Button saveButton;
    private PlacesClient placesClient;
    private DocumentReference userDocRef;
    private FirebaseUser currentUser;
    private GeoPoint homeGeoPoint;
    private String homeAddressString;
    private GeoPoint workGeoPoint;
    private String workAddressString;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_locations);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        homeAutocomplete = findViewById(R.id.home_autocomplete);
        workAutocomplete = findViewById(R.id.work_autocomplete);
        currentHomeAddress = findViewById(R.id.current_home_address); // Initialize TextView
        currentWorkAddress = findViewById(R.id.current_work_address); // Initialize TextView
        saveButton = findViewById(R.id.save_locations_button);

        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), BuildConfig.MAPS_API_KEY);
        }
        placesClient = Places.createClient(this);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            userDocRef = FirebaseFirestore.getInstance().collection("users").document(currentUser.getUid());
            loadSavedLocations();
        }

        setupAutocomplete(homeAutocomplete, "home");
        setupAutocomplete(workAutocomplete, "work");

        saveButton.setOnClickListener(v -> saveLocationsToFirestore());
    }

    private void loadSavedLocations() {
        userDocRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists() && documentSnapshot.contains("savedLocations")) {
                Map<String, Object> savedLocations = (Map<String, Object>) documentSnapshot.get("savedLocations");

                if (savedLocations != null && savedLocations.containsKey("home")) {
                    Map<String, String> homeData = (Map<String, String>) savedLocations.get("home");
                    if (homeData != null && homeData.get("address") != null) {
                        currentHomeAddress.setText("Home: " + homeData.get("address"));
                    }
                }
                if (savedLocations != null && savedLocations.containsKey("work")) {
                    Map<String, String> workData = (Map<String, String>) savedLocations.get("work");
                    if (workData != null && workData.get("address") != null) {
                        currentWorkAddress.setText("Work: " + workData.get("address"));
                    }
                }
            }
        });
    }

    // ... (rest of the file is unchanged)
    private void setupAutocomplete(AutoCompleteTextView view, String locationType) {
        view.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 2) {
                    getAutocompletePredictions(s.toString(), view);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void getAutocompletePredictions(String query, AutoCompleteTextView view) {
        FindAutocompletePredictionsRequest request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .setCountries("IN")
                .build();

        placesClient.findAutocompletePredictions(request).addOnSuccessListener(response -> {
            List<AutocompletePrediction> predictions = response.getAutocompletePredictions();
            List<String> suggestionList = new ArrayList<>();
            for (AutocompletePrediction prediction : predictions) {
                suggestionList.add(prediction.getFullText(null).toString());
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_dropdown_item_1line, suggestionList);
            view.setAdapter(adapter);

            view.setOnItemClickListener((parent, v, position, id) -> {
                AutocompletePrediction selected = predictions.get(position);
                view.setText(selected.getFullText(null));
                getPlaceDetails(selected.getPlaceId(), view == homeAutocomplete ? "home" : "work");
            });
        });
    }

    private void getPlaceDetails(String placeId, String locationType) {
        List<Place.Field> placeFields = Arrays.asList(Place.Field.LAT_LNG, Place.Field.ADDRESS);
        FetchPlaceRequest request = FetchPlaceRequest.builder(placeId, placeFields).build();
        placesClient.fetchPlace(request).addOnSuccessListener((response) -> {
            Place place = response.getPlace();
            if (place.getLatLng() != null) {
                if (locationType.equals("home")) {
                    homeGeoPoint = new GeoPoint(place.getLatLng().latitude, place.getLatLng().longitude);
                    homeAddressString = place.getAddress();
                } else {
                    workGeoPoint = new GeoPoint(place.getLatLng().latitude, place.getLatLng().longitude);
                    workAddressString = place.getAddress();
                }
            }
        }).addOnFailureListener((exception) -> {
            Log.e("PlacesAPI", "Place not found: " + exception.getMessage());
        });
    }

    private void saveLocationsToFirestore() {
        Map<String, Object> savedLocationsMap = new HashMap<>();

        if (homeAddressString != null && homeGeoPoint != null) {
            Map<String, Object> homeData = new HashMap<>();
            homeData.put("address", homeAddressString);
            homeData.put("location", homeGeoPoint);
            savedLocationsMap.put("home", homeData);
        }

        if (workAddressString != null && workGeoPoint != null) {
            Map<String, Object> workData = new HashMap<>();
            workData.put("address", workAddressString);
            workData.put("location", workGeoPoint);
            savedLocationsMap.put("work", workData);
        }

        if (currentUser != null && !savedLocationsMap.isEmpty()) {
            userDocRef.update("savedLocations", savedLocationsMap)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Locations saved!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error saving locations.", Toast.LENGTH_SHORT).show();
                    });
        } else if (homeAutocomplete.getText().toString().isEmpty() && workAutocomplete.getText().toString().isEmpty()) {
            Toast.makeText(this, "Please select a location first.", Toast.LENGTH_SHORT).show();
        } else {
            // Handle case where user clears an address
            // This logic can be expanded to remove fields from Firestore
            Toast.makeText(this, "Saving changes...", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}