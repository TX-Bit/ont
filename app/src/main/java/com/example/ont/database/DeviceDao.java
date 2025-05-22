package com.example.ont.database;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface DeviceDao {

    @Insert
    long insert(Device device);

    @Insert
    void insertAll(Device... devices);  // useampi kerralla

    @Update
    void update(Device device);

    @Delete
    void delete(Device device);

    @Query("DELETE FROM devices")
    void deleteAll();

    @Query("SELECT * FROM devices ORDER BY make ASC")
    List<Device> getAllDevices();

    @Query("SELECT * FROM devices WHERE id = :id LIMIT 1")
    Device getDeviceById(int id);

    @Query("SELECT * FROM devices WHERE make LIKE :make OR model LIKE :model")
    List<Device> searchByMakeOrModel(String make, String model);

    //insert latest device
    @Insert
    void insertLatestDevice(Device device);

    @Delete
    void deleteDevice (List<Device> devices);


}
