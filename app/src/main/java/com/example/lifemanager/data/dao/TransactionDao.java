package com.example.lifemanager.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.lifemanager.data.entity.TransactionEntity;
import com.example.lifemanager.data.model.CategorySpending;
import com.example.lifemanager.data.model.TransactionWithCategory;

import java.util.List;

@Dao
public interface TransactionDao {

    String SELECT_WITH_CATEGORY = "SELECT t.*, c.name AS category_name, c.color AS category_color, "
            + "c.icon AS category_icon FROM transactions t "
            + "LEFT JOIN categories c ON t.categories_id = c.categories_id ";

    @Insert(onConflict = OnConflictStrategy.ABORT)
    long insert(TransactionEntity transaction);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrReplace(TransactionEntity transaction);

    @Update
    int update(TransactionEntity transaction);

    @Query("UPDATE transactions SET is_deleted = 1, is_dirty = 1, last_modified = :now WHERE transactions_id = :id")
    int softDeleteById(long id, long now);

    @Query("DELETE FROM transactions WHERE transactions_id = :id")
    int deletePhysical(long id);

    @Query("SELECT * FROM transactions WHERE transactions_id = :id LIMIT 1")
    TransactionEntity getByIdSync(long id);

    @Query(SELECT_WITH_CATEGORY + "WHERE t.transactions_id = :id LIMIT 1")
    LiveData<TransactionWithCategory> observeById(long id);

    @Query(SELECT_WITH_CATEGORY
            + "WHERE t.is_deleted = 0 AND (:type = '' OR t.type = :type) "
            + "AND (:categoryId = -1 OR t.categories_id = :categoryId) "
            + "AND t.date BETWEEN :fromDay AND :toDay "
            + "ORDER BY t.date DESC, t.transactions_id DESC")
    LiveData<List<TransactionWithCategory>> filter(String type, long categoryId, long fromDay, long toDay);

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions "
            + "WHERE is_deleted = 0 AND type = :type AND date BETWEEN :fromDay AND :toDay")
    LiveData<Long> observeTotal(String type, long fromDay, long toDay);

    @Query("SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END), 0) "
            + "FROM transactions WHERE is_deleted = 0")
    LiveData<Long> observeBalance();

    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions "
            + "WHERE is_deleted = 0 AND type = 'EXPENSE' AND categories_id = :categoryId AND date BETWEEN :fromDay AND :toDay")
    long getCategoryExpenseSync(long categoryId, long fromDay, long toDay);

    @Query("SELECT c.categories_id AS categories_id, c.name AS name, c.color AS color, c.icon AS icon, "
            + "COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.is_deleted = 0 AND t.categories_id = c.categories_id "
            + "AND t.type = 'EXPENSE' AND t.date BETWEEN :fromDay AND :toDay), 0) AS spent, "
            + "b.amount AS budget "
            + "FROM categories c LEFT JOIN budgets b ON b.categories_id = c.categories_id "
            + "WHERE c.is_deleted = 0 AND c.type = 'EXPENSE' ORDER BY c.categories_id")
    LiveData<List<CategorySpending>> observeCategorySpending(long fromDay, long toDay);

    @Query("SELECT * FROM transactions WHERE is_dirty = 1")
    List<TransactionEntity> getDirtySync();
}
