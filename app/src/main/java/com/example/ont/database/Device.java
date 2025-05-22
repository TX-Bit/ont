package com.example.ont.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.io.Serializable;

@Entity(tableName = "devices")
public class Device implements Serializable {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String make;
    private String model;
    private String type;
    private String manual;
    private String notes;
    private String webpage;
    private String picture; // optional

    // Tyhjä konstruktori vaaditaan Roomille
    public Device() {}

    // Konstruktori ilman ID:tä
    public Device(String make, String model, String type, String manual, String notes, String webpage, String picture) {
        this.make = make;
        this.model = model;
        this.type = type;
        this.manual = manual;
        this.notes = notes;
        this.webpage = webpage;
        this.picture = picture;
    }

    // Getterit ja setterit

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getMake() {
        return make;
    }

    public void setMake(String make) {
        this.make = make;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getManual() {
        return manual;
    }

    public void setManual(String manual) {
        this.manual = manual;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getWebpage() {
        return webpage;
    }

    public void setWebpage(String webpage) {
        this.webpage = webpage;
    }

    public String getPicture() {
        return picture;
    }

    public void setPicture(String picture) {
        this.picture = picture;
    }
}
