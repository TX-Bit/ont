package com.example.ont.database;

// Firebase Firestore -annotaatio dokumentin ID:lle
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude; // Jos haluat jättää kenttiä pois Firebasesta

import java.io.Serializable;

// Poistetaan Room-annotaatiot, koska emme enää käytä Roomia tämän luokan kanssa suoraan näin.
// Jos haluaisit käyttää tätä luokkaa SEKÄ Roomin ETTÄ Firebasen kanssa, pitäisit @Entity:n.
// Tässä tapauksessa oletetaan, että pääasiallinen käyttö on nyt Firebasen kanssa.
// @Entity(tableName = "devices")
public class Device implements Serializable { // Lisätään Serializable

    @DocumentId // Kertoo Firebaselle, että tähän kenttään tallennetaan dokumentin ID
    private String documentId; // Kenttä dokumentin ID:lle

    // @PrimaryKey(autoGenerate = true) // Room-spesifinen, poistetaan
    // private int id; // Korvataan String documentId:llä Firebaselle

    private String make;
    private String model;
    private String type;
    private String manual;
    private String notes;
    private String webpage; // Lisätty aiemman esimerkin perusteella
    private String picture; // optional

    // Argumentiton konstruktori VAADITAAN Firebaselle
    public Device() {
    }

    // Voit pitää tämän konstruktorin sovelluslogiikkaa varten,
    // mutta Firebase käyttää ensisijaisesti argumentitonta konstruktoria ja settereitä.
    // @Ignore // Ei enää tarvita Room-kontekstissa
    public Device(String type, String make, String model, String manual, String notes, String webpage, String picture) {
        this.type = type;
        this.make = make;
        this.model = model;
        this.manual = manual;
        this.notes = notes;
        this.webpage = webpage;
        this.picture = picture;
    }

    // --- Getterit ja Setterit ---

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    // Poistetaan vanha id (int) getter/setter, jos et enää tarvitse sitä.
    // public int getId() { return id; }
    // public void setId(int id) { this.id = id; }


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

    // Esimerkki @Exclude-annotaation käytöstä, jos et halua tallentaa jotain kenttää Firebaseen:
    // @Exclude
    // public String getSomeTemporaryValue() {
    //     return "this won't be saved to Firebase";
    // }
}
