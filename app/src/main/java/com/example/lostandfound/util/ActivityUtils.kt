/**
 * Header: Provides the Context.findActivity() extension.
 * Unwraps a possibly-wrapped Compose LocalContext (e.g. wrapped by theming) down to the underlying Activity.
 * Needed wherever an API requires a real Activity token rather than a plain Context, such as Phone Auth's reCAPTCHA fallback UI.
 */

package com.example.lostandfound.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/** Unwraps to the underlying [Activity] — Compose's LocalContext.current isn't always the
 *  Activity itself directly, it can be wrapped (e.g. by theming). Needed wherever a Firebase (or
 *  other) API requires an Activity token rather than a plain [Context], such as Phone Auth's
 *  reCAPTCHA/Play Integrity fallback UI. */
fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
