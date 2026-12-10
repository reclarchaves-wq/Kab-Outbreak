package com.example.data

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

class UpgradeAdManager(private val context: Context) {
    private var initialized = false
    private var isLoading = false
    private var interstitialAd: InterstitialAd? = null

    companion object {
        // Official Google Mobile Ads Test Interstitial Ad Unit ID
        private const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    }

    fun initializeIfNeeded(isOnline: Boolean) {
        if (!initialized) {
            runCatching {
                MobileAds.initialize(context.applicationContext) {}
                initialized = true
            }
        }
        preloadIfOnline(isOnline)
    }

    fun preloadIfOnline(isOnline: Boolean) {
        if (!isOnline || isLoading || interstitialAd != null) return
        if (!initialized) {
            runCatching {
                MobileAds.initialize(context.applicationContext) {}
                initialized = true
            }
        }
        isLoading = true
        runCatching {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                context.applicationContext,
                TEST_INTERSTITIAL_AD_UNIT_ID,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoading = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoading = false
                    }
                }
            )
        }.onFailure {
            isLoading = false
        }
    }

    fun showUpgradeAd(
        activity: Activity?,
        isOnline: Boolean,
        onAdCompleted: () -> Unit,
        onFallbackToInAppAd: () -> Unit
    ) {
        val loaded = interstitialAd
        if (activity != null && !activity.isFinishing && isOnline && loaded != null) {
            loaded.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    interstitialAd = null
                    preloadIfOnline(isOnline)
                    onAdCompleted()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    interstitialAd = null
                    preloadIfOnline(isOnline)
                    onFallbackToInAppAd()
                }
            }
            runCatching {
                loaded.show(activity)
            }.onFailure {
                interstitialAd = null
                onFallbackToInAppAd()
            }
        } else {
            preloadIfOnline(isOnline)
            onFallbackToInAppAd()
        }
    }
}
