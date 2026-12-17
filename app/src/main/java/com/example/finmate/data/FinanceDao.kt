package com.example.finmate.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface FinanceDao {
    @Query("SELECT * FROM wallets ORDER BY id ASC")
    suspend fun getWallets(): List<WalletEntity>

    @Insert
    suspend fun insertWallet(wallet: WalletEntity): Long

    @Update
    suspend fun updateWallet(wallet: WalletEntity)

    @Delete
    suspend fun deleteWallet(wallet: WalletEntity)

    @Query("SELECT * FROM categories ORDER BY type, name")
    suspend fun getCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Delete
    suspend fun deleteCategory(category: CategoryEntity)

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    suspend fun getTransactions(): List<TransactionEntity>

    @Insert
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Query("SELECT * FROM budgets WHERE monthKey = :monthKey ORDER BY categoryName")
    suspend fun getBudgets(monthKey: String): List<BudgetEntity>

    @Query("SELECT * FROM budgets ORDER BY monthKey DESC, categoryName")
    suspend fun getAllBudgets(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: BudgetEntity)

    @Delete
    suspend fun deleteBudget(budget: BudgetEntity)

    @Query("SELECT * FROM savings_goals ORDER BY id DESC")
    suspend fun getGoals(): List<SavingGoalEntity>

    @Insert
    suspend fun insertGoal(goal: SavingGoalEntity): Long

    @Update
    suspend fun updateGoal(goal: SavingGoalEntity)

    @Delete
    suspend fun deleteGoal(goal: SavingGoalEntity)

    @Query("SELECT COUNT(*) FROM transactions WHERE walletId = :walletId")
    suspend fun countTransactionsForWallet(walletId: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE category = :categoryName")
    suspend fun countTransactionsForCategory(categoryName: String): Int
}