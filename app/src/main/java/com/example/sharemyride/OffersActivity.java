package com.example.sharemyride;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import java.util.ArrayList;
import java.util.List;

public class OffersActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_offers);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        RecyclerView recyclerView = findViewById(R.id.offers_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Dummy data for demonstration
        List<Offer> offers = new ArrayList<>();
        offers.add(new Offer("50% Off Your First Ride", "Valid for new users only. T&C apply.", R.drawable.ic_promo_code)); // Assuming you have a placeholder drawable
        offers.add(new Offer("Ride to Campus for ₹20", "Flat fare for all rides within Parul University.", R.drawable.ic_promo_code));

        OffersAdapter adapter = new OffersAdapter(offers);
        recyclerView.setAdapter(adapter);
    }
}