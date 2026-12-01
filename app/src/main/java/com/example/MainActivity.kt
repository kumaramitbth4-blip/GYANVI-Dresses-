package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppMode
import com.example.ui.GyanviRootApp
import com.example.ui.GyanviViewModel
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<Pair<Long?, AppMode?>?>(null)
    private var deepLinkNonce by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        pendingDeepLink = extractDeepLink(intent)
        setContent {
            val vm: GyanviViewModel = viewModel()
            LaunchedEffect(deepLinkNonce, pendingDeepLink) {
                val link = pendingDeepLink ?: return@LaunchedEffect
                val (pid, mode) = link
                vm.setAppMode(mode ?: AppMode.USER_APP)
                if (pid != null) {
                    vm.selectedProductId.value = pid
                }
                pendingDeepLink = null
            }
            GyanviRootApp(viewModel = vm)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink = extractDeepLink(intent)
        deepLinkNonce++
    }

    private fun extractDeepLink(intent: Intent?): Pair<Long?, AppMode?>? {
        val data = intent?.data ?: return null
        if (data.scheme == "gyanvidresses") {
            val pid = data.getQueryParameter("product")?.toLongOrNull()
            val mode = when (data.getQueryParameter("mode")?.lowercase()) {
                "admin" -> AppMode.ADMIN_PANEL
                "seller" -> AppMode.SELLER_PANEL
                "delivery", "rider" -> AppMode.DELIVERY_PANEL
                "web", "website" -> AppMode.WEBSITE_VIEW
                else -> AppMode.USER_APP
            }
            return pid to mode
        }
        return null
    }
}

