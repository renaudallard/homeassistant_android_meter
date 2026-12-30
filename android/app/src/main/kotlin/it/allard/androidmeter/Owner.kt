/*
 * Copyright (c) 2026, Renaud Allard <renaud@allard.it>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice,
 *    this list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */

package it.allard.androidmeter

import android.app.KeyguardManager
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock

/*
 * Days a phone runs before it is rebooted. The camera driver of a Motorola
 * edge 20 fails once the uptime in milliseconds no longer fits 32 bits,
 * after 49.7 days, and only a reboot brings it back.
 */
private const val MAX_UPTIME_MS = 30 * 24 * 60 * 60 * 1000L

/** Does nothing: Android wants one in an app to make it device owner. */
class Admin : DeviceAdminReceiver()

/**
 * What the app may do as device owner of the phone, a role it only gets
 * from adb: reboot the phone, and start the watch with no tap.
 */
object Owner {
    /* None on a phone made without device administration. */
    private fun policy(context: Context): DevicePolicyManager? =
        context.getSystemService(DevicePolicyManager::class.java)

    fun held(context: Context): Boolean = policy(context)?.isDeviceOwnerApp(context.packageName) ?: false

    /*
     * Whether the phone has a screen lock: Android then tells the app of a
     * reboot only once the phone is unlocked, and the watch would wait.
     */
    fun locked(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    fun rebootIfDue(context: Context) {
        if (SystemClock.elapsedRealtime() < MAX_UPTIME_MS) return
        if (!held(context) || locked(context)) return
        try {
            policy(context)?.reboot(ComponentName(context, Admin::class.java))
        } catch (e: RuntimeException) {
            /* Refused, during a call say: asked again after the next picture. */
        }
    }

    @Suppress("DEPRECATION")
    fun giveUp(context: Context) {
        policy(context)?.clearDeviceOwnerApp(context.packageName)
    }
}
