package org.invokevirtual.launcher.system

import android.app.ActivityOptions
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import org.invokevirtual.launcher.R

internal fun shouldOpenGooglePage(
    dragDeltaX: Float,
    thresholdPx: Float,
    enabled: Boolean,
    isEditMode: Boolean,
    isOverlayOpen: Boolean,
    isRtl: Boolean = false,
): Boolean {
    if (!enabled || isEditMode || isOverlayOpen) return false
    return if (isRtl) dragDeltaX < -thresholdPx else dragDeltaX > thresholdPx
}

internal fun normalizeGoogleSearchQuery(rawQuery: String): String? =
    rawQuery.trim().takeIf { it.isNotEmpty() }

/**
 * Launches the Google App (Discover + Search) when swiping from the left side of the Home Canvas,
 * falling back to system web search or google.com if the Google App is absent.
 */
object GooglePageLauncher {
    const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

    fun open(
        context: Context,
        reducedMotion: Boolean = false,
    ): Boolean {
        val options: Bundle? = if (reducedMotion) {
            null
        } else {
            runCatching {
                ActivityOptions.makeCustomAnimation(
                    context,
                    R.anim.google_enter_from_left,
                    R.anim.home_exit_to_right,
                ).toBundle()
            }.getOrNull()
        }

        for (intent in buildCandidateIntents(context.packageManager)) {
            val launched = runCatching {
                context.startActivity(intent, options)
            }.isSuccess || runCatching {
                context.startActivity(intent)
            }.isSuccess
            if (launched) return true
        }
        return false
    }

    fun openSearchBar(
        context: Context,
        reducedMotion: Boolean = false,
    ): Boolean {
        val textAssistIntent = Intent("com.google.android.googlequicksearchbox.TEXT_ASSIST").apply {
            setPackage(GOOGLE_APP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(textAssistIntent) }.isSuccess) {
            return true
        }
        return open(context, reducedMotion = reducedMotion)
    }

    fun search(
        context: Context,
        rawQuery: String,
    ): Boolean {
        val query = normalizeGoogleSearchQuery(rawQuery) ?: return open(context)
        for (intent in buildSearchIntents(query)) {
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return false
    }

    internal fun buildSearchIntents(query: String): List<Intent> {
        val googleAppSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
            setPackage(GOOGLE_APP_PACKAGE)
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val genericWebSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val browserSearch = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return listOf(googleAppSearch, genericWebSearch, browserSearch)
    }

    internal fun buildCandidateIntents(packageManager: PackageManager): List<Intent> {
        val googleAppIntent = runCatching {
            packageManager.getLaunchIntentForPackage(GOOGLE_APP_PACKAGE)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        }.getOrNull()

        val webSearchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val browserFallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return listOfNotNull(googleAppIntent, webSearchIntent, browserFallback)
    }
}
