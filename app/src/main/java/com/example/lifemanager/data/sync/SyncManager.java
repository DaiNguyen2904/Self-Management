package com.example.lifemanager.data.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.lifemanager.data.database.AppDatabase;
import com.example.lifemanager.data.entity.Budget;
import com.example.lifemanager.data.entity.Category;
import com.example.lifemanager.data.entity.Habit;
import com.example.lifemanager.data.entity.HabitLog;
import com.example.lifemanager.data.entity.Note;
import com.example.lifemanager.data.entity.Task;
import com.example.lifemanager.data.entity.TransactionEntity;
import com.example.lifemanager.utils.AppExecutors;
import com.example.lifemanager.utils.ResultCallback;
import com.example.lifemanager.utils.SessionManager;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/**
 * Quản lý đồng bộ hai chiều Offline-First và Realtime với Cloud Firestore.
 * Đường dẫn: users/{username}/{collectionName}/{itemId}
 */
public class SyncManager {

    private static final String TAG = "SyncManager";
    private static volatile SyncManager instance;

    private final Context appContext;
    private final FirebaseFirestore firestore;
    private final AppDatabase database;
    private final AppExecutors executors;
    private final List<ListenerRegistration> listeners = new ArrayList<>();
    private String activeUsername = null;

    private SyncManager(@NonNull Context context) {
        appContext = context.getApplicationContext();
        firestore = FirebaseFirestore.getInstance();
        database = AppDatabase.getInstance(appContext);
        executors = AppExecutors.getInstance();
    }

