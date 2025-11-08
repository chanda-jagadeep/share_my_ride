// ProfileActivity.java

package com.example.sharemyride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private TextView userNameTextView;
    private TextView userEmailTextView;
    private ImageView profileImageView;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private boolean isFirstLoad = true; // Flag to show toast only once

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            // Title is now set in the XML, no need to set it here
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        profileImageView = findViewById(R.id.profile_image_view);
        userNameTextView = findViewById(R.id.user_name);
        userEmailTextView = findViewById(R.id.user_email);

        Button editProfileButton = findViewById(R.id.edit_profile_button);
        editProfileButton.setOnClickListener(v -> {
            startActivity(new Intent(ProfileActivity.this, EditProfileActivity.class));
        });

        TextView contactInfoButton = findViewById(R.id.contact_info_button);
        contactInfoButton.setOnClickListener(v -> {
            startActivity(new Intent(ProfileActivity.this, ContactInfoActivity.class));
        });

        TextView savedLocationsButton = findViewById(R.id.saved_locations_button);
        savedLocationsButton.setOnClickListener(v -> {
            startActivity(new Intent(ProfileActivity.this, SavedLocationsActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserData(); // Load data every time to show updates
    }

    private void loadUserData() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            userEmailTextView.setText(currentUser.getEmail());

            db.collection("users").document(currentUser.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String name = documentSnapshot.getString("name");
                            if (name != null && !name.isEmpty()) {
                                userNameTextView.setText(name);
                            } else {
                                userNameTextView.setText("Guest User");
                            }

                            String imageUrl = documentSnapshot.getString("profileImageUrl");
                            if (imageUrl != null && !imageUrl.isEmpty()) {
                                Glide.with(ProfileActivity.this)
                                        .load(imageUrl)
                                        .placeholder(R.drawable.ic_profile_placeholder)
                                        .into(profileImageView);
                            } else {
                                Glide.with(ProfileActivity.this)
                                        .load(R.drawable.ic_profile_placeholder)
                                        .into(profileImageView);
                            }
                        } else {
                            Log.d("ProfileActivity", "User document does not exist.");
                            userNameTextView.setText("Guest User");
                            Glide.with(ProfileActivity.this)
                                    .load(R.drawable.ic_profile_placeholder)
                                    .into(profileImageView);

                            // Only show toast on the first load of this screen instance
                            if (isFirstLoad) {
                                Toast.makeText(this, "Profile data not found. Please update your profile.", Toast.LENGTH_SHORT).show();
                                isFirstLoad = false; // Prevent toast on subsequent onResume calls
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("ProfileActivity", "Error fetching user data", e);
                        Toast.makeText(this, "Failed to load profile data.", Toast.LENGTH_SHORT).show();
                    });
        } else {
            // Handle logged out state
        }
    }
}