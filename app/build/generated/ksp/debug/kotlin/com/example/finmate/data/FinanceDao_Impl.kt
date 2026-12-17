package com.example.finmate.`data`

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class FinanceDao_Impl(
  __db: RoomDatabase,
) : FinanceDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfWalletEntity: EntityInsertAdapter<WalletEntity>

  private val __insertAdapterOfCategoryEntity: EntityInsertAdapter<CategoryEntity>

  private val __insertAdapterOfTransactionEntity: EntityInsertAdapter<TransactionEntity>

  private val __insertAdapterOfBudgetEntity: EntityInsertAdapter<BudgetEntity>

  private val __insertAdapterOfSavingGoalEntity: EntityInsertAdapter<SavingGoalEntity>

  private val __deleteAdapterOfWalletEntity: EntityDeleteOrUpdateAdapter<WalletEntity>

  private val __deleteAdapterOfCategoryEntity: EntityDeleteOrUpdateAdapter<CategoryEntity>

  private val __deleteAdapterOfTransactionEntity: EntityDeleteOrUpdateAdapter<TransactionEntity>

  private val __deleteAdapterOfBudgetEntity: EntityDeleteOrUpdateAdapter<BudgetEntity>

  private val __deleteAdapterOfSavingGoalEntity: EntityDeleteOrUpdateAdapter<SavingGoalEntity>

  private val __updateAdapterOfWalletEntity: EntityDeleteOrUpdateAdapter<WalletEntity>

  private val __updateAdapterOfCategoryEntity: EntityDeleteOrUpdateAdapter<CategoryEntity>

  private val __updateAdapterOfTransactionEntity: EntityDeleteOrUpdateAdapter<TransactionEntity>

  private val __updateAdapterOfSavingGoalEntity: EntityDeleteOrUpdateAdapter<SavingGoalEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfWalletEntity = object : EntityInsertAdapter<WalletEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `wallets` (`id`,`name`,`type`,`initialBalance`) VALUES (nullif(?, 0),?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: WalletEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.type)
        statement.bindDouble(4, entity.initialBalance)
      }
    }
    this.__insertAdapterOfCategoryEntity = object : EntityInsertAdapter<CategoryEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `categories` (`id`,`name`,`type`) VALUES (nullif(?, 0),?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CategoryEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.type)
      }
    }
    this.__insertAdapterOfTransactionEntity = object : EntityInsertAdapter<TransactionEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `transactions` (`id`,`title`,`amount`,`type`,`category`,`walletId`,`note`,`date`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TransactionEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindDouble(3, entity.amount)
        statement.bindText(4, entity.type)
        statement.bindText(5, entity.category)
        statement.bindLong(6, entity.walletId)
        statement.bindText(7, entity.note)
        statement.bindLong(8, entity.date)
      }
    }
    this.__insertAdapterOfBudgetEntity = object : EntityInsertAdapter<BudgetEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `budgets` (`id`,`categoryName`,`monthKey`,`limitAmount`) VALUES (nullif(?, 0),?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: BudgetEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.categoryName)
        statement.bindText(3, entity.monthKey)
        statement.bindDouble(4, entity.limitAmount)
      }
    }
    this.__insertAdapterOfSavingGoalEntity = object : EntityInsertAdapter<SavingGoalEntity>() {
      protected override fun createQuery(): String = "INSERT OR ABORT INTO `savings_goals` (`id`,`title`,`targetAmount`,`savedAmount`,`deadline`,`note`) VALUES (nullif(?, 0),?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SavingGoalEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindDouble(3, entity.targetAmount)
        statement.bindDouble(4, entity.savedAmount)
        val _tmpDeadline: Long? = entity.deadline
        if (_tmpDeadline == null) {
          statement.bindNull(5)
        } else {
          statement.bindLong(5, _tmpDeadline)
        }
        statement.bindText(6, entity.note)
      }
    }
    this.__deleteAdapterOfWalletEntity = object : EntityDeleteOrUpdateAdapter<WalletEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `wallets` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: WalletEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__deleteAdapterOfCategoryEntity = object : EntityDeleteOrUpdateAdapter<CategoryEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `categories` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: CategoryEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__deleteAdapterOfTransactionEntity = object : EntityDeleteOrUpdateAdapter<TransactionEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `transactions` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: TransactionEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__deleteAdapterOfBudgetEntity = object : EntityDeleteOrUpdateAdapter<BudgetEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `budgets` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: BudgetEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__deleteAdapterOfSavingGoalEntity = object : EntityDeleteOrUpdateAdapter<SavingGoalEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `savings_goals` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SavingGoalEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__updateAdapterOfWalletEntity = object : EntityDeleteOrUpdateAdapter<WalletEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `wallets` SET `id` = ?,`name` = ?,`type` = ?,`initialBalance` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: WalletEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.type)
        statement.bindDouble(4, entity.initialBalance)
        statement.bindLong(5, entity.id)
      }
    }
    this.__updateAdapterOfCategoryEntity = object : EntityDeleteOrUpdateAdapter<CategoryEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `categories` SET `id` = ?,`name` = ?,`type` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: CategoryEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.type)
        statement.bindLong(4, entity.id)
      }
    }
    this.__updateAdapterOfTransactionEntity = object : EntityDeleteOrUpdateAdapter<TransactionEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `transactions` SET `id` = ?,`title` = ?,`amount` = ?,`type` = ?,`category` = ?,`walletId` = ?,`note` = ?,`date` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: TransactionEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindDouble(3, entity.amount)
        statement.bindText(4, entity.type)
        statement.bindText(5, entity.category)
        statement.bindLong(6, entity.walletId)
        statement.bindText(7, entity.note)
        statement.bindLong(8, entity.date)
        statement.bindLong(9, entity.id)
      }
    }
    this.__updateAdapterOfSavingGoalEntity = object : EntityDeleteOrUpdateAdapter<SavingGoalEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `savings_goals` SET `id` = ?,`title` = ?,`targetAmount` = ?,`savedAmount` = ?,`deadline` = ?,`note` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SavingGoalEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindDouble(3, entity.targetAmount)
        statement.bindDouble(4, entity.savedAmount)
        val _tmpDeadline: Long? = entity.deadline
        if (_tmpDeadline == null) {
          statement.bindNull(5)
        } else {
          statement.bindLong(5, _tmpDeadline)
        }
        statement.bindText(6, entity.note)
        statement.bindLong(7, entity.id)
      }
    }
  }

  public override suspend fun insertWallet(wallet: WalletEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfWalletEntity.insertAndReturnId(_connection, wallet)
    _result
  }

  public override suspend fun insertCategories(categories: List<CategoryEntity>): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfCategoryEntity.insert(_connection, categories)
  }

  public override suspend fun insertCategory(category: CategoryEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfCategoryEntity.insertAndReturnId(_connection, category)
    _result
  }

  public override suspend fun insertTransaction(transaction: TransactionEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfTransactionEntity.insertAndReturnId(_connection, transaction)
    _result
  }

  public override suspend fun upsertBudget(budget: BudgetEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfBudgetEntity.insert(_connection, budget)
  }

  public override suspend fun insertGoal(goal: SavingGoalEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfSavingGoalEntity.insertAndReturnId(_connection, goal)
    _result
  }

  public override suspend fun deleteWallet(wallet: WalletEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfWalletEntity.handle(_connection, wallet)
  }

  public override suspend fun deleteCategory(category: CategoryEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfCategoryEntity.handle(_connection, category)
  }

  public override suspend fun deleteTransaction(transaction: TransactionEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfTransactionEntity.handle(_connection, transaction)
  }

  public override suspend fun deleteBudget(budget: BudgetEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfBudgetEntity.handle(_connection, budget)
  }

  public override suspend fun deleteGoal(goal: SavingGoalEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfSavingGoalEntity.handle(_connection, goal)
  }

  public override suspend fun updateWallet(wallet: WalletEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfWalletEntity.handle(_connection, wallet)
  }

  public override suspend fun updateCategory(category: CategoryEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfCategoryEntity.handle(_connection, category)
  }

  public override suspend fun updateTransaction(transaction: TransactionEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfTransactionEntity.handle(_connection, transaction)
  }

  public override suspend fun updateGoal(goal: SavingGoalEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfSavingGoalEntity.handle(_connection, goal)
  }

  public override suspend fun getWallets(): List<WalletEntity> {
    val _sql: String = "SELECT * FROM wallets ORDER BY id ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfInitialBalance: Int = getColumnIndexOrThrow(_stmt, "initialBalance")
        val _result: MutableList<WalletEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: WalletEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          val _tmpInitialBalance: Double
          _tmpInitialBalance = _stmt.getDouble(_columnIndexOfInitialBalance)
          _item = WalletEntity(_tmpId,_tmpName,_tmpType,_tmpInitialBalance)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getCategories(): List<CategoryEntity> {
    val _sql: String = "SELECT * FROM categories ORDER BY type, name"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _result: MutableList<CategoryEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CategoryEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          _item = CategoryEntity(_tmpId,_tmpName,_tmpType)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getTransactions(): List<TransactionEntity> {
    val _sql: String = "SELECT * FROM transactions ORDER BY date DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfCategory: Int = getColumnIndexOrThrow(_stmt, "category")
        val _columnIndexOfWalletId: Int = getColumnIndexOrThrow(_stmt, "walletId")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _result: MutableList<TransactionEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TransactionEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          val _tmpCategory: String
          _tmpCategory = _stmt.getText(_columnIndexOfCategory)
          val _tmpWalletId: Long
          _tmpWalletId = _stmt.getLong(_columnIndexOfWalletId)
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          val _tmpDate: Long
          _tmpDate = _stmt.getLong(_columnIndexOfDate)
          _item = TransactionEntity(_tmpId,_tmpTitle,_tmpAmount,_tmpType,_tmpCategory,_tmpWalletId,_tmpNote,_tmpDate)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getBudgets(monthKey: String): List<BudgetEntity> {
    val _sql: String = "SELECT * FROM budgets WHERE monthKey = ? ORDER BY categoryName"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, monthKey)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCategoryName: Int = getColumnIndexOrThrow(_stmt, "categoryName")
        val _columnIndexOfMonthKey: Int = getColumnIndexOrThrow(_stmt, "monthKey")
        val _columnIndexOfLimitAmount: Int = getColumnIndexOrThrow(_stmt, "limitAmount")
        val _result: MutableList<BudgetEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BudgetEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpCategoryName: String
          _tmpCategoryName = _stmt.getText(_columnIndexOfCategoryName)
          val _tmpMonthKey: String
          _tmpMonthKey = _stmt.getText(_columnIndexOfMonthKey)
          val _tmpLimitAmount: Double
          _tmpLimitAmount = _stmt.getDouble(_columnIndexOfLimitAmount)
          _item = BudgetEntity(_tmpId,_tmpCategoryName,_tmpMonthKey,_tmpLimitAmount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAllBudgets(): List<BudgetEntity> {
    val _sql: String = "SELECT * FROM budgets ORDER BY monthKey DESC, categoryName"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCategoryName: Int = getColumnIndexOrThrow(_stmt, "categoryName")
        val _columnIndexOfMonthKey: Int = getColumnIndexOrThrow(_stmt, "monthKey")
        val _columnIndexOfLimitAmount: Int = getColumnIndexOrThrow(_stmt, "limitAmount")
        val _result: MutableList<BudgetEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BudgetEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpCategoryName: String
          _tmpCategoryName = _stmt.getText(_columnIndexOfCategoryName)
          val _tmpMonthKey: String
          _tmpMonthKey = _stmt.getText(_columnIndexOfMonthKey)
          val _tmpLimitAmount: Double
          _tmpLimitAmount = _stmt.getDouble(_columnIndexOfLimitAmount)
          _item = BudgetEntity(_tmpId,_tmpCategoryName,_tmpMonthKey,_tmpLimitAmount)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getGoals(): List<SavingGoalEntity> {
    val _sql: String = "SELECT * FROM savings_goals ORDER BY id DESC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfTargetAmount: Int = getColumnIndexOrThrow(_stmt, "targetAmount")
        val _columnIndexOfSavedAmount: Int = getColumnIndexOrThrow(_stmt, "savedAmount")
        val _columnIndexOfDeadline: Int = getColumnIndexOrThrow(_stmt, "deadline")
        val _columnIndexOfNote: Int = getColumnIndexOrThrow(_stmt, "note")
        val _result: MutableList<SavingGoalEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SavingGoalEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpTargetAmount: Double
          _tmpTargetAmount = _stmt.getDouble(_columnIndexOfTargetAmount)
          val _tmpSavedAmount: Double
          _tmpSavedAmount = _stmt.getDouble(_columnIndexOfSavedAmount)
          val _tmpDeadline: Long?
          if (_stmt.isNull(_columnIndexOfDeadline)) {
            _tmpDeadline = null
          } else {
            _tmpDeadline = _stmt.getLong(_columnIndexOfDeadline)
          }
          val _tmpNote: String
          _tmpNote = _stmt.getText(_columnIndexOfNote)
          _item = SavingGoalEntity(_tmpId,_tmpTitle,_tmpTargetAmount,_tmpSavedAmount,_tmpDeadline,_tmpNote)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun countTransactionsForWallet(walletId: Long): Int {
    val _sql: String = "SELECT COUNT(*) FROM transactions WHERE walletId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, walletId)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun countTransactionsForCategory(categoryName: String): Int {
    val _sql: String = "SELECT COUNT(*) FROM transactions WHERE category = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, categoryName)
        val _result: Int
        if (_stmt.step()) {
          val _tmp: Int
          _tmp = _stmt.getLong(0).toInt()
          _result = _tmp
        } else {
          _result = 0
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