    @NonNull
    public static SyncManager getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (SyncManager.class) {
                if (instance == null) {
                    instance = new SyncManager(context);
                }
            }
        }
        return instance;
    }

    public synchronized void startRealtimeSync() {
        String username = SessionManager.getInstance(appContext).getCurrentUsername();
        if (username == null || username.isEmpty()) {
            stopRealtimeSync();
            return;
        }
        if (username.equals(activeUsername) && !listeners.isEmpty()) {
            return;
        }
        stopRealtimeSync();
        activeUsername = username;

        // Bắt đầu lắng nghe thay đổi thời gian thực từ Firestore
        listenCollection(username, "notes", Note.class);
        listenCollection(username, "transactions", TransactionEntity.class);
        listenCollection(username, "categories", Category.class);
        listenCollection(username, "budgets", Budget.class);
        listenCollection(username, "tasks", Task.class);
        listenCollection(username, "habits", Habit.class);
        listenCollection(username, "habit_logs", HabitLog.class);

        // Chạy đồng bộ đầy đủ
        sync(null);
    }

    public synchronized void stopRealtimeSync() {
        for (ListenerRegistration reg : listeners) {
            reg.remove();
        }
        listeners.clear();
        activeUsername = null;
    }

    public void sync(@Nullable ResultCallback<Boolean> callback) {
        String username = SessionManager.getInstance(appContext).getCurrentUsername();
        if (username == null || username.isEmpty()) {
            if (callback != null) {
                executors.mainThread().execute(() -> callback.onResult(false));
            }
            return;
        }

        executors.diskIO().execute(() -> {
            try {
                syncNotes(username);
                syncTransactions(username);
                syncCategories(username);
                syncBudgets(username);
                syncTasks(username);
                syncHabits(username);
                syncHabitLogs(username);

                if (callback != null) {
                    executors.mainThread().execute(() -> callback.onResult(true));
                }
            } catch (Exception e) {
                Log.e(TAG, "Sync failed", e);
                if (callback != null) {
                    executors.mainThread().execute(() -> callback.onResult(false));
                }
            }
        });
    }

    private <T> void listenCollection(String username, String col, Class<T> clazz) {
        ListenerRegistration reg = firestore.collection("users").document(username).collection(col)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    executors.diskIO().execute(() -> {
                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                            if (dc.getType() == DocumentChange.Type.REMOVED) {
                                processDeletion(col, dc.getDocument().getId());
                            } else {
                                DocumentSnapshot doc = dc.getDocument();
                                T remote = doc.toObject(clazz);
                                if (remote != null) {
                                    processRemoteItem(doc.getId(), remote);
                                }
                            }
                        }
                    });
                });
        listeners.add(reg);
    }

    private void processDeletion(String col, String docId) {
        try {
            long id = Long.parseLong(docId);
            switch (col) {
                case "notes":
                    database.noteDao().deletePhysical(id);
                    break;
                case "transactions":
                    database.transactionDao().deletePhysical(id);
                    break;
                case "categories":
                    database.categoryDao().deletePhysical(id);
                    break;
                case "budgets":
                    database.budgetDao().deletePhysical(id);
                    break;
                case "tasks":
                    database.taskDao().deletePhysical(id);
                    break;
                case "habits":
                    database.habitDao().deletePhysical(id);
                    break;
                case "habit_logs":
                    database.habitLogDao().deletePhysical(id);
                    break;
            }
        } catch (Exception e) {
            Log.e(TAG, "Process deletion error", e);
        }
    }

    private void processRemoteItem(String docId, Object remote) {
        try {
            long id = Long.parseLong(docId);
            if (remote instanceof Note) {
                Note r = (Note) remote;
                r.setId(id);
                Note local = database.noteDao().getByIdSync(id);
                if (r.isDeleted()) {
                    database.noteDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.noteDao().insertOrReplace(r);
                }
            } else if (remote instanceof TransactionEntity) {
                TransactionEntity r = (TransactionEntity) remote;
                r.setId(id);
                TransactionEntity local = database.transactionDao().getByIdSync(id);
                if (r.isDeleted()) {
                    database.transactionDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.transactionDao().insertOrReplace(r);
                }
            } else if (remote instanceof Category) {
                Category r = (Category) remote;
                r.setId(id);
                Category local = database.categoryDao().getByIdSync(id);
                if (r.isDeleted()) {
                    database.categoryDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.categoryDao().insertOrReplace(r);
                }
            } else if (remote instanceof Budget) {
                Budget r = (Budget) remote;
                r.setId(id);
                Budget local = database.budgetDao().getByCategorySync(r.getCategoryId());
                if (r.isDeleted()) {
                    database.budgetDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.budgetDao().upsert(r);
                }
            } else if (remote instanceof Task) {
                Task r = (Task) remote;
                r.setId(id);
                Task local = database.taskDao().getByIdSync(id);
                if (r.isDeleted()) {
                    database.taskDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.taskDao().insertOrReplace(r);
                }
            } else if (remote instanceof Habit) {
                Habit r = (Habit) remote;
                r.setId(id);
                Habit local = database.habitDao().getByIdSync(id);
                if (r.isDeleted()) {
                    database.habitDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.habitDao().insertOrReplace(r);
                }
            } else if (remote instanceof HabitLog) {
                HabitLog r = (HabitLog) remote;
                r.setId(id);
                HabitLog local = database.habitLogDao().getByIdSync(id);
                if (r.isDeleted()) {
                    database.habitLogDao().deletePhysical(id);
                } else if (local == null || r.getLastModified() > local.getLastModified()) {
                    r.setDirty(false);
                    database.habitLogDao().insertOrReplace(r);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Process remote item error", e);
        }
    }

    private void syncNotes(@NonNull String username) throws Exception {
        String col = "notes";
        List<Note> dirty = database.noteDao().getDirtySync();
        for (Note item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.noteDao().insertOrReplace(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Note remote = doc.toObject(Note.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private void syncTransactions(@NonNull String username) throws Exception {
        String col = "transactions";
        List<TransactionEntity> dirty = database.transactionDao().getDirtySync();
        for (TransactionEntity item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.transactionDao().insertOrReplace(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            TransactionEntity remote = doc.toObject(TransactionEntity.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private void syncCategories(@NonNull String username) throws Exception {
        String col = "categories";
        List<Category> dirty = database.categoryDao().getDirtySync();
        for (Category item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.categoryDao().insertOrReplace(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Category remote = doc.toObject(Category.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private void syncBudgets(@NonNull String username) throws Exception {
        String col = "budgets";
        List<Budget> dirty = database.budgetDao().getDirtySync();
        for (Budget item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.budgetDao().upsert(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Budget remote = doc.toObject(Budget.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private void syncTasks(@NonNull String username) throws Exception {
        String col = "tasks";
        List<Task> dirty = database.taskDao().getDirtySync();
        for (Task item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.taskDao().insertOrReplace(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Task remote = doc.toObject(Task.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private void syncHabits(@NonNull String username) throws Exception {
        String col = "habits";
        List<Habit> dirty = database.habitDao().getDirtySync();
        for (Habit item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.habitDao().insertOrReplace(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Habit remote = doc.toObject(Habit.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private void syncHabitLogs(@NonNull String username) throws Exception {
        String col = "habit_logs";
        List<HabitLog> dirty = database.habitLogDao().getDirtySync();
        for (HabitLog item : dirty) {
            item.setDirty(false);
            if (!item.isDeleted()) {
                database.habitLogDao().insertOrReplace(item);
            }
            tasksAwait(firestore.collection("users").document(username).collection(col)
                    .document(String.valueOf(item.getId())).set(item));
        }

        QuerySnapshot snapshot = tasksAwait(
                firestore.collection("users").document(username).collection(col).get());
        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            HabitLog remote = doc.toObject(HabitLog.class);
            if (remote == null) continue;
            processRemoteItem(doc.getId(), remote);
        }
    }

    private static <T> T tasksAwait(com.google.android.gms.tasks.Task<T> task) throws Exception {
        return com.google.android.gms.tasks.Tasks.await(task);
    }
}
