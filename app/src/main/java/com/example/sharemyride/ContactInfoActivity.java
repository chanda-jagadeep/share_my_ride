package com.example.sharemyride;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class ContactInfoActivity extends AppCompatActivity {

    private TextView emailTextView;
    private TextView phoneTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_info);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        emailTextView = findViewById(R.id.email_textview);
        phoneTextView = findViewById(R.id.phone_textview);

        loadContactInfo();
    }

    private void loadContactInfo() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            // Email is directly available from Firebase Auth
            if (user.getEmail() != null) {
                emailTextView.setText(user.getEmail());
            }

            // Phone number needs to be fetched from your Firestore document
            FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists() && documentSnapshot.getString("phone") != null) {
                            phoneTextView.setText(documentSnapshot.getString("phone"));
                        } else {
                            phoneTextView.setText("Not provided");
                        }
                    })
                    .addOnFailureListener(e -> phoneTextView.setText("Not available"));
        }
    }
}