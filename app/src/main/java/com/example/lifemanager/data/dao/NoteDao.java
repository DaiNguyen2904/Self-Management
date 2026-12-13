package com.example.lifemanager.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.lifemanager.data.entity.Note;

import java.util.List;

@Dao
public interface NoteDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(Note note);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Note note);

    @Update
    int update(Note note);

    @Query("UPDATE notes SET content = :content, updated_at = :updatedAt, is_dirty = 1, last_modified = :updatedAt WHERE notes_id = :id")
    int updateContent(long id, String content, long updatedAt);

    @Query("UPDATE notes SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE notes_id = :id")
    int softDeleteById(long id, long now);

    @Query("DELETE FROM notes WHERE notes_id = :id")
    int deletePhysical(long id);

    @Query("SELECT * FROM notes WHERE is_deleted = 0 ORDER BY updated_at DESC")
    LiveData<List<Note>> observeAll();

    @Query("SELECT * FROM notes WHERE notes_id = :id LIMIT 1")
    Note getByIdSync(long id);

    @Query("SELECT * FROM notes WHERE is_dirty = 1")
    List<Note> getDirtySync();
}
