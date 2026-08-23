package com.uplock.alarm

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.uplock.alarm.alarm.AlarmRingingService
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppManifestPolicyTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun appDoesNotRequestInternetPermission() {
        val packageInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )

        assertFalse(packageInfo.requestedPermissions.orEmpty().contains(Manifest.permission.INTERNET))
        assertFalse(
            packageInfo.requestedPermissions.orEmpty().contains(Manifest.permission.ACCESS_NETWORK_STATE)
        )
    }

    @Test
    fun ringingComponentsAreNotExported() {
        val service = context.packageManager.getServiceInfo(
            ComponentName(context, AlarmRingingService::class.java),
            0
        )
        val activity = context.packageManager.getActivityInfo(
            ComponentName(context, AlarmRingingActivity::class.java),
            0
        )

        assertFalse(service.exported)
        assertFalse(activity.exported)
    }
}
