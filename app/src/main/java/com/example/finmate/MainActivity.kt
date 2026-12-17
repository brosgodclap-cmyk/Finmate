package com.example.finmate

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.example.finmate.data.BudgetEntity
import com.example.finmate.data.CategoryEntity
import com.example.finmate.data.FinMateDatabase
import com.example.finmate.data.FinanceDao
import com.example.finmate.data.SavingGoalEntity
import com.example.finmate.data.TransactionEntity
import com.example.finmate.data.WalletEntity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    companion object {
        private const val BUDGET_CHANNEL_ID = "budget_alerts"
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var contentContainer: FrameLayout
    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var fabAdd: FloatingActionButton
    private lateinit var database: FinMateDatabase
    private lateinit var dao: FinanceDao
    private val prefs: SharedPreferences by lazy {
        val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        getSharedPreferences("finmate_preferences_$uid", MODE_PRIVATE)
    }

    private var currentPage = "home"
    private var transactionFilter = "ALL"
    private var transactionQuery = ""

    private var wallets: List<WalletEntity> = emptyList()
    private var categories: List<CategoryEntity> = emptyList()
    private var transactions: List<TransactionEntity> = emptyList()
    private var budgets: List<BudgetEntity> = emptyList()
    private var goals: List<SavingGoalEntity> = emptyList()

    private val backupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) exportBackup(uri)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            startActivity(
                android.content.Intent(this, AuthActivity::class.java).apply {
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            )
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        toolbar = findViewById(R.id.toolbar)
        contentContainer = findViewById(R.id.contentContainer)
        bottomNavigation = findViewById(R.id.bottomNavigation)
        fabAdd = findViewById(R.id.fabAdd)
        database = FinMateDatabase.getInstance(this, uid)
        dao = database.financeDao()

        createNotificationChannel()
        requestNotificationPermissionIfNeeded()

        bottomNavigation.setOnItemSelectedListener { item ->
            currentPage = when (item.itemId) {
                R.id.nav_home -> "home"
                R.id.nav_transactions -> "transactions"
                R.id.nav_wallets -> "wallets"
                R.id.nav_reports -> "reports"
                else -> "more"
            }
            renderPage()
            true
        }

        fabAdd.setOnClickListener { handleAddAction() }
        initializeDatabase()
    }

    private fun initializeDatabase() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                if (dao.getCategories().isEmpty()) {
                    val defaults = listOf(
                        "Ăn uống" to "EXPENSE",
                        "Di chuyển" to "EXPENSE",
                        "Mua sắm" to "EXPENSE",
                        "Hóa đơn" to "EXPENSE",
                        "Giải trí" to "EXPENSE",
                        "Sức khỏe" to "EXPENSE",
                        "Giáo dục" to "EXPENSE",
                        "Khác" to "EXPENSE",
                        "Lương" to "INCOME",
                        "Thưởng" to "INCOME",
                        "Đầu tư" to "INCOME",
                        "Bán hàng" to "INCOME",
                        "Khác" to "INCOME"
                    ).map { CategoryEntity(name = it.first, type = it.second) }
                    dao.insertCategories(defaults)
                }
                if (dao.getWallets().isEmpty()) {
                    dao.insertWallet(WalletEntity(name = "Ví tiền mặt", type = "Tiền mặt", initialBalance = 0.0))
                }
            }
            refreshData()
        }
    }

    private suspend fun refreshData() {
        withContext(Dispatchers.IO) {
            wallets = dao.getWallets()
            categories = dao.getCategories()
            transactions = dao.getTransactions()
            budgets = dao.getBudgets(currentMonthKey())
            goals = dao.getGoals()
        }
        checkBudgetAlerts()
        renderPage()
    }

    private fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    private fun monthBounds(): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = (start.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        return start.timeInMillis to end.timeInMillis
    }

    private fun money(value: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
        return "${formatter.format(value.toLong())} đ"
    }

    private fun formattedDate(timestamp: Long): String =
        SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(Date(timestamp))

    private fun incomeThisMonth(): Double {
        val (start, end) = monthBounds()
        return transactions.filter { it.type == "INCOME" && it.date >= start && it.date < end }.sumOf { it.amount }
    }

    private fun expenseThisMonth(): Double {
        val (start, end) = monthBounds()
        return transactions.filter { it.type == "EXPENSE" && it.date >= start && it.date < end }.sumOf { it.amount }
    }

    private fun walletBalance(wallet: WalletEntity): Double {
        val movement = transactions.filter { it.walletId == wallet.id }.sumOf {
            if (it.type == "INCOME") it.amount else -it.amount
        }
        return wallet.initialBalance + movement
    }

    private fun totalBalance(): Double = wallets.sumOf { walletBalance(it) }

    private fun renderPage() {
        val titles = mapOf(
            "home" to "FinMate",
            "transactions" to "Giao dịch",
            "wallets" to "Ví của tôi",
            "budgets" to "Ngân sách",
            "goals" to "Mục tiêu tiết kiệm",
            "categories" to "Danh mục",
            "reports" to "Báo cáo tài chính",
            "profile" to "Tài khoản",
            "more" to "Tiện ích"
        )
        toolbar.title = titles[currentPage] ?: "FinMate"
        fabAdd.visibility = if (currentPage in setOf("transactions", "wallets", "budgets", "goals", "categories")) View.VISIBLE else View.GONE
        fabAdd.contentDescription = when (currentPage) {
            "transactions" -> "Thêm giao dịch"
            "wallets" -> "Thêm ví"
            "budgets" -> "Thêm ngân sách"
            "goals" -> "Thêm mục tiêu"
            "categories" -> "Thêm danh mục"
            else -> "Thêm mới"
        }

        contentContainer.removeAllViews()
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        scroll.addView(body)
        contentContainer.addView(scroll)

        when (currentPage) {
            "home" -> renderHome(body)
            "transactions" -> renderTransactions(body)
            "wallets" -> renderWallets(body)
            "budgets" -> renderBudgets(body)
            "goals" -> renderGoals(body)
            "categories" -> renderCategories(body)
            "reports" -> renderReports(body)
            "profile" -> renderProfile(body)
            else -> renderMore(body)
        }
    }

    private fun handleAddAction() {
        when (currentPage) {
            "transactions" -> showTransactionDialog()
            "wallets" -> showWalletDialog()
            "budgets" -> showBudgetDialog()
            "goals" -> showGoalDialog()
            "categories" -> showCategoryDialog()
        }
    }

    private fun renderHome(body: LinearLayout) {
        val name = prefs.getString("display_name", "bạn")?.ifBlank { "bạn" } ?: "bạn"
        body.addView(text("Xin chào, $name 👋", 23f, color(R.color.finmate_text), true))
        body.addView(text("Cùng xem tình hình tài chính của bạn hôm nay.", 14f, color(R.color.finmate_muted)))
        space(body, 18)

        val balanceContent = column().apply {
            addView(text("TỔNG SỐ DƯ", 12f, 0xFFD7F0E9.toInt(), true))
            space(this, 8)
            addView(text(money(totalBalance()), 29f, android.graphics.Color.WHITE, true))
            space(this, 7)
            addView(text("Tổng số dư của tất cả ví", 13f, 0xFFD7F0E9.toInt()))
        }
        makeCard(body, balanceContent, color(R.color.finmate_primary), 22)
        space(body, 14)

        val statsRow = row()
        statsRow.addView(statCard("Thu nhập tháng này", money(incomeThisMonth()), "↗", color(R.color.finmate_income)), weightedParams())
        statsRow.addView(spaceView(10, 1))
        statsRow.addView(statCard("Chi tiêu tháng này", money(expenseThisMonth()), "↘", color(R.color.finmate_expense)), weightedParams())
        body.addView(statsRow)
        space(body, 22)

        sectionHeading(body, "Giao dịch gần đây", "Xem tất cả") {
            openPage("transactions")
        }
        val recent = transactions.take(5)
        if (recent.isEmpty()) {
            emptyState(body, "Chưa có giao dịch", "Thêm khoản thu hoặc chi đầu tiên để bắt đầu theo dõi tài chính.")
        } else {
            recent.forEach { addTransactionCard(body, it) }
        }
        space(body, 18)
        sectionHeading(body, "Ví của bạn", "Quản lý ví") { openPage("wallets") }
        if (wallets.isEmpty()) {
            emptyState(body, "Chưa có ví", "Tạo ví để bắt đầu quản lý số dư.")
        } else {
            wallets.take(2).forEach { wallet ->
                val content = row().apply {
                    addView(text(walletIcon(wallet.type), 25f))
                    spaceView(12, 1).also { addView(it) }
                    addView(column().apply {
                        addView(text(wallet.name, 15f, color(R.color.finmate_text), true))
                        addView(text(wallet.type, 12f, color(R.color.finmate_muted)))
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                    addView(text(money(walletBalance(wallet)), 15f, color(R.color.finmate_text), true))
                }
                makeCard(body, content)
                space(body, 8)
            }
        }
    }

    private fun renderTransactions(body: LinearLayout) {
        body.addView(text("Theo dõi mọi khoản thu và chi của bạn.", 14f, color(R.color.finmate_muted)))
        space(body, 12)
        val search = EditText(this).apply {
            hint = "Tìm theo tên giao dịch hoặc danh mục"
            setSingleLine(true)
            textSize = 14f
            setPadding(dp(14), dp(11), dp(14), dp(11))
            setBackgroundColor(color(R.color.finmate_surface))
        }
        body.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        space(body, 10)
        val results = column()
        val filters = row()
        listOf("ALL" to "Tất cả", "EXPENSE" to "Chi tiêu", "INCOME" to "Thu nhập").forEach { (key, label) ->
            val button = filterButton(label, transactionFilter == key) {
                transactionFilter = key
                renderTransactionRows(results, search.text?.toString().orEmpty())
                updateFilterButtons(filters)
            }
            button.tag = key
            filters.addView(button, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(6) })
        }
        body.addView(filters)
        space(body, 12)
        body.addView(results)
        search.doAfterTextChanged { editable ->
            transactionQuery = editable?.toString().orEmpty()
            renderTransactionRows(results, transactionQuery)
        }
        renderTransactionRows(results, transactionQuery)
    }

    private fun updateFilterButtons(container: LinearLayout) {
        for (index in 0 until container.childCount) {
            val button = container.getChildAt(index) as? MaterialButton ?: continue
            val selected = button.tag == transactionFilter
            button.backgroundTintList = ColorStateList.valueOf(
                if (selected) color(R.color.finmate_primary) else color(R.color.finmate_surface)
            )
            button.setTextColor(if (selected) android.graphics.Color.WHITE else color(R.color.finmate_muted))
        }
    }

    private fun renderTransactionRows(parent: LinearLayout, query: String) {
        parent.removeAllViews()
        val normalized = query.trim().lowercase(Locale.getDefault())
        val filtered = transactions.filter { transaction ->
            val typeMatches = transactionFilter == "ALL" || transaction.type == transactionFilter
            val queryMatches = normalized.isEmpty() || transaction.title.lowercase(Locale.getDefault()).contains(normalized) ||
                    transaction.category.lowercase(Locale.getDefault()).contains(normalized) ||
                    transaction.note.lowercase(Locale.getDefault()).contains(normalized)
            typeMatches && queryMatches
        }
        if (filtered.isEmpty()) {
            emptyState(parent, "Không tìm thấy giao dịch", "Thử thay đổi từ khóa hoặc thêm một giao dịch mới.")
        } else {
            filtered.forEach { addTransactionCard(parent, it) }
        }
    }

    private fun renderWallets(body: LinearLayout) {
        body.addView(text("Quản lý số dư theo từng nguồn tiền.", 14f, color(R.color.finmate_muted)))
        space(body, 14)
        makeCard(body, column().apply {
            addView(text("TỔNG TÀI SẢN TRONG CÁC VÍ", 12f, color(R.color.finmate_muted), true))
            space(this, 6)
            addView(text(money(totalBalance()), 27f, color(R.color.finmate_text), true))
        })
        space(body, 12)
        if (wallets.isEmpty()) emptyState(body, "Chưa có ví", "Nhấn nút + để tạo ví đầu tiên.")
        wallets.forEach { wallet ->
            val content = column()
            content.addView(row().apply {
                addView(text(walletIcon(wallet.type), 25f))
                spaceView(12, 1).also { addView(it) }
                addView(column().apply {
                    addView(text(wallet.name, 16f, color(R.color.finmate_text), true))
                    addView(text(wallet.type, 12f, color(R.color.finmate_muted)))
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(text("⋯", 24f, color(R.color.finmate_muted)))
            })
            space(content, 12)
            content.addView(text(money(walletBalance(wallet)), 21f, color(R.color.finmate_primary), true))
            content.addView(text("Số dư hiện tại", 12f, color(R.color.finmate_muted)))
            val card = makeCard(body, content)
            card.setOnClickListener { showWalletActions(wallet) }
            space(body, 9)
        }
    }

    private fun renderBudgets(body: LinearLayout) {
        body.addView(text("Đặt giới hạn chi tiêu theo danh mục trong tháng ${currentMonthKey()}.", 14f, color(R.color.finmate_muted)))
        space(body, 14)
        val spentTotal = budgets.sumOf { budget -> spentForBudget(budget) }
        val limitTotal = budgets.sumOf { it.limitAmount }
        makeCard(body, column().apply {
            addView(text("TỔNG NGÂN SÁCH", 12f, color(R.color.finmate_muted), true))
            space(this, 5)
            addView(text(money(limitTotal), 24f, color(R.color.finmate_text), true))
            addView(text("Đã sử dụng ${money(spentTotal)}", 13f, color(R.color.finmate_muted)))
        })
        space(body, 12)
        if (budgets.isEmpty()) emptyState(body, "Chưa thiết lập ngân sách", "Tạo ngân sách cho các danh mục như Ăn uống, Mua sắm hoặc Di chuyển.")
        budgets.forEach { budget ->
            val spent = spentForBudget(budget)
            val percent = if (budget.limitAmount <= 0) 0 else ((spent / budget.limitAmount) * 100).toInt().coerceIn(0, 100)
            val content = column()
            content.addView(row().apply {
                addView(text(categoryIcon(budget.categoryName), 22f))
                spaceView(9, 1).also { addView(it) }
                addView(text(budget.categoryName, 15f, color(R.color.finmate_text), true), LinearLayout.LayoutParams(0, -2, 1f))
                addView(text("$percent%", 13f, if (spent > budget.limitAmount) color(R.color.finmate_expense) else color(R.color.finmate_primary), true))
            })
            space(content, 9)
            val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = percent
                progressTintList = ColorStateList.valueOf(if (spent > budget.limitAmount) color(R.color.finmate_expense) else color(R.color.finmate_primary))
                progressBackgroundTintList = ColorStateList.valueOf(color(R.color.finmate_border))
            }
            content.addView(progress, LinearLayout.LayoutParams(-1, dp(8)))
            space(content, 7)
            content.addView(text("${money(spent)} / ${money(budget.limitAmount)}", 13f, color(R.color.finmate_muted)))
            val card = makeCard(body, content)
            card.setOnLongClickListener {
                AlertDialog.Builder(this).setTitle("Xóa ngân sách?")
                    .setMessage("Bạn có muốn xóa ngân sách ${budget.categoryName} không?")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xóa") { _, _ -> lifecycleScope.launch { withContext(Dispatchers.IO) { dao.deleteBudget(budget) }; refreshData() } }
                    .show()
                true
            }
            space(body, 9)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                BUDGET_CHANNEL_ID,
                "Cảnh báo ngân sách",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo khi chi tiêu vượt giới hạn ngân sách"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Mỗi danh mục chỉ báo 1 lần khi vừa vượt ngân sách; nếu về lại dưới hạn mức thì báo lại được.
    private fun checkBudgetAlerts() {
        budgets.forEach { budget ->
            val spent = spentForBudget(budget)
            val exceeded = budget.limitAmount > 0 && spent > budget.limitAmount
            val key = "budget_alert_${budget.monthKey}_${budget.categoryName}"
            val alreadyNotified = prefs.getBoolean(key, false)
            if (exceeded && !alreadyNotified) {
                if (showBudgetNotification(budget, spent)) {
                    prefs.edit().putBoolean(key, true).apply()
                }
            } else if (!exceeded && alreadyNotified) {
                prefs.edit().putBoolean(key, false).apply()
            }
        }
    }

    private fun showBudgetNotification(budget: BudgetEntity, spent: Double): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return false
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false

        val intent = android.content.Intent(this, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val over = spent - budget.limitAmount
        val notification = NotificationCompat.Builder(this, BUDGET_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Vượt ngân sách: ${budget.categoryName}")
            .setContentText("Đã chi ${money(spent)} / ${money(budget.limitAmount)}")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Danh mục ${budget.categoryName} đã chi ${money(spent)}, vượt ${money(over)} so với giới hạn ${money(budget.limitAmount)} của tháng ${budget.monthKey}."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        NotificationManagerCompat.from(this)
            .notify((budget.monthKey + budget.categoryName).hashCode(), notification)
        return true
    }

    private fun spentForBudget(budget: BudgetEntity): Double {
        val (start, end) = monthBounds()
        return transactions.filter {
            it.type == "EXPENSE" && it.category == budget.categoryName && it.date >= start && it.date < end
        }.sumOf { it.amount }
    }

    private fun renderGoals(body: LinearLayout) {
        body.addView(text("Lập kế hoạch và theo dõi tiến độ tiết kiệm.", 14f, color(R.color.finmate_muted)))
        space(body, 14)
        if (goals.isEmpty()) emptyState(body, "Chưa có mục tiêu", "Tạo mục tiêu như mua laptop, du lịch hoặc quỹ dự phòng.")
        goals.forEach { goal ->
            val percent = if (goal.targetAmount <= 0) 0 else ((goal.savedAmount / goal.targetAmount) * 100).toInt().coerceIn(0, 100)
            val content = column()
            content.addView(text("🎯  ${goal.title}", 16f, color(R.color.finmate_text), true))
            space(content, 8)
            content.addView(row().apply {
                addView(text(money(goal.savedAmount), 15f, color(R.color.finmate_primary), true), LinearLayout.LayoutParams(0, -2, 1f))
                addView(text("${percent}%", 13f, color(R.color.finmate_muted), true))
            })
            val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                this.progress = percent
                progressTintList = ColorStateList.valueOf(color(R.color.finmate_primary))
                progressBackgroundTintList = ColorStateList.valueOf(color(R.color.finmate_border))
            }
            space(content, 7)
            content.addView(progress, LinearLayout.LayoutParams(-1, dp(8)))
            space(content, 7)
            content.addView(text("Mục tiêu: ${money(goal.targetAmount)}", 13f, color(R.color.finmate_muted)))
            if (!goal.note.isNullOrBlank()) content.addView(text(goal.note, 12f, color(R.color.finmate_muted)))
            val card = makeCard(body, content)
            card.setOnClickListener { showGoalActions(goal) }
            space(body, 9)
        }
    }

    private fun renderCategories(body: LinearLayout) {
        body.addView(text("Phân loại các khoản thu nhập và chi tiêu.", 14f, color(R.color.finmate_muted)))
        space(body, 14)
        listOf("EXPENSE" to "Danh mục chi tiêu", "INCOME" to "Danh mục thu nhập").forEach { (type, title) ->
            sectionHeading(body, title)
            categories.filter { it.type == type }.forEach { category ->
                val content = row().apply {
                    addView(text(categoryIcon(category.name), 23f))
                    spaceView(10, 1).also { addView(it) }
                    addView(text(category.name, 15f, color(R.color.finmate_text), true), LinearLayout.LayoutParams(0, -2, 1f))
                    addView(text("⋯", 22f, color(R.color.finmate_muted)))
                }
                val card = makeCard(body, content)
                card.setOnClickListener { showCategoryActions(category) }
                space(body, 7)
            }
            space(body, 10)
        }
    }

    private fun renderReports(body: LinearLayout) {
        body.addView(text("Tổng hợp dòng tiền trong tháng ${currentMonthKey()}.", 14f, color(R.color.finmate_muted)))
        space(body, 14)
        val income = incomeThisMonth()
        val expense = expenseThisMonth()
        makeCard(body, column().apply {
            addView(text("TỔNG QUAN THÁNG NÀY", 12f, color(R.color.finmate_muted), true))
            space(this, 12)
            addView(row().apply {
                addView(column().apply {
                    addView(text("Thu nhập", 12f, color(R.color.finmate_muted)))
                    addView(text(money(income), 18f, color(R.color.finmate_income), true))
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(column().apply {
                    addView(text("Chi tiêu", 12f, color(R.color.finmate_muted)))
                    addView(text(money(expense), 18f, color(R.color.finmate_expense), true))
                }, LinearLayout.LayoutParams(0, -2, 1f))
            })
            space(this, 12)
            addView(text("Dòng tiền ròng: ${money(income - expense)}", 15f, color(R.color.finmate_text), true))
        })
        space(body, 16)
        sectionHeading(body, "Chi tiêu theo danh mục")
        val (start, end) = monthBounds()
        val categoryTotals = transactions.filter {
            it.type == "EXPENSE" && it.date >= start && it.date < end
        }.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amount } }.toList().sortedByDescending { it.second }
        if (categoryTotals.isEmpty()) {
            emptyState(body, "Chưa có dữ liệu chi tiêu", "Biểu đồ sẽ xuất hiện sau khi bạn ghi nhận giao dịch.")
        } else {
            val maxValue = categoryTotals.maxOf { it.second }.coerceAtLeast(1.0)
            categoryTotals.forEach { (category, amount) ->
                val content = column()
                content.addView(row().apply {
                    addView(text("${categoryIcon(category)}  $category", 14f, color(R.color.finmate_text), true), LinearLayout.LayoutParams(0, -2, 1f))
                    addView(text(money(amount), 13f, color(R.color.finmate_text), true))
                })
                space(content, 7)
                val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                    max = 100
                    this.progress = ((amount / maxValue) * 100).toInt()
                    progressTintList = ColorStateList.valueOf(color(R.color.finmate_primary))
                    progressBackgroundTintList = ColorStateList.valueOf(color(R.color.finmate_border))
                }
                content.addView(progress, LinearLayout.LayoutParams(-1, dp(8)))
                makeCard(body, content)
                space(body, 8)
            }
        }
    }

    private fun renderProfile(body: LinearLayout) {
        body.addView(text("Thông tin hiển thị trên ứng dụng FinMate.", 14f, color(R.color.finmate_muted)))
        space(body, 14)
        val content = column()
        content.gravity = Gravity.CENTER_HORIZONTAL
        content.addView(text("👤", 48f))
        space(content, 8)
        content.addView(text("Hồ sơ cá nhân", 18f, color(R.color.finmate_text), true))
        space(content, 14)
        val nameInput = EditText(this).apply {
            hint = "Tên hiển thị"
            setText(prefs.getString("display_name", ""))
            textSize = 15f
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(color(R.color.finmate_background))
        }
        content.gravity = Gravity.NO_GRAVITY
        content.addView(nameInput, LinearLayout.LayoutParams(-1, dp(50)))
        space(content, 12)
        val save = primaryButton("Lưu thông tin") {
            val value = nameInput.text?.toString()?.trim().orEmpty()
            prefs.edit().putString("display_name", value.ifBlank { "bạn" }).apply()
            Toast.makeText(this, "Đã lưu thông tin cá nhân.", Toast.LENGTH_SHORT).show()
            renderPage()
        }
        content.addView(save, LinearLayout.LayoutParams(-1, dp(48)))
        makeCard(body, content)
        space(body, 14)
        makeCard(body, column().apply {
            addView(text("FinMate – Trợ lý tài chính cá nhân", 15f, color(R.color.finmate_text), true))
        })
    }


    private fun renderMore(body: LinearLayout) {
        body.addView(text("Các công cụ giúp bạn quản lý tài chính toàn diện hơn.", 14f, color(R.color.finmate_muted)))
        space(body, 15)

        val actions = listOf(
            Triple("Ngân sách", "Thiết lập giới hạn chi tiêu", "budgets"),
            Triple("Mục tiêu tiết kiệm", "Theo dõi kế hoạch tích lũy", "goals"),
            Triple("Danh mục", "Tùy chỉnh nhóm thu và chi", "categories"),
            Triple("Tài khoản", "Cập nhật tên hiển thị", "profile")
        )

        actions.forEach { (title, description, page) ->
            val cardContent = row().apply {
                addView(text(when (page) {
                    "budgets" -> "📊"
                    "goals" -> "🎯"
                    "categories" -> "🗂️"
                    else -> "👤"
                }, 25f))

                spaceView(13, 1).also { addView(it) }

                addView(column().apply {
                    addView(text(title, 15f, color(R.color.finmate_text), true))
                    addView(text(description, 12f, color(R.color.finmate_muted)))
                }, LinearLayout.LayoutParams(0, -2, 1f))

                addView(text("›", 26f, color(R.color.finmate_muted)))
            }

            makeCard(body, cardContent).setOnClickListener {
                openPage(page)
            }

            space(body, 8)
        }

        space(body, 8)

        // Xuất và sao lưu dữ liệu
        val backupContent = row().apply {
            addView(text("💾", 25f))
            spaceView(13, 1).also { addView(it) }

            addView(column().apply {
                addView(text("Xuất & sao lưu dữ liệu", 15f, color(R.color.finmate_text), true))
                addView(text("Tạo tệp JSON chứa dữ liệu FinMate", 12f, color(R.color.finmate_muted)))
            }, LinearLayout.LayoutParams(0, -2, 1f))

            addView(text("›", 26f, color(R.color.finmate_muted)))
        }

        makeCard(body, backupContent).setOnClickListener {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            backupLauncher.launch("FinMate_backup_$stamp.json")
        }

        // Đăng xuất
        space(body, 16)

        val logoutContent = row().apply {
            addView(text("🚪", 25f))
            spaceView(13, 1).also { addView(it) }

            addView(column().apply {
                addView(text("Đăng xuất", 15f, color(R.color.finmate_expense), true))
                addView(text(
                    "Đăng xuất khỏi tài khoản FinMate hiện tại",
                    12f,
                    color(R.color.finmate_muted)
                ))
            }, LinearLayout.LayoutParams(0, -2, 1f))

            addView(text("›", 26f, color(R.color.finmate_muted)))
        }

        makeCard(body, logoutContent).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Đăng xuất?")
                .setMessage("Bạn có chắc chắn muốn đăng xuất khỏi tài khoản này không?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đăng xuất") { _, _ ->

                    FinMateDatabase.closeInstance()
                    FirebaseAuth.getInstance().signOut()

                    val intent = android.content.Intent(
                        this,
                        AuthActivity::class.java
                    ).apply {
                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                                android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }

                    startActivity(intent)
                    finish()
                }
                .show()
        }
    }


    private fun addTransactionCard(parent: LinearLayout, transaction: TransactionEntity) {
        val income = transaction.type == "INCOME"
        val content = row()
        val badge = TextView(this).apply {
            text = if (income) "↗" else "↙"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(if (income) color(R.color.finmate_income) else color(R.color.finmate_expense))
            setBackgroundColor(if (income) 0xFFE4F5EF.toInt() else 0xFFFFECEE.toInt())
            setPadding(dp(11), dp(8), dp(11), dp(8))
        }
        content.addView(badge)
        spaceView(12, 1).also { content.addView(it) }
        content.addView(column().apply {
            addView(text(transaction.title, 14f, color(R.color.finmate_text), true))
            addView(text("${transaction.category} · ${formattedDate(transaction.date)}", 12f, color(R.color.finmate_muted)))
        }, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(text(
            (if (income) "+ " else "− ") + money(transaction.amount),
            14f,
            if (income) color(R.color.finmate_income) else color(R.color.finmate_expense),
            true
        ))
        val card = makeCard(parent, content)
        card.setOnClickListener { showTransactionActions(transaction) }
        val params = card.layoutParams as? ViewGroup.MarginLayoutParams
        params?.bottomMargin = dp(8)
        if (params != null) card.layoutParams = params
    }

    private fun showTransactionActions(transaction: TransactionEntity) {
        val details = buildString {
            append(transaction.category)
            append("\n").append(money(transaction.amount))
            append("\n").append(formattedDate(transaction.date))
            if (transaction.note.isNotBlank()) append("\n").append(transaction.note)
        }
        AlertDialog.Builder(this)
            .setTitle(transaction.title)
            .setMessage(details)
            .setPositiveButton("Chỉnh sửa") { _, _ -> showTransactionDialog(transaction) }
            .setNegativeButton("Xóa") { _, _ ->
                AlertDialog.Builder(this).setTitle("Xóa giao dịch?")
                    .setMessage("Giao dịch này sẽ bị xóa khỏi báo cáo và số dư ví sẽ được tính lại.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Xóa") { _, _ -> lifecycleScope.launch {
                        withContext(Dispatchers.IO) { dao.deleteTransaction(transaction) }
                        refreshData()
                    } }.show()
            }
            .setNeutralButton("Đóng", null)
            .show()
    }

    private fun showTransactionDialog(existing: TransactionEntity? = null) {
        if (wallets.isEmpty()) {
            Toast.makeText(this, "Hãy tạo ví trước khi thêm giao dịch.", Toast.LENGTH_LONG).show()
            showWalletDialog()
            return
        }
        val form = column().apply { setPadding(dp(6), dp(4), dp(6), dp(2)) }
        val typeSpinner = spinner(listOf("Chi tiêu", "Thu nhập"))
        val titleInput = editField("Tên giao dịch")
        val amountInput = editField("Số tiền", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val walletSpinner = spinner(wallets.map { it.name })
        val categorySpinner = spinner(emptyList())
        val noteInput = editField("Ghi chú (không bắt buộc)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        noteInput.minLines = 2
        noteInput.maxLines = 3

        fun updateCategoryOptions(type: String, selectedName: String? = null) {
            val names = categories.filter { it.type == type }.map { it.name }
            categorySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, names)
            val index = names.indexOf(selectedName)
            if (index >= 0) categorySpinner.setSelection(index)
        }
        typeSpinner.onItemSelectedListener = simpleSelection { position ->
            val type = if (position == 1) "INCOME" else "EXPENSE"
            updateCategoryOptions(type, existing?.takeIf { it.type == type }?.category)
        }

        typeSpinner.setSelection(if (existing?.type == "INCOME") 1 else 0)
        titleInput.setText(existing?.title.orEmpty())
        amountInput.setText(existing?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
        noteInput.setText(existing?.note.orEmpty())
        val walletIndex = wallets.indexOfFirst { it.id == existing?.walletId }
        if (walletIndex >= 0) walletSpinner.setSelection(walletIndex)
        updateCategoryOptions(existing?.type ?: "EXPENSE", existing?.category)

        addFormField(form, "Loại giao dịch", typeSpinner)
        addFormField(form, "Tên giao dịch", titleInput)
        addFormField(form, "Số tiền (VND)", amountInput)
        addFormField(form, "Ví tiền", walletSpinner)
        addFormField(form, "Danh mục", categorySpinner)
        addFormField(form, "Ghi chú", noteInput)

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Thêm giao dịch" else "Chỉnh sửa giao dịch")
            .setView(wrapDialogContent(form))
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val title = titleInput.text?.toString()?.trim().orEmpty()
                val amount = amountInput.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
                if (title.isBlank() || amount == null || amount <= 0 || walletSpinner.selectedItemPosition < 0 || categorySpinner.selectedItem == null) {
                    Toast.makeText(this, "Vui lòng nhập tên, số tiền hợp lệ và chọn ví/danh mục.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val type = if (typeSpinner.selectedItemPosition == 1) "INCOME" else "EXPENSE"
                val entity = TransactionEntity(
                    id = existing?.id ?: 0,
                    title = title,
                    amount = amount,
                    type = type,
                    category = categorySpinner.selectedItem.toString(),
                    walletId = wallets[walletSpinner.selectedItemPosition].id,
                    note = noteInput.text?.toString()?.trim().orEmpty(),
                    date = existing?.date ?: System.currentTimeMillis()
                )
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        if (existing == null) dao.insertTransaction(entity) else dao.updateTransaction(entity)
                    }
                    dialog.dismiss()
                    refreshData()
                }
            }
        }
        dialog.show()
    }

    private fun showWalletDialog(existing: WalletEntity? = null) {
        val form = column().apply { setPadding(dp(6), dp(4), dp(6), dp(2)) }
        val nameInput = editField("Tên ví")
        val typeSpinner = spinner(listOf("Tiền mặt", "Ngân hàng", "Ví điện tử", "Khác"))
        val balanceInput = editField("Số dư ban đầu", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        nameInput.setText(existing?.name.orEmpty())
        balanceInput.setText(existing?.initialBalance?.toString() ?: "0")
        val typeIndex = listOf("Tiền mặt", "Ngân hàng", "Ví điện tử", "Khác").indexOf(existing?.type)
        if (typeIndex >= 0) typeSpinner.setSelection(typeIndex)
        addFormField(form, "Tên ví", nameInput)
        addFormField(form, "Loại ví", typeSpinner)
        addFormField(form, "Số dư ban đầu (VND)", balanceInput)
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Tạo ví mới" else "Chỉnh sửa ví")
            .setView(wrapDialogContent(form))
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Lưu", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = nameInput.text?.toString()?.trim().orEmpty()
                val balance = balanceInput.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
                if (name.isBlank() || balance == null) {
                    Toast.makeText(this, "Vui lòng nhập tên ví và số dư hợp lệ.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val wallet = WalletEntity(existing?.id ?: 0, name, typeSpinner.selectedItem.toString(), balance)
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        if (existing == null) dao.insertWallet(wallet) else dao.updateWallet(wallet)
                    }
                    dialog.dismiss()
                    refreshData()
                }
            }
        }
        dialog.show()
    }

    private fun showWalletActions(wallet: WalletEntity) {
        AlertDialog.Builder(this).setTitle(wallet.name)
            .setItems(arrayOf("Chỉnh sửa", "Xóa ví", "Đóng")) { _, which ->
                when (which) {
                    0 -> showWalletDialog(wallet)
                    1 -> lifecycleScope.launch {
                        val count = withContext(Dispatchers.IO) { dao.countTransactionsForWallet(wallet.id) }
                        if (count > 0) {
                            Toast.makeText(this@MainActivity, "Không thể xóa ví đã có giao dịch. Hãy giữ ví hoặc xóa các giao dịch liên quan trước.", Toast.LENGTH_LONG).show()
                        } else {
                            AlertDialog.Builder(this@MainActivity).setMessage("Xóa ví ${wallet.name}?")
                                .setNegativeButton("Hủy", null)
                                .setPositiveButton("Xóa") { _, _ -> lifecycleScope.launch {
                                    withContext(Dispatchers.IO) { dao.deleteWallet(wallet) }
                                    refreshData()
                                } }.show()
                        }
                    }
                }
            }.show()
    }

    private fun showBudgetDialog() {
        val expenseCategories = categories.filter { it.type == "EXPENSE" }
        if (expenseCategories.isEmpty()) {
            Toast.makeText(this, "Hãy tạo danh mục chi tiêu trước.", Toast.LENGTH_SHORT).show()
            return
        }
        val form = column().apply { setPadding(dp(6), dp(4), dp(6), dp(2)) }
        val categorySpinner = spinner(expenseCategories.map { it.name })
        val limitInput = editField("Giới hạn ngân sách", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        addFormField(form, "Danh mục", categorySpinner)
        addFormField(form, "Giới hạn tháng này (VND)", limitInput)
        val dialog = AlertDialog.Builder(this).setTitle("Tạo ngân sách")
            .setView(wrapDialogContent(form)).setNegativeButton("Hủy", null).setPositiveButton("Lưu", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val limit = limitInput.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
                if (limit == null || limit <= 0) {
                    Toast.makeText(this, "Nhập giới hạn lớn hơn 0.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val budget = BudgetEntity(categoryName = categorySpinner.selectedItem.toString(), monthKey = currentMonthKey(), limitAmount = limit)
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { dao.upsertBudget(budget) }
                    dialog.dismiss()
                    refreshData()
                }
            }
        }
        dialog.show()
    }

    private fun showGoalDialog() {
        val form = column().apply { setPadding(dp(6), dp(4), dp(6), dp(2)) }
        val titleInput = editField("Tên mục tiêu")
        val targetInput = editField("Số tiền cần đạt", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val savedInput = editField("Số tiền đã tiết kiệm", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        savedInput.setText("0")
        val noteInput = editField("Ghi chú (không bắt buộc)")
        addFormField(form, "Tên mục tiêu", titleInput)
        addFormField(form, "Số tiền mục tiêu (VND)", targetInput)
        addFormField(form, "Đã tiết kiệm (VND)", savedInput)
        addFormField(form, "Ghi chú", noteInput)
        val dialog = AlertDialog.Builder(this).setTitle("Mục tiêu tiết kiệm")
            .setView(wrapDialogContent(form)).setNegativeButton("Hủy", null).setPositiveButton("Tạo", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val title = titleInput.text?.toString()?.trim().orEmpty()
                val target = targetInput.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
                val saved = savedInput.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull() ?: 0.0
                if (title.isBlank() || target == null || target <= 0 || saved < 0) {
                    Toast.makeText(this, "Vui lòng nhập tên và số tiền mục tiêu hợp lệ.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val goal = SavingGoalEntity(title = title, targetAmount = target, savedAmount = saved, note = noteInput.text?.toString()?.trim().orEmpty())
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { dao.insertGoal(goal) }
                    dialog.dismiss()
                    refreshData()
                }
            }
        }
        dialog.show()
    }

    private fun showGoalActions(goal: SavingGoalEntity) {
        AlertDialog.Builder(this).setTitle(goal.title)
            .setItems(arrayOf("Thêm tiền tiết kiệm", "Xóa mục tiêu", "Đóng")) { _, which ->
                when (which) {
                    0 -> {
                        val input = editField("Số tiền muốn thêm", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
                        AlertDialog.Builder(this).setTitle("Nạp vào mục tiêu")
                            .setView(wrapDialogContent(input)).setNegativeButton("Hủy", null)
                            .setPositiveButton("Lưu") { _, _ ->
                                val amount = input.text?.toString()?.trim()?.replace(',', '.')?.toDoubleOrNull()
                                if (amount == null || amount <= 0) {
                                    Toast.makeText(this, "Số tiền không hợp lệ.", Toast.LENGTH_SHORT).show()
                                } else lifecycleScope.launch {
                                    withContext(Dispatchers.IO) { dao.updateGoal(goal.copy(savedAmount = goal.savedAmount + amount)) }
                                    refreshData()
                                }
                            }.show()
                    }
                    1 -> AlertDialog.Builder(this).setMessage("Xóa mục tiêu ${goal.title}?")
                        .setNegativeButton("Hủy", null).setPositiveButton("Xóa") { _, _ -> lifecycleScope.launch {
                            withContext(Dispatchers.IO) { dao.deleteGoal(goal) }
                            refreshData()
                        } }.show()
                }
            }.show()
    }

    private fun showCategoryDialog(existing: CategoryEntity? = null) {
        val form = column().apply { setPadding(dp(6), dp(4), dp(6), dp(2)) }
        val nameInput = editField("Tên danh mục")
        nameInput.setText(existing?.name.orEmpty())
        val typeSpinner = spinner(listOf("Chi tiêu", "Thu nhập"))
        if (existing?.type == "INCOME") typeSpinner.setSelection(1)
        addFormField(form, "Tên danh mục", nameInput)
        addFormField(form, "Loại danh mục", typeSpinner)
        val dialog = AlertDialog.Builder(this).setTitle(if (existing == null) "Thêm danh mục" else "Sửa danh mục")
            .setView(wrapDialogContent(form)).setNegativeButton("Hủy", null).setPositiveButton("Lưu", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = nameInput.text?.toString()?.trim().orEmpty()
                if (name.isBlank()) {
                    Toast.makeText(this, "Tên danh mục không được để trống.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val type = if (typeSpinner.selectedItemPosition == 1) "INCOME" else "EXPENSE"
                val category = CategoryEntity(existing?.id ?: 0, name, type)
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) {
                        if (existing == null) dao.insertCategory(category) else dao.updateCategory(category)
                    }
                    dialog.dismiss()
                    refreshData()
                }
            }
        }
        dialog.show()
    }

    private fun showCategoryActions(category: CategoryEntity) {
        AlertDialog.Builder(this).setTitle(category.name)
            .setItems(arrayOf("Chỉnh sửa", "Xóa danh mục", "Đóng")) { _, which ->
                when (which) {
                    0 -> showCategoryDialog(category)
                    1 -> lifecycleScope.launch {
                        val count = withContext(Dispatchers.IO) { dao.countTransactionsForCategory(category.name) }
                        if (count > 0) {
                            Toast.makeText(this@MainActivity, "Danh mục đang được sử dụng trong giao dịch nên chưa thể xóa.", Toast.LENGTH_LONG).show()
                        } else AlertDialog.Builder(this@MainActivity).setMessage("Xóa danh mục ${category.name}?")
                            .setNegativeButton("Hủy", null).setPositiveButton("Xóa") { _, _ -> lifecycleScope.launch {
                                withContext(Dispatchers.IO) { dao.deleteCategory(category) }
                                refreshData()
                            } }.show()
                    }
                }
            }.show()
    }

    private fun exportBackup(uri: Uri) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                val allWallets = dao.getWallets()
                val allCategories = dao.getCategories()
                val allTransactions = dao.getTransactions()
                val allBudgets = dao.getAllBudgets()
                val allGoals = dao.getGoals()
                JSONObject().apply {
                    put("app", "FinMate")
                    put("version", 1)
                    put("createdAt", System.currentTimeMillis())
                    put("profileName", prefs.getString("display_name", "bạn"))
                    put("wallets", JSONArray().apply { allWallets.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("type", it.type).put("initialBalance", it.initialBalance)) } })
                    put("categories", JSONArray().apply { allCategories.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("type", it.type)) } })
                    put("transactions", JSONArray().apply { allTransactions.forEach { put(JSONObject().put("id", it.id).put("title", it.title).put("amount", it.amount).put("type", it.type).put("category", it.category).put("walletId", it.walletId).put("note", it.note).put("date", it.date)) } })
                    put("budgets", JSONArray().apply { allBudgets.forEach { put(JSONObject().put("id", it.id).put("categoryName", it.categoryName).put("monthKey", it.monthKey).put("limitAmount", it.limitAmount)) } })
                    put("goals", JSONArray().apply { allGoals.forEach { put(JSONObject().put("id", it.id).put("title", it.title).put("targetAmount", it.targetAmount).put("savedAmount", it.savedAmount).put("deadline", it.deadline).put("note", it.note)) } })
                }.toString(2)
            }
            try {
                contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(result) }
                Toast.makeText(this@MainActivity, "Đã tạo bản sao lưu FinMate.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(this@MainActivity, "Không thể lưu bản sao lưu: ${error.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openPage(page: String) {
        currentPage = page
        renderPage()
    }

    private fun sectionHeading(parent: LinearLayout, title: String, action: String? = null, onAction: (() -> Unit)? = null) {
        parent.addView(row().apply {
            addView(text(title, 17f, color(R.color.finmate_text), true), LinearLayout.LayoutParams(0, -2, 1f))
            if (action != null && onAction != null) {
                val actionText = text(action, 13f, color(R.color.finmate_primary), true)
                actionText.setOnClickListener { onAction() }
                addView(actionText)
            }
        })
        space(parent, 10)
    }

    private fun statCard(title: String, value: String, icon: String, valueColor: Int): MaterialCardView {
        val content = column()
        content.addView(text(icon, 20f, valueColor, true))
        space(content, 6)
        content.addView(text(title, 12f, color(R.color.finmate_muted)))
        space(content, 3)
        content.addView(text(value, 15f, valueColor, true))
        return makeCard(null, content)
    }

    private fun emptyState(parent: LinearLayout, title: String, description: String) {
        val content = column().apply { gravity = Gravity.CENTER }
        content.addView(text("🧾", 30f))
        space(content, 5)
        content.addView(text(title, 15f, color(R.color.finmate_text), true))
        space(content, 3)
        content.addView(text(description, 12f, color(R.color.finmate_muted)))
        makeCard(parent, content)
        space(parent, 10)
    }

    private fun makeCard(parent: LinearLayout?, content: LinearLayout, background: Int = color(R.color.finmate_surface), radius: Int = 18): MaterialCardView {
        val card = MaterialCardView(this).apply {
            setRadius(dp(radius).toFloat())
            setCardElevation(dp(1).toFloat())
            setStrokeWidth(dp(1))
            setStrokeColor(ColorStateList.valueOf(if (background == color(R.color.finmate_surface)) color(R.color.finmate_border) else background))
            setCardBackgroundColor(background)
            addView(content.apply { setPadding(dp(15), dp(14), dp(15), dp(14)) })
        }
        if (parent != null) {
            parent.addView(card, LinearLayout.LayoutParams(-1, -2))
        }
        return card
    }

    private fun column(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun row(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }

    private fun text(value: String, size: Float = 14f, textColor: Int = color(R.color.finmate_text), bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(textColor)
            includeFontPadding = false
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun space(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun spaceView(width: Int, height: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(dp(width), dp(height))
    }

    private fun weightedParams(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, -2, 1f)

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun color(resource: Int): Int = getColor(resource)

    private fun walletIcon(type: String): String = when (type) {
        "Tiền mặt" -> "💵"
        "Ngân hàng" -> "🏦"
        "Ví điện tử" -> "📱"
        else -> "👛"
    }

    private fun categoryIcon(name: String): String = when (name) {
        "Ăn uống" -> "🍜"
        "Di chuyển" -> "🚌"
        "Mua sắm" -> "🛍️"
        "Hóa đơn" -> "🧾"
        "Giải trí" -> "🎬"
        "Sức khỏe" -> "💊"
        "Giáo dục" -> "📚"
        "Lương" -> "💼"
        "Thưởng" -> "🎁"
        "Đầu tư" -> "📈"
        "Bán hàng" -> "🧺"
        else -> "💰"
    }

    private fun filterButton(label: String, selected: Boolean, onClick: () -> Unit): MaterialButton =
        MaterialButton(this).apply {
            text = label
            isAllCaps = false
            textSize = 12f
            cornerRadius = dp(18)
            insetTop = 0
            insetBottom = 0
            backgroundTintList = ColorStateList.valueOf(if (selected) color(R.color.finmate_primary) else color(R.color.finmate_surface))
            setTextColor(if (selected) android.graphics.Color.WHITE else color(R.color.finmate_muted))
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(color(R.color.finmate_border))
            setOnClickListener { onClick() }
        }

    private fun primaryButton(label: String, onClick: () -> Unit): MaterialButton = MaterialButton(this).apply {
        text = label
        isAllCaps = false
        cornerRadius = dp(14)
        backgroundTintList = ColorStateList.valueOf(color(R.color.finmate_primary))
        setTextColor(android.graphics.Color.WHITE)
        setOnClickListener { onClick() }
    }

    private fun editField(hintText: String, inputType: Int = InputType.TYPE_CLASS_TEXT): TextInputEditText =
        TextInputEditText(this).apply {
            hint = hintText
            this.inputType = inputType
            textSize = 15f
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

    private fun spinner(values: List<String>): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, values)
        minimumHeight = dp(46)
    }

    private fun addFormField(parent: LinearLayout, label: String, input: View) {
        parent.addView(text(label, 13f, color(R.color.finmate_muted), true))
        space(parent, 4)
        parent.addView(input, LinearLayout.LayoutParams(-1, if (input is TextInputEditText && input.maxLines > 1) dp(76) else dp(48)))
        space(parent, 10)
    }

    private fun wrapDialogContent(content: View): ScrollView = ScrollView(this).apply {
        setPadding(dp(18), dp(4), dp(18), dp(4))
        addView(content)
    }

    private fun simpleSelection(callback: (Int) -> Unit): android.widget.AdapterView.OnItemSelectedListener =
        object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) = callback(position)
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }
}