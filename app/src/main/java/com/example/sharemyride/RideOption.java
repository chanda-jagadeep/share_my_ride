package com.example.sharemyride;

public class RideOption {
    private final String vehicleName;
    private final int iconResId;
    private final String eta;
    private final double fare;
    private final boolean isAvailable;

    public RideOption(String vehicleName, int iconResId, String eta, double fare, boolean isAvailable) {
        this.vehicleName = vehicleName;
        this.iconResId = iconResId;
        this.eta = eta;
        this.fare = fare;
        this.isAvailable = isAvailable;
    }

    public String getVehicleName() { return vehicleName; }
    public int getIconResId() { return iconResId; }
    public String getEta() { return eta; }
    public double getFare() { return fare; }
    public boolean isAvailable() { return isAvailable; }
}