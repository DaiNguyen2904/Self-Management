package com.example.lifemanager.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Bảng budgets: ngân sách chi tiêu hằng tháng cho từng danh mục chi.
 * Mỗi danh mục chỉ có tối đa một ngân sách (unique categories_id).
 */
@Entity(tableName = "budgets",
        foreignKeys = @ForeignKey(entity = Category.class,
                parentColumns = "categories_id",
                childColumns = "categories_id",
                onDelete = ForeignKey.CASCADE),
        indices = {@Index(value = "categories_id", unique = true)})
public class Budget {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "budgets_id")
    private long id;

    @ColumnInfo(name = "categories_id")
    private long categoryId;

    @ColumnInfo(name = "amount")
    private long amount;

    @ColumnInfo(name = "updated_at")
    private long updatedAt;

    @ColumnInfo(name = "is_dirty")
    private boolean isDirty = true;

    @ColumnInfo(name = "is_deleted")
    private boolean isDeleted = false;

    @ColumnInfo(name = "last_modified")
    private long lastModified = System.currentTimeMillis();

    public Budget() {
    }

    @Ignore
    public Budget(long categoryId, long amount) {
        this.categoryId = categoryId;
        this.amount = amount;
        this.updatedAt = System.currentTimeMillis();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(long categoryId) {
        this.categoryId = categoryId;
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        this.amount = amount;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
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
