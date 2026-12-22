package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.AdChoicesView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * AdMob Native Advanced ad card. The caller controls placement/frequency.
 * A failed load renders no placeholder and never blocks organic content.
 */
@Composable
fun DeerNativeAdCard(
    adUnitId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var nativeAd by remember(adUnitId) { mutableStateOf<NativeAd?>(null) }

    DisposableEffect(adUnitId) {
        var active = true
        if (adUnitId.isNotBlank()) {
            val loader = AdLoader.Builder(context, adUnitId)
                .forNativeAd { loaded ->
                    if (active) nativeAd = loaded else loaded.destroy()
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        if (active) nativeAd = null
                    }
                })
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
        onDispose {
            active = false
            nativeAd?.destroy()
            nativeAd = null
        }
    }

    val ad = nativeAd
    if (ad != null) {
        AndroidView(
            modifier = modifier.fillMaxWidth().heightIn(min = 190.dp).padding(vertical = 2.dp),
            factory = { ctx -> createNativeAdView(ctx) },
            update = { view -> bindNativeAd(view, ad) }
        )
    }
}

private fun createNativeAdView(context: android.content.Context): NativeAdView {
    val dp = context.resources.displayMetrics.density
    fun px(value: Int) = (value * dp).toInt()
    val root = NativeAdView(context)
    val card = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(14), px(12), px(14), px(14))
        background = GradientDrawable().apply {
            setColor(AndroidColor.rgb(28, 31, 43))
            cornerRadius = px(18).toFloat()
            setStroke(px(1), AndroidColor.rgb(65, 77, 105))
        }
    }
    val top = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    val adLabel = TextView(context).apply {
        text = "Ad"
        textSize = 11f
        setTextColor(AndroidColor.WHITE)
        setPadding(px(7), px(3), px(7), px(3))
        background = GradientDrawable().apply {
            setColor(AndroidColor.rgb(54, 73, 103))
            cornerRadius = px(5).toFloat()
        }
    }
    val advertiser = TextView(context).apply {
        textSize = 11f
        setTextColor(AndroidColor.LTGRAY)
        setPadding(px(8), 0, 0, 0)
    }
    val adChoices = AdChoicesView(context)
    top.addView(adLabel)
    top.addView(advertiser, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
    top.addView(adChoices)
    card.addView(top)

    val media = MediaView(context).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, px(150)
        ).apply { topMargin = px(10) }
    }
    card.addView(media)

    val headline = TextView(context).apply {
        textSize = 17f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(AndroidColor.WHITE)
        setPadding(0, px(10), 0, px(3))
    }
    card.addView(headline)

    val body = TextView(context).apply {
        textSize = 13f
        setTextColor(AndroidColor.LTGRAY)
        maxLines = 3
    }
    card.addView(body)

    val bottom = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, px(10), 0, 0)
    }
    val icon = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(px(38), px(38))
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val cta = Button(context).apply {
        isAllCaps = false
        textSize = 13f
        setTextColor(AndroidColor.WHITE)
        backgroundTintList = android.content.res.ColorStateList.valueOf(AndroidColor.rgb(0, 188, 212))
    }
    bottom.addView(icon)
    bottom.addView(cta, LinearLayout.LayoutParams(0, px(44), 1f).apply {
        marginStart = px(12)
    })
    card.addView(bottom)
    root.addView(card, FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ))
    root.adChoicesView = adChoices
    root.mediaView = media
    root.headlineView = headline
    root.bodyView = body
    root.iconView = icon
    root.callToActionView = cta
    root.advertiserView = advertiser
    return root
}

private fun bindNativeAd(view: NativeAdView, ad: NativeAd) {
    (view.headlineView as? TextView)?.text = ad.headline
    (view.bodyView as? TextView)?.apply {
        text = ad.body.orEmpty()
        visibility = if (ad.body.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.advertiserView as? TextView)?.text = ad.advertiser.orEmpty()
    (view.callToActionView as? Button)?.apply {
        text = ad.callToAction ?: "Learn more"
        visibility = if (ad.callToAction.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.iconView as? ImageView)?.apply {
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon == null) android.view.View.GONE else android.view.View.VISIBLE
    }
    (view.mediaView as? MediaView)?.setMediaContent(ad.mediaContent)
    view.setNativeAd(ad)
}
