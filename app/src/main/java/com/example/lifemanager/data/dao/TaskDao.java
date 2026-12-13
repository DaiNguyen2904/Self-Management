package com.example.lifemanager.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.lifemanager.data.entity.Task;

import java.util.List;

@Dao
public interface TaskDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(Task task);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(Task task);

    @Update
    int update(Task task);

    @Delete
    int delete(Task task);

    @Query("UPDATE tasks SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE tasks_id = :id")
    int softDeleteById(long id, long now);

    @Query("DELETE FROM tasks WHERE tasks_id = :id")
    int deletePhysical(long id);

    /** Sắp xếp mặc định: có hạn trước, hạn gần trước, ưu tiên cao trước. */
    @Query("SELECT * FROM tasks WHERE is_deleted = 0 ORDER BY CASE WHEN due_date IS NULL THEN 1 ELSE 0 END, "
            + "due_date ASC, priority DESC, tasks_id DESC")
    LiveData<List<Task>> observeAll();

    @Query("SELECT * FROM tasks WHERE tasks_id = :id LIMIT 1")
    LiveData<Task> observeById(long id);

    @Query("SELECT * FROM tasks WHERE tasks_id = :id LIMIT 1")
    Task getByIdSync(long id);

    @Query("UPDATE tasks SET status = :status, completed_at = :completedAt, updated_at = :updatedAt, "
            + "is_dirty = 1, last_modified = :updatedAt WHERE tasks_id = :id")
    int updateStatus(long id, String status, Long completedAt, long updatedAt);

    /** Công việc chưa hoàn thành có hạn đến trước hoặc bằng ngày chỉ định (dùng cho thông báo). */
    @Query("SELECT * FROM tasks WHERE is_deleted = 0 AND status != 'DONE' AND due_date IS NOT NULL "
            + "AND due_date <= :untilDay ORDER BY due_date ASC")
    List<Task> getUnfinishedDueUntilSync(long untilDay);

    /** Công việc chưa hoàn thành có thời điểm nhắc nhở trong tương lai. */
    @Query("SELECT * FROM tasks WHERE is_deleted = 0 AND status != 'DONE' AND reminder_at IS NOT NULL "
            + "AND reminder_at > :now")
    List<Task> getUpcomingRemindersSync(long now);

    @Query("SELECT * FROM tasks WHERE is_deleted = 0 AND reminder_at IS NOT NULL")
    List<Task> getAllWithReminderSync();

    @Query("SELECT * FROM tasks WHERE is_dirty = 1")
    List<Task> getDirtySync();
}
