package com.example.sharemyride;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.Locale;

public class RideOptionsAdapter extends RecyclerView.Adapter<RideOptionsAdapter.ViewHolder> {

    private final List<RideOption> rideOptions;
    private int selectedPosition = -1;
    private Context context;

    public RideOptionsAdapter(List<RideOption> rideOptions, Context context) {
        this.rideOptions = rideOptions;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_ride_option, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RideOption option = rideOptions.get(position);
        holder.rideTypeText.setText(option.getVehicleName());
        holder.etaText.setText(option.getEta());
        holder.priceText.setText(String.format(Locale.getDefault(), "₹%.0f", option.getFare()));
        holder.carIcon.setImageResource(option.getIconResId());

        if (selectedPosition == position) {
            holder.rootLayout.setBackgroundColor(context.getResources().getColor(R.color.app_yellow_light));
        } else {
            holder.rootLayout.setBackgroundColor(Color.TRANSPARENT);
        }

        holder.itemView.setOnClickListener(v -> {
            int previousPosition = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            if (previousPosition != -1) {
                notifyItemChanged(previousPosition);
            }
            notifyItemChanged(selectedPosition);
        });
    }

    @Override
    public int getItemCount() {
        return rideOptions.size();
    }

    public RideOption getSelectedRide() {
        if (selectedPosition != -1) {
            return rideOptions.get(selectedPosition);
        }
        return null;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView rideTypeText, etaText, priceText;
        ImageView carIcon;
        RelativeLayout rootLayout;

        public ViewHolder(View view) {
            super(view);
            rideTypeText = view.findViewById(R.id.ride_type_text);
            etaText = view.findViewById(R.id.eta_text);
            priceText = view.findViewById(R.id.price_text);
            carIcon = view.findViewById(R.id.car_icon);
            rootLayout = view.findViewById(R.id.root_layout);
        }
    }
}