package com.example.sharemyride;

import com.google.firebase.Timestamp;

public class PastRide {
    private String destinationName;
    private Timestamp date;
    private Double fare;
    private String vehicleType;
    private String userId;

    public PastRide() {}

    public PastRide(String destinationName, Timestamp date, Double fare, String vehicleType, String userId) {
        this.destinationName = destinationName;
        this.date = date;
        this.fare = fare;
        this.vehicleType = vehicleType;
        this.userId = userId;
    }

    public String getDestinationName() { return destinationName; }
    public Timestamp getDate() { return date; }
    public Double getFare() { return fare; }
    public String getVehicleType() { return vehicleType; }
    public String getUserId() { return userId; }
}