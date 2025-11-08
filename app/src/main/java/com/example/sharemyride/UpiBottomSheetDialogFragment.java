package com.example.sharemyride;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;

public class UpiBottomSheetDialogFragment extends BottomSheetDialogFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.bottom_sheet_upi_apps, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.upi_apps_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        List<UpiApp> upiApps = new ArrayList<>();
        upiApps.add(new UpiApp("Google Pay", R.drawable.ic_gpay));
        upiApps.add(new UpiApp("PhonePe", R.drawable.ic_phonepe));

        UpiAppAdapter adapter = new UpiAppAdapter(upiApps, appName -> {
            Toast.makeText(getContext(), "Launching " + appName, Toast.LENGTH_SHORT).show();
            dismiss();
            Intent intent = new Intent(getActivity(), HomeScreenActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);
        return view;
    }
}

class UpiApp {
    String name;
    int iconResId;
    public UpiApp(String name, int iconResId) {
        this.name = name;
        this.iconResId = iconResId;
    }
}

interface OnUpiAppClickListener {
    void onUpiAppClick(String appName);
}

class UpiAppAdapter extends RecyclerView.Adapter<UpiAppAdapter.ViewHolder> {
    private List<UpiApp> upiApps;
    private OnUpiAppClickListener listener;

    public UpiAppAdapter(List<UpiApp> upiApps, OnUpiAppClickListener listener) {
        this.upiApps = upiApps;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.list_item_upi_app, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        UpiApp app = upiApps.get(position);
        holder.appName.setText(app.name);
        holder.appIcon.setImageResource(app.iconResId);
        holder.itemView.setOnClickListener(v -> listener.onUpiAppClick(app.name));
    }

    @Override
    public int getItemCount() {
        return upiApps.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView appIcon;
        TextView appName;
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.upi_app_icon);
            appName = itemView.findViewById(R.id.upi_app_name);
        }
    }
}