package com.example.ont.database;

import com.google.firebase.firestore.DocumentId;
import java.io.Serializable;

public class Device implements Serializable {

    @DocumentId
    private String documentId;

    private String make;
    private String model;
    private String type;
    private String manual;
    private String notes;
    private String webpage;
    private String picture;

    // Changed to String so folderName (or numeric id) can be stored directly
    private String imageId;

    // No-arg constructor required by Firestore
    public Device() {
    }

    // Constructor with all fields (including imageId as String)
    public Device(String type, String make, String model, String manual, String notes, String webpage, String picture, String imageId) {
        this.type = type;
        this.make = make;
        this.model = model;
        this.manual = manual;
        this.notes = notes;
        this.webpage = webpage;
        this.picture = picture;
        this.imageId = imageId;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getImageId() {
        return imageId;
    }

    public void setImageId(String imageId) {
        this.imageId = imageId;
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
