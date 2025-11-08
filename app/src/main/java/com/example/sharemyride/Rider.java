package com.example.sharemyride;

import com.google.android.gms.maps.model.LatLng;

public class Rider {
    public LatLng position;
    public String name;

    public Rider(LatLng position, String name) {
        this.position = position;
        this.name = name;
    }
}