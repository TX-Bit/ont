package com.example.ont.database;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;


@Dao
public interface DeviceDao {
    @Insert
    long insert(Device device);

    @Query("SELECT * FROM device ORDER BY id DESC LIMIT 1")
    Device getLatestDevice();
}
