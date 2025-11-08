package com.example.sharemyride;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class OffersAdapter extends RecyclerView.Adapter<OffersAdapter.ViewHolder> {
    private List<Offer> offers;

    public OffersAdapter(List<Offer> offers) { this.offers = offers; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_offer, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Offer offer = offers.get(position);
        holder.title.setText(offer.getTitle());
        holder.description.setText(offer.getDescription());
        Glide.with(holder.itemView.getContext()).load(offer.getImageResId()).into(holder.image);
    }

    @Override
    public int getItemCount() { return offers.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView title;
        TextView description;
        public ViewHolder(View view) {
            super(view);
            image = view.findViewById(R.id.offer_image);
            title = view.findViewById(R.id.offer_title);
            description = view.findViewById(R.id.offer_description);
        }
    }
}