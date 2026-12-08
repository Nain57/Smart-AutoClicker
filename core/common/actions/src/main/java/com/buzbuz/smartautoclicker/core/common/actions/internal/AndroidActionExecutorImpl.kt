/*
 * Copyright (C) 2025 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.common.actions.internal

import android.accessibilityservice.AccessibilityService
import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.AndroidRuntimeException
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.actions.AndroidActionExecutor
import com.buzbuz.smartautoclicker.core.common.actions.internal.gesture.GestureExecutor
import com.buzbuz.smartautoclicker.core.common.actions.internal.notification.NotificationRequestExecutor
import com.buzbuz.smartautoclicker.core.common.actions.internal.text.TextExecutor
import com.buzbuz.smartautoclicker.core.common.actions.model.ActionNotificationRequest
import com.buzbuz.smartautoclicker.core.common.actions.model.BuiltGesture
import com.buzbuz.smartautoclicker.core.common.actions.model.HeldPointer

import kotlinx.coroutines.delay
import java.io.PrintWriter
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds


@Singleton
internal class AndroidActionExecutorImpl @Inject constructor(
    private val gestureExecutor: GestureExecutor,
    private val notificationRequestExecutor: NotificationRequestExecutor,
    private val textExecutor: TextExecutor,
) : AndroidActionExecutor {

    /** Keep the service in a week reference to avoid potential leak. */
    private var accessibilityServiceRef: WeakReference<AccessibilityService>? = null
    private val accessibilityService: AccessibilityService?
        get() {
            val ref = accessibilityServiceRef ?: let {
                Log.w(TAG, "Can't get accessibility service, init has not been called")
                return null
            }
            return ref.get() ?: let {
                Log.w(TAG, "Can't get accessibility service, it has been destroyed")
                null
            }
        }

    override fun getHeldPointer(): HeldPointer? =
        gestureExecutor.getHeldPointer()

    override fun init(service: AccessibilityService) {
        accessibilityServiceRef = WeakReference(service)
        notificationRequestExecutor.init(service)
    }

    override fun resetState() {
        gestureExecutor.clear(accessibilityServiceRef?.get())
        notificationRequestExecutor.clear()
    }

    override fun clear() {
        resetState()
        accessibilityServiceRef = null
    }

    override suspend fun dispatchBuiltGesture(gesture: BuiltGesture) {
        val service = accessibilityService ?: return

        if (!gestureExecutor.dispatchBuiltGesture(service, gesture)) {
            Log.w(TAG, "System did not execute the gesture properly, delaying processing to avoid spamming slow system")
            delay(500.milliseconds)
        }
    }

    override fun checkHeldPointer(): Boolean {
        if (!gestureExecutor.checkHeldPointer()) {
            Log.i(TAG, "Held pointer has been lifted by a user touch")
            return false
        }

        return gestureExecutor.getHeldPointer() != null
    }

    override suspend fun releaseHeldPointer() {
        val service = accessibilityService ?: return

        if (!gestureExecutor.releaseHeldPointer(service)) {
            Log.w(TAG, "System did not release the held pointer properly")
        }
    }

    override suspend fun dispatchPixelWorkaroundGestureIfNeeded() {
        val service = accessibilityService ?: return
        gestureExecutor.dispatchPixelWorkaroundGestureIfNeeded(service)
    }

    override fun performGlobalAction(globalAction: Int) {
        val service = accessibilityService ?: return

        try {
            service.performGlobalAction(globalAction)
        } catch (ex: Exception) {
            Log.w(TAG, "Can't execute global action.", ex)
        }
    }

    override fun writeTextOnFocusedItem(text: String, validate: Boolean) {
        val service = accessibilityService ?: return

        textExecutor.writeText(service, text, validate)
    }

    override fun startActivity(intent: Intent) {
        val service = accessibilityService ?: return

        try {
            service.startActivity(intent)
        } catch (anfe: ActivityNotFoundException) {
            Log.w(TAG, "Can't start activity, it is not found.", anfe)
        } catch (arex: AndroidRuntimeException) {
            Log.w(TAG, "Can't start activity, Intent is invalid: $intent", arex)
        } catch (iaex: IllegalArgumentException) {
            Log.w(TAG, "Can't start activity, Intent contains invalid arguments: $intent", iaex)
        } catch (secEx: SecurityException) {
            Log.w(TAG, "Can't start activity with intent $intent, permission is denied by the system", secEx)
        } catch (npe: NullPointerException) {
            Log.w(TAG, "Can't start activity with intent $intent, intent is invalid", npe)
        }
    }

    override fun sendBroadcast(intent: Intent) {
        val service = accessibilityService ?: return

        try {
            service.sendBroadcast(intent)
        } catch (iaex: IllegalArgumentException) {
            Log.w(TAG, "Can't send broadcast, Intent is invalid: $intent", iaex)
        } catch (secEx: SecurityException) {
            Log.w(TAG, "Can't send broadcast with intent $intent, permission is denied by the system", secEx)
        }
    }

    override fun postNotification(notificationRequest: ActionNotificationRequest) {
        accessibilityService ?: return // No need for service here, but init state is bound to it
        notificationRequestExecutor.postNotification(notificationRequest)
    }

    override fun dump(writer: PrintWriter, prefix: CharSequence) {
        gestureExecutor.dump(writer, prefix)
    }
}

private const val TAG = "ServiceActionExecutor"