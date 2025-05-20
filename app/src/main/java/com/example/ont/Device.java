package com.example.ont;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

    @Entity(tableName = "devices")
    public class Device {
        @PrimaryKey(autoGenerate = true)
        public int id;

        public String type;
        public String make;
        public String model;
        public String picture; // esim. polku tiedostoon
        public String manual;  // esim. polku tai URL
        public String notes;
    }


