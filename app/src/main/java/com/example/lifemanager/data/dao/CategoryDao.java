package com.example.lifemanager.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.lifemanager.data.entity.Category;

import java.util.List;

@Dao
public interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(Category category);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Category category);

    @Update
    int update(Category category);

    @Delete
    int delete(Category category);

    @Query("UPDATE categories SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE categories_id = :id")
    int softDeleteById(long id, long now);

    @Query("DELETE FROM categories WHERE categories_id = :id")
    int deletePhysical(long id);

    @Query("SELECT * FROM categories WHERE is_deleted = 0 "
            + "ORDER BY CASE WHEN type = 'EXPENSE' THEN 0 ELSE 1 END, categories_id")
    LiveData<List<Category>> observeAll();

    @Query("SELECT * FROM categories WHERE is_deleted = 0 AND type = :type ORDER BY categories_id")
    LiveData<List<Category>> observeByType(String type);

    @Query("SELECT * FROM categories WHERE categories_id = :id LIMIT 1")
    Category getByIdSync(long id);

    @Query("SELECT COUNT(*) FROM categories "
            + "WHERE is_deleted = 0 AND name = :name COLLATE NOCASE AND type = :type AND categories_id != :excludeId")
    int countByName(String name, String type, long excludeId);

    @Query("SELECT * FROM categories WHERE is_deleted = 0 AND type = :type ORDER BY categories_id")
    List<Category> getByTypeSync(String type);

    @Query("SELECT * FROM categories WHERE is_dirty = 1")
    List<Category> getDirtySync();
}
