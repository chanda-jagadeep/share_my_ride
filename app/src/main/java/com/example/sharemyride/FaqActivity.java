package com.example.sharemyride;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class FaqActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faq);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        RecyclerView recyclerView = findViewById(R.id.faq_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<FaqItem> faqItems = new ArrayList<>();
        faqItems.add(new FaqItem("How do I book a ride?", "You can book a ride from the home screen by entering your start and end points and clicking 'Find Ride'."));
        faqItems.add(new FaqItem("Can I schedule a ride in advance?", "Currently, we only support on-demand rides. The scheduling feature is coming soon!"));
        faqItems.add(new FaqItem("What payment methods are accepted?", "We accept all major credit/debit cards and UPI payments. You can add a payment method in the 'Payments' section."));
        faqItems.add(new FaqItem("Is this service only for students?", "Yes, to ensure safety and build a community, our service is exclusively for students with a valid university email address."));

        FaqAdapter adapter = new FaqAdapter(faqItems);
        recyclerView.setAdapter(adapter);
    }
}