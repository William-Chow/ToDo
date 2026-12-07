package com.menu.my.todo.ads

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * The banner, anchored at the very bottom of a screen with nothing tappable beside it.
 *
 * Up to 1.4 the banner sat flush on top of the bottom navigation bar, with the add button floating
 * just above it: 2 clicks out of 26 impressions (7.7%), several times a normal banner's rate, which is
 * what mis-taps look like — and what AdMob treats as invalid traffic. Now the screens that carry it
 * have no bottom bar and no floating button, a divider and a margin set it apart from the list above,
 * and lists end with padding so their last row never touches it.
 *
 * Nothing is drawn until an ad loads, and the slot collapses if the request fails, so a missing ad
 * leaves no gap. The size is the anchored adaptive one for the screen width, which fills better than
 * the fixed 320x50.
 */
@Composable
fun AdBanner(
    modifier: Modifier = Modifier,
    adUnitId: String = AdConfig.BANNER_AD_UNIT_ID
) {
    var visible by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    if (failed) return

    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    val adSize = remember(widthDp) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp) }
    val adView = remember(adUnitId, adSize) {
        AdView(context).apply {
            setAdSize(adSize)
            this.adUnitId = adUnitId
            adListener = object : AdListener() {
                override fun onAdLoaded() {
                    Log.i(AD_LOG_TAG, "Banner loaded")
                    visible = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    // code 3 = no fill, normal for a freshly created unit; 1 = invalid request,
                    // which usually means the unit ID and the manifest app ID disagree.
                    Log.w(AD_LOG_TAG, "Banner failed: code=${error.code} ${error.message}")
                    failed = true
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }

    // A banner keeps auto-refreshing (and burning impressions) while the app is backgrounded
    // unless it is explicitly paused with the host lifecycle.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                Lifecycle.Event.ON_RESUME -> adView.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            if (visible) HorizontalDivider()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (visible) 8.dp else 0.dp, bottom = if (visible) 4.dp else 0.dp)
                    .height(if (visible) adSize.height.dp else 0.dp),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(factory = { adView })
            }
        }
    }
}
