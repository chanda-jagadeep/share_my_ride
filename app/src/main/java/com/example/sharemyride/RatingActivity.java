package com.example.sharemyride;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class RatingActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rating);

        RatingBar ratingBar = findViewById(R.id.rating_bar);
        EditText reviewEditText = findViewById(R.id.review_edit_text);
        Button submitButton = findViewById(R.id.submit_rating_button);
        Button rateLaterButton = findViewById(R.id.rate_later_button);

        submitButton.setOnClickListener(v -> {
            float rating = ratingBar.getRating();
            String review = reviewEditText.getText().toString().trim();

            if (rating == 0) {
                Toast.makeText(this, "Please provide a star rating.", Toast.LENGTH_SHORT).show();
                return;
            }

            Toast.makeText(this, "Thank you for your feedback!", Toast.LENGTH_LONG).show();
            navigateToHome();
        });

        rateLaterButton.setOnClickListener(v -> {
            navigateToHome();
        });
    }

    private void navigateToHome() {
        Intent intent = new Intent(RatingActivity.this, HomeScreenActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}