package com.example.mybookkeeping.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.mybookkeeping.data.AppDatabase
import com.example.mybookkeeping.data.entity.Expense
import com.example.mybookkeeping.data.repository.ExpenseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.*

class NotificationCollectorService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: ExpenseRepository

    override fun onCreate() {
        super.onCreate()
        repository = ExpenseRepository(AppDatabase.getDatabase(this))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName != "com.tencent.mm" && packageName != "com.eg.android.AlipayGphone") return

        val ticker = sbn.notification.tickerText?.toString() ?: ""
        val extras = sbn.notification.extras
        val title = extras.getString("android.title") ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        val content = "$title $text $ticker"

        parseExpense(packageName, content, sbn.postTime)?.let { expense ->
            serviceScope.launch {
                repository.insertIfNotDuplicate(expense)
            }
        }
    }

    private fun parseExpense(pkg: String, content: String, postTime: Long): Expense? {
        // 微信格式样例（可能变化）："微信支付 支付成功 15.00元 商户名称"
        // 支付宝格式样例（可能变化）："支付宝 你有一笔15.00元的支出 商户名称"

        val amount = extractAmount(content) ?: return null
        val merchant = extractMerchant(content) ?: "未知商户"
        val now = if (postTime > 0) postTime else System.currentTimeMillis()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))

        val source = when (pkg) {
            "com.tencent.mm" -> "wechat_notification"
            "com.eg.android.AlipayGphone" -> "alipay_notification"
            else -> "notification"
        }

        val raw = "$source|$amount|$merchant|$dateStr|$postTime"
        val hash = md5(raw)

        return Expense(
            amount = amount,
            merchant = merchant,
            dateTime = now,
            dateStr = dateStr,
            source = source,
            uniqueHash = hash,
            type = 1
        )
    }

    private fun extractAmount(text: String): Double? {
        // 匹配常见金额格式：15.00元、15.00、￥15.00、-15.00 等
        val regex = Regex("""[¥￥]?\s*([0-9]+\.?[0-9]{0,2})\s*[元]?""")
        val matches = regex.findAll(text).toList()
        // 通常最大的数字是金额
        return matches.mapNotNull { it.groupValues[1].toDoubleOrNull() }.maxOrNull()
    }

    private fun extractMerchant(text: String): String? {
        // 简单启发式：尝试提取商户名（通常跟在金额后面或在特定关键词后）
        // 如果无法解析，返回空，由用户手动补充
        val keywords = listOf("商户", "商家", "付款给", "向", "在")
        for (kw in keywords) {
            val idx = text.indexOf(kw)
            if (idx >= 0) {
                val sub = text.substring(idx + kw.length).trim()
                if (sub.isNotEmpty() && sub.length < 20) return sub
            }
        }
        return null
    }

    private fun md5(input: String): String {
        val bytes = MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {}
}
