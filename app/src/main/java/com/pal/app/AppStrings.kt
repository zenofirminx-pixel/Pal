package com.pal.app

import android.annotation.SuppressLint
import android.content.Context

/** Localized strings, usable both inside and outside composables. */
@SuppressLint("StaticFieldLeak")
object AppStrings {
    var context: Context? = null

    val language: String
        get() = context?.resources?.configuration?.locales?.get(0)?.language ?: "en"
}

fun tr(id: Int, vararg args: Any?): String {
    val context = AppStrings.context ?: return ""
    return if (args.isEmpty()) context.getString(id)
    else context.getString(id, *args.map { it.toString() }.toTypedArray())
}
