package com.routemine.android

import android.Manifest
import android.content.pm.PackageManager
import android.net.InetAddresses
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.routemine.mobile.App
import java.net.InetAddress

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val pending = remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
                pending.value?.invoke(allowed)
                pending.value = null
            }
            App("http://10.0.2.2:8080", mobile = true) { address, connect ->
                if (Build.VERSION.SDK_INT >= 37 && requiresPermission(address)) {
                    pending.value = connect
                    permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                } else {
                    connect(true)
                }
            }
        }
    }

    @RequiresApi(37)
    private fun requiresPermission(address: String): Boolean {
        if (checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) return false
        val host = address.toUri().host ?: return false
        if (!InetAddresses.isNumericAddress(host)) return host.endsWith(".local") || '.' !in host
        val ip = InetAddress.getByName(host)
        val localIPv6 = ip.address.size == 16 && (ip.address.first().toInt() and 0xfe) == 0xfc
        return ip.isSiteLocalAddress || ip.isLinkLocalAddress || localIPv6
    }
}
