package com.example.lifemanager.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Bảng habit_logs: lịch sử hoàn thành thói quen.
 * Chỉ mục duy nhất (habits_id, date) đảm bảo một thói quen chỉ được ghi nhận
 * hoàn thành tối đa một lần trong một ngày.
 */
@Entity(tableName = "habit_logs",
        foreignKeys = @ForeignKey(entity = Habit.class,
                parentColumns = "habits_id",
                childColumns = "habits_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = {"habits_id", "date"}, unique = true)})
public class HabitLog {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "habit_logs_id")
    private long id;

    @ColumnInfo(name = "habits_id")
    private long habitId;

    /** Ngày hoàn thành (epochDay). */
    @ColumnInfo(name = "date")
    private long date;

    @ColumnInfo(name = "completed_at")
    private long completedAt;

    @ColumnInfo(name = "is_dirty")
    private boolean isDirty = true;

    @ColumnInfo(name = "is_deleted")
    private boolean isDeleted = false;

    @ColumnInfo(name = "last_modified")
    private long lastModified = System.currentTimeMillis();

    public HabitLog() {
    }

    @Ignore
    public HabitLog(long habitId, long date) {
        this.habitId = habitId;
        this.date = date;
        this.completedAt = System.currentTimeMillis();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getHabitId() {
        return habitId;
    }

    public void setHabitId(long habitId) {
        this.habitId = habitId;
    }

    public long getDate() {
        return date;
    }

    public void setDate(long date) {
        this.date = date;
    }

    public long getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(long completedAt) {
        this.completedAt = completedAt;
    }

    public boolean isDirty() {
        return isDirty;
    }

    public void setDirty(boolean dirty) {
        isDirty = dirty;
    }

    public boolean isDeleted() {
        return isDeleted;
    }

    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }

    public long getLastModified() {
        return lastModified;
    }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }
}
