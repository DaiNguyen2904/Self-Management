package com.example.lifemanager.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.lifemanager.data.entity.Habit;

import java.util.List;

@Dao
public interface HabitDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(Habit habit);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Habit habit);

    @Update
    int update(Habit habit);

    @Delete
    int delete(Habit habit);

    @Query("UPDATE habits SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE habits_id = :id")
    int softDeleteById(long id, long now);

    @Query("DELETE FROM habits WHERE habits_id = :id")
    int deletePhysical(long id);

    @Query("SELECT * FROM habits WHERE is_deleted = 0 ORDER BY habits_id")
    LiveData<List<Habit>> observeAll();

    @Query("SELECT * FROM habits WHERE is_deleted = 0 ORDER BY habits_id")
    List<Habit> getAllSync();

    @Query("SELECT * FROM habits WHERE habits_id = :id LIMIT 1")
    Habit getByIdSync(long id);

    @Query("SELECT COUNT(*) FROM habits WHERE is_deleted = 0 AND name = :name COLLATE NOCASE AND habits_id != :excludeId")
    int countByName(String name, long excludeId);

    @Query("SELECT * FROM habits WHERE is_dirty = 1")
    List<Habit> getDirtySync();
}
