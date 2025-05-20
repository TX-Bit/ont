package com.example.ont.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity

public class Device {
    public String manual;
    public String picture;
    public String notes;
    @PrimaryKey(autoGenerate = true)
    private int id;


    private String make;
    private String model;

    // Default constructor (required for Firebase or similar libraries)
    public Device() {}

    // Constructor
    public Device(String make, String model) {
        this.make = make;
        this.model = model;
    }

    public int getId() {
        return id;
    }
    public void setId(int id) {
        this.id = id;
    }
    // Getter for 'make'
    public String getMake() {
        return make;
    }

    // Setter for 'make'
    public void setMake(String make) {
        this.make = make;
    }

    // Getter for 'model'
    public String getModel() {
        return model;
    }

    // Setter for 'model'
    public void setModel(String model) {
        this.model = model;
    }
}