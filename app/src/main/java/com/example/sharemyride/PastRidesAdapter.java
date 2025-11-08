package com.example.sharemyride;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class PastRidesAdapter extends RecyclerView.Adapter<PastRidesAdapter.ViewHolder> {

    private final List<PastRide> pastRides;

    public PastRidesAdapter(List<PastRide> pastRides) {
        this.pastRides = pastRides;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_past_ride, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PastRide ride = pastRides.get(position);

        holder.destinationText.setText(ride.getDestinationName());

        if (ride.getDate() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
            holder.dateText.setText(sdf.format(ride.getDate().toDate()));
        }

        if (ride.getFare() != null) {
            holder.priceText.setText(String.format(Locale.getDefault(), "₹%.0f", ride.getFare()));
        }

        if (ride.getVehicleType() != null) {
            switch (ride.getVehicleType().toLowerCase()) {
                case "bike":
                    holder.rideIcon.setImageResource(R.drawable.ic_bike);
                    break;
                case "suv":
                    holder.rideIcon.setImageResource(R.drawable.ic_suv);
                    break;
                default:
                    holder.rideIcon.setImageResource(R.drawable.ic_car);
                    break;
            }
        }
    }

    @Override
    public int getItemCount() {
        return pastRides.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView destinationText, dateText, priceText;
        ImageView rideIcon;

        public ViewHolder(View view) {
            super(view);
            destinationText = view.findViewById(R.id.ride_destination_text);
            dateText = view.findViewById(R.id.ride_date_text);
            priceText = view.findViewById(R.id.ride_price_text);
            rideIcon = view.findViewById(R.id.ride_icon);
        }
    }
}