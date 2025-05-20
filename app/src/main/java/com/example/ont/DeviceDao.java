package com.example.ont;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DeviceDao {
    @Insert
    long insert(Device device);

    @Query("SELECT * FROM devices ORDER BY id DESC LIMIT 1")
    Device getLatestDevice();
}
