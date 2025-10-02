package com.example.ont.database;

// Firebase Firestore -annotaatio dokumentin ID:lle
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude; // Jos haluat jättää kenttiä pois Firebasesta

import java.io.Serializable;


public class Device implements Serializable { // Lisätään Serializable

    @DocumentId // Kertoo Firebaselle, että tähän kenttään tallennetaan dokumentin ID
    private String documentId; // Kenttä dokumentin ID:lle

    private String make;
    private String model;
    private String type;
    private String manual;
    private String notes;
    private String webpage;
    private String picture; // optional

    // Argumentiton konstruktori VAADITAAN Firebaselle
    public Device() {
    }

    // Konstruktori kaikkien kenttien kanssa (ilman id:tä, koska se tulee Firebasesta)

    public Device(String type, String make, String model, String manual, String notes, String webpage, String picture) {
        this.type = type;
        this.make = make;
        this.model = model;
        this.manual = manual;
        this.notes = notes;
        this.webpage = webpage;
        this.picture = picture;
    }


    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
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
