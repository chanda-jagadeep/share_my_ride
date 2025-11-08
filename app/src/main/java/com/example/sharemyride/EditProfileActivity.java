package com.example.sharemyride;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private ImageView profileImageView;
    private ImageView uploadImageButton;
    private TextView nameTextView;
    private TextView emailTextView;
    private EditText editTextName;
    private EditText editTextEmail;
    private EditText dobEditText;
    private EditText majorEditText;
    private EditText vehicleEditText;
    private EditText licensePlateEditText;
    private Button saveButton;

    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private StorageReference storageRef;
    private DocumentReference userDocRef;

    private ActivityResultLauncher<Intent> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // --- Toolbar Setup ---
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());


        // Initialize Firebase
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();
        db = FirebaseFirestore.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference();

        if (currentUser != null) {
            userDocRef = db.collection("users").document(currentUser.getUid());
        } else {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize UI elements with corrected IDs
        profileImageView = findViewById(R.id.profile_image_view);
        uploadImageButton = findViewById(R.id.upload_image_button);
        nameTextView = findViewById(R.id.name_text_view);
        emailTextView = findViewById(R.id.email_text_view);
        editTextName = findViewById(R.id.editTextName);
        editTextEmail = findViewById(R.id.editTextEmail);
        dobEditText = findViewById(R.id.dob_edit_text);
        majorEditText = findViewById(R.id.major_edit_text);
        vehicleEditText = findViewById(R.id.editTextVehicle);
        licensePlateEditText = findViewById(R.id.editTextLicensePlate);
        saveButton = findViewById(R.id.save_button);

        // Set up listeners
        dobEditText.setOnClickListener(v -> showDatePickerDialog());
        profileImageView.setOnClickListener(v -> openGallery());
        uploadImageButton.setOnClickListener(v -> openGallery());
        saveButton.setOnClickListener(v -> saveUserProfile());

        galleryLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri selectedImageUri = result.getData().getData();
                        if (selectedImageUri != null) {
                            Glide.with(this).load(selectedImageUri).into(profileImageView);
                            uploadImageToFirebase(selectedImageUri);
                        }
                    }
                });

        loadUserData();
    }

    private void loadUserData() {
        if (currentUser != null) {
            emailTextView.setText(currentUser.getEmail());
            editTextEmail.setText(currentUser.getEmail());

            userDocRef.get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String name = documentSnapshot.getString("name");
                            String dob = documentSnapshot.getString("dob");
                            String major = documentSnapshot.getString("major");
                            String vehicle = documentSnapshot.getString("vehicleModel");
                            String licensePlate = documentSnapshot.getString("licensePlate");
                            String imageUrl = documentSnapshot.getString("profileImageUrl");

                            nameTextView.setText(name != null ? name : "No Name Set");
                            editTextName.setText(name);
                            dobEditText.setText(dob);
                            majorEditText.setText(major);
                            vehicleEditText.setText(vehicle);
                            licensePlateEditText.setText(licensePlate);

                            if (imageUrl != null && !imageUrl.isEmpty()) {
                                Glide.with(EditProfileActivity.this)
                                        .load(imageUrl)
                                        .placeholder(R.drawable.ic_profile_placeholder)
                                        .into(profileImageView);
                            }
                        } else {
                            Log.d("EditProfileActivity", "User document does not exist.");
                            nameTextView.setText("New User");
                            editTextName.setText("");
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e("EditProfileActivity", "Error fetching user data", e);
                        Toast.makeText(this, "Failed to load profile data.", Toast.LENGTH_SHORT).show();
                    });
        }
    }

    private void saveUserProfile() {
        if (currentUser == null) return;

        saveButton.setEnabled(false);

        String name = editTextName.getText().toString().trim();
        String dob = dobEditText.getText().toString().trim();
        String major = majorEditText.getText().toString().trim();
        String vehicle = vehicleEditText.getText().toString().trim();
        String licensePlate = licensePlateEditText.getText().toString().trim();

        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("dob", dob);
        updates.put("major", major);
        updates.put("vehicleModel", vehicle);
        updates.put("licensePlate", licensePlate);

        userDocRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                userDocRef.update(updates)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(this, "Error updating profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            saveButton.setEnabled(true);
                        });
            } else {
                userDocRef.set(updates)
                        .addOnSuccessListener(aVoid -> {
                            Toast.makeText(this, "Profile Created!", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(this, "Error creating profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            saveButton.setEnabled(true);
                        });
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Error checking profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            saveButton.setEnabled(true);
        });
    }

    private void uploadImageToFirebase(Uri imageUri) {
        if (currentUser == null) return;

        Toast.makeText(this, "Uploading image...", Toast.LENGTH_SHORT).show();

        StorageReference fileRef = storageRef.child("profile_images/" + currentUser.getUid() + ".jpg");

        fileRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                    String imageUrl = uri.toString();
                    userDocRef.update("profileImageUrl", imageUrl)
                            .addOnSuccessListener(aVoid -> Toast.makeText(EditProfileActivity.this, "Profile image updated!", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(EditProfileActivity.this, "Failed to save image URL.", Toast.LENGTH_SHORT).show());
                }))
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to upload image.", Toast.LENGTH_SHORT).show());
    }

    private void showDatePickerDialog() {
        final Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        new DatePickerDialog(this,
                (view, selectedYear, selectedMonth, selectedDayOfMonth) -> {
                    String selectedDate = String.format(Locale.US, "%02d/%02d/%d", selectedMonth + 1, selectedDayOfMonth, selectedYear);
                    dobEditText.setText(selectedDate);
                }, year, month, day).show();
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }
}