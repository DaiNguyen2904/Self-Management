package com.example.lifemanager.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.lifemanager.data.entity.HabitLog;

import java.util.List;

@Dao
public interface HabitLogDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long insert(HabitLog log);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(HabitLog log);

    @Query("UPDATE habit_logs SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE habits_id = :habitId AND date = :date")
    int softDelete(long habitId, long date, long now);

    @Query("DELETE FROM habit_logs WHERE habit_logs_id = :id")
    int deletePhysical(long id);

    @Query("DELETE FROM habit_logs WHERE habits_id = :habitId AND date = :date")
    int delete(long habitId, long date);

    @Query("SELECT * FROM habit_logs WHERE is_deleted = 0 ORDER BY date ASC")
    LiveData<List<HabitLog>> observeAll();

    @Query("SELECT COUNT(*) FROM habit_logs WHERE is_deleted = 0 AND habits_id = :habitId AND date = :date")
    int countForDay(long habitId, long date);

    @Query("SELECT * FROM habit_logs WHERE habit_logs_id = :id LIMIT 1")
    HabitLog getByIdSync(long id);

    @Query("SELECT * FROM habit_logs WHERE is_dirty = 1")
    List<HabitLog> getDirtySync();
}
