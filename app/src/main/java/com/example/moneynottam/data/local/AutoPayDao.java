package com.example.moneynottam.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import com.example.moneynottam.data.model.AutoPayRule;
import java.util.List;

@Dao
public interface AutoPayDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(AutoPayRule rule);

    @Update
    void update(AutoPayRule rule);

    @Delete
    void delete(AutoPayRule rule);

    @Query("SELECT * FROM autopay_rules ORDER BY active DESC, id DESC")
    LiveData<List<AutoPayRule>> getAllRules();

    @Query("SELECT * FROM autopay_rules WHERE active = 1")
    List<AutoPayRule> getActiveRulesSync();

    @Query("SELECT * FROM autopay_rules WHERE id = :id LIMIT 1")
    AutoPayRule getRuleByIdSync(long id);

    @Query("SELECT COUNT(id) FROM autopay_rules WHERE active = 1")
    LiveData<Integer> getActiveRulesCount();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM autopay_rules WHERE active = 1 AND frequency = 'DAILY'")
    LiveData<Double> getTotalDailyAutoPayAmount();

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM autopay_rules WHERE active = 1 AND frequency = 'DAILY'")
    double getTotalDailyAutoPayAmountSync();
}
