package com.example.core.ads

import android.app.Activity
import android.content.Context
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Exact AdMob configuration supplied for OneApp: iMusic (com.minutetoplay.allInOneApp).
 */
object AdUnitIds {
    const val APP_ID = "ca-app-pub-6160291948538914~2057595586"
    const val APP_OPEN = "ca-app-pub-6160291948538914/6053576219"
    const val BANNER = "ca-app-pub-6160291948538914/5123637923"
    const val INTERSTITIAL = "ca-app-pub-6160291948538914/8871311244"
    const val NATIVE_ADVANCED = "ca-app-pub-6160291948538914/5710282086"
    const val REWARDED = "ca-app-pub-6160291948538914/1565179637"
    const val REWARDED_INTERSTITIAL = "ca-app-pub-6160291948538914/6245147908"
}

/**
 * Manages MobileAds initialization plus App Open, Interstitial, Rewarded,
 * and Rewarded Interstitial ads. All calls degrade gracefully offline or on no-fill
 * so core music playback is never interrupted or gated.
 */
class AdMobManager(private val context: Context) {
    private val initialized = AtomicBoolean(false)

    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadTimeMs = 0L
    private var isShowingAppOpen = false

    private var interstitialAd: InterstitialAd? = null
    private var lastInterstitialShownMs = 0L

    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    fun initialize() {
        if (initialized.compareAndSet(false, true)) {
            runCatching {
                MobileAds.initialize(context) {
                    loadAppOpenAd()
                    loadInterstitial()
                    loadRewarded()
                    loadRewardedInterstitial()
                }
            }
        }
    }

    fun loadAppOpenAd() {
        if (isAppOpenAvailable()) return
        runCatching {
            AppOpenAd.load(
                context,
                AdUnitIds.APP_OPEN,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        appOpenAd = ad
                        appOpenLoadTimeMs = System.currentTimeMillis()
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appOpenAd = null
                    }
                }
            )
        }
    }

    private fun isAppOpenAvailable(): Boolean {
        val fresh = System.currentTimeMillis() - appOpenLoadTimeMs < 4 * 3_600_000L
        return appOpenAd != null && fresh
    }

    fun showAppOpenIfReady(activity: Activity) {
        if (isShowingAppOpen || !isAppOpenAvailable()) {
            loadAppOpenAd()
            return
        }
        val ad = appOpenAd ?: return
        isShowingAppOpen = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                appOpenAd = null
                isShowingAppOpen = false
                loadAppOpenAd()
            }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                appOpenAd = null
                isShowingAppOpen = false
                loadAppOpenAd()
            }
        }
        runCatching { ad.show(activity) }
    }

    fun loadInterstitial() {
        if (interstitialAd != null) return
        runCatching {
            InterstitialAd.load(
                context,
                AdUnitIds.INTERSTITIAL,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        }
    }

    fun maybeShowInterstitial(activity: Activity, minCooldownMs: Long = 120_000L) {
        val now = System.currentTimeMillis()
        if (now - lastInterstitialShownMs < minCooldownMs) return
        val ad = interstitialAd ?: run {
            loadInterstitial()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                lastInterstitialShownMs = System.currentTimeMillis()
                loadInterstitial()
            }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                interstitialAd = null
                loadInterstitial()
            }
        }
        runCatching { ad.show(activity) }
    }

    fun loadRewarded() {
        if (rewardedAd != null) return
        runCatching {
            RewardedAd.load(
                context,
                AdUnitIds.REWARDED,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                    }
                }
            )
        }
    }

    fun showRewarded(activity: Activity, onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewardedAd ?: run {
            loadRewarded()
            onUnavailable()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadRewarded()
            }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                rewardedAd = null
                loadRewarded()
                onUnavailable()
            }
        }
        ad.show(activity) { onRewarded() }
    }

    fun loadRewardedInterstitial() {
        if (rewardedInterstitialAd != null) return
        runCatching {
            RewardedInterstitialAd.load(
                context,
                AdUnitIds.REWARDED_INTERSTITIAL,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                    }
                }
            )
        }
    }

    fun showRewardedInterstitial(activity: Activity, onRewarded: () -> Unit, onUnavailable: () -> Unit) {
        val ad = rewardedInterstitialAd ?: run {
            loadRewardedInterstitial()
            onUnavailable()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedInterstitialAd = null
                loadRewardedInterstitial()
            }
            override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                rewardedInterstitialAd = null
                loadRewardedInterstitial()
                onUnavailable()
            }
        }
        ad.show(activity) { onRewarded() }
    }
}

/**
 * Collapsible Banner Ad composable backed by AdMob Banner Ad Unit.
 * Hides cleanly if offline or ad fails to load.
 */
@Composable
fun AdMobBannerSlot(modifier: Modifier = Modifier) {
    var adLoaded by remember { mutableStateOf(false) }
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .then(if (adLoaded) Modifier.padding(vertical = 4.dp) else Modifier),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdUnitIds.BANNER
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                    }
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                    }
                }
                runCatching { loadAd(AdRequest.Builder().build()) }
            }
        },
        onRelease = { it.destroy() }
    )
}

/**
 * Native Advanced Ad card styled to match the iMusic dark neon design.
 * Automatically collapses if no ad fills.
 */
@Composable
fun AdMobNativeCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var nativeAd by remember { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(context) {
        runCatching {
            val loader = AdLoader.Builder(context, AdUnitIds.NATIVE_ADVANCED)
                .forNativeAd { ad ->
                    nativeAd?.destroy()
                    nativeAd = ad
                }
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
        onDispose {
            nativeAd?.destroy()
        }
    }

    val ad = nativeAd ?: return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            factory = { ctx ->
                NativeAdView(ctx).apply {
                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                    }
                    val badge = TextView(ctx).apply {
                        text = "Sponsored"
                        textSize = 10f
                        setTextColor(0xFFA6AEC8.toInt())
                    }
                    val headline = TextView(ctx).apply {
                        textSize = 15f
                        setTextColor(0xFFFFFFFF.toInt())
                        setPadding(0, 6, 0, 2)
                    }
                    val body = TextView(ctx).apply {
                        textSize = 12f
                        setTextColor(0xFFA6AEC8.toInt())
                        setPadding(0, 2, 0, 8)
                    }
                    val cta = Button(ctx).apply {
                        textSize = 12f
                        setTextColor(0xFFFFFFFF.toInt())
                        setBackgroundColor(0xFFF000A8.toInt())
                        gravity = Gravity.CENTER
                    }
                    container.addView(badge)
                    container.addView(headline)
                    container.addView(body)
                    container.addView(cta)
                    addView(container)

                    headlineView = headline
                    bodyView = body
                    callToActionView = cta
                }
            },
            update = { view ->
                (view.headlineView as? TextView)?.text = ad.headline
                (view.bodyView as? TextView)?.text = ad.body.orEmpty()
                (view.callToActionView as? Button)?.text = ad.callToAction ?: "Learn More"
                view.setNativeAd(ad)
            }
        )
    }
}
