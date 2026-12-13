package com.example.lifemanager.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.lifemanager.data.entity.Budget;

import java.util.List;

@Dao
public interface BudgetDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long upsert(Budget budget);

    @Query("UPDATE budgets SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE categories_id = :categoryId")
    int softDeleteByCategory(long categoryId, long now);

    @Query("DELETE FROM budgets WHERE budgets_id = :id")
    int deletePhysical(long id);

    @Query("DELETE FROM budgets WHERE categories_id = :categoryId")
    int deleteByCategory(long categoryId);

    @Query("SELECT * FROM budgets WHERE categories_id = :categoryId LIMIT 1")
    Budget getByCategorySync(long categoryId);

    @Query("SELECT * FROM budgets WHERE is_dirty = 1")
    List<Budget> getDirtySync();
}
