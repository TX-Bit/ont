package com.example.ont;

import android.os.Parcel;
import android.os.Parcelable;

public class Laite implements Parcelable {
    private String nimi;

    public Laite(String nimi) {
        this.nimi = nimi;
    }

    protected Laite(Parcel in) {
        nimi = in.readString();
    }

    public static final Creator<Laite> CREATOR = new Creator<Laite>() {
        @Override
        public Laite createFromParcel(Parcel in) {
            return new Laite(in);
        }

        @Override
        public Laite[] newArray(int size) {
            return new Laite[size];
        }
    };

    public String getNimi() {
        return nimi;
    }

    public void setNimi(String nimi) {
        this.nimi = nimi;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(nimi);
    }
}
