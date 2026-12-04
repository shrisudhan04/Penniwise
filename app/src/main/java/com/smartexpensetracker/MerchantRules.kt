package com.smartexpensetracker

import android.content.Context
import java.security.MessageDigest
import java.util.Locale

/**
 * On-device merchant-to-category rules.
 * Rules are stored locally and applied to future bank/UPI SMS imports.
 */
object MerchantRules {
    private const val PREFS_NAME = "merchant_category_rules"
    private const val PREFIX = "category_"

    fun normalize(merchant: String): String = merchant
        .trim()
        .lowercase(Locale.ROOT)
        .replace(Regex("\\s+"), " ")

    private fun key(merchant: String): String {
        val normalized = normalize(merchant)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return PREFIX + digest
    }

    fun saveCategory(context: Context, merchant: String, category: String) {
        if (normalize(merchant).isBlank() || category.isBlank()) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key(merchant), category.trim())
            .apply()
    }

    fun findCategory(context: Context, merchant: String): String? {
        if (normalize(merchant).isBlank()) return null
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key(merchant), null)
    }

    fun applyCategory(context: Context, merchant: String, fallbackCategory: String): String =
        findCategory(context, merchant) ?: fallbackCategory
}
