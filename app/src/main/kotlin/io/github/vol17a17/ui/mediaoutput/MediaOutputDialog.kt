/*
 * Standalone (non-SystemUI) port example of the Android 17 media-output dialog's
 * window / dim / no-shadow / predictive-back behavior.
 *
 * Portions Copyright (C) 2023-2025 The Android Open Source Project.
 * Adapted from AOSP packages/SystemUI/... (Apache License, Version 2.0):
 *   animation/back/BackAnimationSpec.kt
 *   animation/back/BackAnimationSpecForSysUi.kt
 *   animation/back/OnBackAnimationCallbackExtension.kt
 *   animation/back/FlingOnBackAnimationCallback.kt
 *   statusbar/phone/SystemUIDialog.java
 *   media/dialog/MediaOutputDialogDelegate.kt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.vol17a17.ui.mediaoutput

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.ComponentDialog
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.FlingAnimation
import androidx.dynamicanimation.animation.FloatValueHolder
import io.github.vol17a17.R

// ---------------------------------------------------------------------------------------------
// 1) Window: a real Dialog window with the official attributes.
//    Required theme (res/values/styles.xml + values-night/styles.xml):
//
//      <style name="Theme.Vol17.MediaOutputDialog" parent="android:style/Theme.DeviceDefault.Light.Dialog">
//        <item name="android:windowIsFloating">true</item>
//        <item name="android:windowNoTitle">true</item>
//        <item name="android:windowBackground">@android:color/transparent</item>
//        <item name="android:windowElevation">0dp</item>
//        <item name="android:backgroundDimEnabled">true</item>
//        <item name="android:backgroundDimAmount">0.7</item>
//        <item name="android:windowAnimationStyle">@style/Animation.Vol17.MediaOutputDialog</item>
//        <item name="android:windowLayoutInDisplayCutoutMode">always</item>
//      </style>
//      <!-- values-night: parent="@android:style/Theme.DeviceDefault.Dialog",
//           backgroundDimAmount = 0.6 -->
//
//      <style name="Animation.Vol17.MediaOutputDialog">
//        <item name="android:windowEnterAnimation">@anim/vol17_popup_enter_material</item>
//        <item name="android:windowExitAnimation">@anim/vol17_popup_exit_material</item>
//      </style>
//
//    Copy the platform XMLs to keep the official default-dialog animation:
//      vol17_popup_enter_material.xml : alpha 0->1 + translateY 20dp->0, 220ms, @interpolator/standard
//      vol17_popup_exit_material.xml  : alpha 1->0 + translateY 0->-10dp, 150ms,
//                                       @interpolator/standard_accelerate
//    (standard = PathInterpolator(0.2,0,0,1); standard_accelerate = (0.3,0,1,1).)
// ---------------------------------------------------------------------------------------------

/**
 * Example host:
 *
 *   val dialog = Vol17MediaOutputDialog(context) {
 *       MaterialTheme { Vol17MediaOutputCard(onConnectDevice = ..., onDone = { ... }) }
 *   }
 *   dialog.show()
 *
 * On a Service (accessibility overlay) context this sets TYPE_ACCESSIBILITY_OVERLAY, mirroring
 * the existing VolumePanelDialog approach. A normal Activity context keeps the default dialog
 * window type. SystemUI's TYPE_STATUS_BAR_SUB_PANEL is privileged and is NOT used here.
 */
class Vol17MediaOutputDialog(
    private val hostContext: Context,
    private val content: @Composable () -> Unit,
) : ComponentDialog(hostContext, R.style.Theme_Vol17_MediaOutputDialog) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setCancelable(true)
        setCanceledOnTouchOutside(true) // Dialog default; AOSP relies on it for the centered path.

        val w = window ?: return
        val night = (hostContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        // Official: TYPE_STATUS_BAR_SUB_PANEL. Standalone substitute:
        if (hostContext !is Activity) {
            w.setType(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        }
        w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        // Leave focus with the hosting window so its Activity/PredictiveBackHandler
        // (or the overlay's custom edge gesture) receives the back gesture. A
        // floating Dialog window is not a predictive-back target on this ROM.
        w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        w.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
        // AOSP SystemUIDialog.applyFlags also adds FLAG_SHOW_WHEN_LOCKED. Only add it if your
        // app is allowed to show over the keyguard; it is not needed outside SystemUI.
        // w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        w.setDimAmount(if (night) 0.6f else 0.7f) // official day/night dim amounts
        w.setGravity(Gravity.CENTER)
        w.setTitle("Available devices for audio output.")
        w.attributes = w.attributes.apply {
            fitInsetsTypes =
                WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars()
            fitInsetsSides = WindowInsets.Side.all()
            isFitInsetsIgnoringVisibility = true
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        w.setLayout(mediaOutputDialogWidthPx(hostContext), ViewGroup.LayoutParams.WRAP_CONTENT)
        // Note: AOSP additionally lets the default window background (16dp inset / 28dp radius)
        // sit behind the 20dp content background. Here the transparent window + Compose card is
        // visually equivalent in portrait; if you add the inset drawable, add its optical
        // horizontal insets (32dp landscape) to the width, as SystemUIDialog does.

        val view = ComposeView(hostContext).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { content() }
        }
        setContentView(view)

        registerOfficialPredictiveBack()
    }

    /** AOSP: large_dialog_width = match_parent (portrait), 348dp (land), 472dp (sw600dp). */
    private fun mediaOutputDialogWidthPx(context: Context): Int {
        val c = context.resources.configuration
        val dm = context.resources.displayMetrics
        return when {
            c.smallestScreenWidthDp >= 600 -> dp(472, dm)
            c.orientation == Configuration.ORIENTATION_LANDSCAPE -> dp(348, dm)
            else -> WindowManager.LayoutParams.MATCH_PARENT
        }
    }

    private fun dp(value: Int, dm: DisplayMetrics): Int =
        (value * dm.density + 0.5f).toInt()

    // -----------------------------------------------------------------------------------------
    // 2) Predictive back, ported 1:1 from SystemUI's floatingSystemSurfacesForSysUi spec.
    //    Public API 34+; for API 31-33 fall back to OnBackPressedDispatcher/KEYCODE_BACK.
    // -----------------------------------------------------------------------------------------
    private var backCallback: OnBackAnimationCallback? = null

    private fun registerOfficialPredictiveBack() {
        if (Build.VERSION.SDK_INT < 34) return
        val w = window ?: return
        val target: View = w.decorView
        val dm = target.resources.displayMetrics
        val callback = OfficialFloatingSurfaceBackCallback(dm, target) { dismiss() }
        backCallback = callback
        val dispatcher = onBackInvokedDispatcher

        // AOSP registers/unregisters with view attach/detach (DialogKt helper).
        target.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    dispatcher.registerOnBackInvokedCallback(
                        OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                        callback,
                    )
                }

                override fun onViewDetachedFromWindow(v: View) {
                    dispatcher.unregisterOnBackInvokedCallback(callback)
                    v.removeOnAttachStateChangeListener(this)
                    backCallback = null
                }
            }
        )
        if (target.isAttachedToWindow) {
            dispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
        }
    }
}

/**
 * AOSP `BackAnimationSpec.createFloatingSurfaceAnimationSpec` for
 * `floatingSystemSurfacesForSysUi(maxMarginXdp=8, maxMarginYdp=8, minScale=0.9)`
 * plus `FlingOnBackAnimationCallback(progressInterpolator = LINEAR)`.
 *
 * Platform (WindowOnBackInvokedDispatcher + BackProgressAnimator) already spring-smooths the
 * progress it delivers, and on cancel it springs progress back to 0 while continuing to call
 * onBackProgressed; our onBackCancelled therefore only has to reset bookkeeping.
 */
@RequiresApi(34)
private class OfficialFloatingSurfaceBackCallback(
    private val dm: DisplayMetrics,
    private val target: View,
    private val onDismiss: () -> Unit,
) : OnBackAnimationCallback {

    // BACK_GESTURE = Android's "decelerating with slight initial acceleration" curve.
    private val backGesture = PathInterpolator(0.1f, 0.1f, 0f, 1f)
    private val progressInterpolator = LinearInterpolator()

    private val velocityTracker = VelocityTracker.obtain()
    private var downTime = 0L
    private var initialY = 0f
    private var lastEvent: BackEvent? = null
    private var fling: FlingAnimation? = null

    private val flingUpdate = DynamicAnimation.OnAnimationUpdateListener { _, value, _ ->
        val e = lastEvent ?: return@OnAnimationUpdateListener
        val event = BackEvent(
            e.touchX, e.touchY, value / SCALE_FACTOR, e.swipeEdge, e.frameTimeMillis,
        )
        applyTransform(event)
    }

    private val flingEnd = DynamicAnimation.OnAnimationEndListener { _, _, _, _ ->
        onDismiss()
        reset()
    }

    override fun onBackStarted(backEvent: BackEvent) {
        reset()
        downTime = backEvent.frameTimeMillis
        initialY = backEvent.touchY
    }

    override fun onBackProgressed(backEvent: BackEvent) {
        val progress = progressInterpolator.getInterpolation(backEvent.progress)
        if (downTime != 0L) {
            velocityTracker.addMovement(
                MotionEvent.obtain(
                    downTime,
                    backEvent.frameTimeMillis,
                    MotionEvent.ACTION_MOVE,
                    progress * SCALE_FACTOR,
                    0f,
                    0,
                )
            )
        }
        val event = BackEvent(
            backEvent.touchX,
            backEvent.touchY,
            progress,
            backEvent.swipeEdge,
            backEvent.frameTimeMillis,
        )
        lastEvent = event
        applyTransform(event)
    }

    override fun onBackInvoked() {
        val e = lastEvent
        if (e == null) {
            onDismiss()
            reset()
            return
        }
        velocityTracker.computeCurrentVelocity(1000)
        fling = FlingAnimation(FloatValueHolder())
            .setStartValue(e.progress * SCALE_FACTOR)
            .setFriction(FLING_FRICTION)
            .setStartVelocity(velocityTracker.xVelocity)
            .setMinValue(0f)
            .setMaxValue(SCALE_FACTOR)
            .also {
                it.addUpdateListener(flingUpdate)
                it.addEndListener(flingEnd)
                it.start()
            }
    }

    override fun onBackCancelled() {
        // Platform already animated progress back to 0 with SpringForce(STIFFNESS_MEDIUM,
        // DAMPING_RATIO_NO_BOUNCY) and delivered onBackProgressed for each frame.
        reset()
    }

    private fun applyTransform(backEvent: BackEvent) {
        val screenWidth = dm.widthPixels.toFloat()
        val screenHeight = dm.heightPixels.toFloat()
        val maxMarginX = 8f * dm.density
        val maxMarginY = 8f * dm.density
        val minScale = 0.9f

        val direction = when (backEvent.swipeEdge) {
            BackEvent.EDGE_LEFT -> 1f
            BackEvent.EDGE_RIGHT -> -1f
            else -> 0f
        }
        val progressX = backEvent.progress
        val progressY = (backEvent.touchY - initialY) / screenHeight
        val maxTranslationX = (screenWidth - screenWidth * minScale) / 2f - maxMarginX
        val maxTranslationY = (screenHeight - screenHeight * minScale) / 2f - maxMarginY
        val ratioTranslateX = backGesture.getInterpolation(progressX)
        val ratioTranslateY = progressY // LINEAR
        val ratioScale = backGesture.getInterpolation(progressX)

        target.translationX = ratioTranslateX * direction * maxTranslationX
        target.translationY = ratioTranslateY * maxTranslationY
        target.scaleX = 1f - ratioScale * (1f - minScale)
        target.scaleY = 1f - ratioScale * (1f - minScale)
        // No alpha / dim change on purpose: the official spec only translates and scales.
    }

    private fun reset() {
        velocityTracker.clear()
        fling?.removeUpdateListener(flingUpdate)
        fling?.removeEndListener(flingEnd)
        fling = null
        lastEvent = null
        downTime = 0L
    }

    private companion object {
        const val FLING_FRICTION = 6f
        const val SCALE_FACTOR = 100f
    }
}

// ---------------------------------------------------------------------------------------------
// 3) Compose card. Official geometry: 20dp corners, surfaceContainer; no shadow.
//    The official gesture/back animation targets this card (in the DialogTransitionAnimator
//    path the fake dialog card view; otherwise the window's DecorView).
// ---------------------------------------------------------------------------------------------
@Composable
fun Vol17MediaOutputCard(
    onConnectDevice: () -> Unit,
    onDone: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // AOSP MediaOutput.Dialog.QuickAccessButton = M3 OutlinedButton.Icon:
            // 18dp icon, start padding 8dp, end padding 12dp, vertical insets 8dp, small shape.
            OutlinedButton(
                onClick = onConnectDevice,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(
                    start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp,
                ),
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Connect device", style = MaterialTheme.typography.labelLarge)
            }

            // Official: RecyclerView device list with max height 355dp, 16dp horizontal item
            // margins, 44dp Material slider per device, footer surfaceContainer -> High on scroll.
            Button(onClick = onDone) {
                Text("Done", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Optional: 4) If you want the shared-element open instead of the default 220ms window
// animation, the AOSP transitions use these springs (DialogTransitionAnimator.kt):
//   LAUNCH  centerX/Y stiffness 700, damping 1.1 ; scale stiffness 700, damping 1.3
//   COLLAPSE centerX/Y stiffness 380, damping 0.9/0.87 ; scale stiffness 380, damping 0.9
// and the dim fades over a 500ms no-op window enter animation. In a standalone app the most
// faithful lightweight approach is a fullscreen transparent Dialog whose card bounds animate
// from the tapped view rect to the final card rect using those springs, with a black scrim
// of 0.6/0.7 fading over 500ms; the predictive-back callback above must target that card.
// ---------------------------------------------------------------------------------------------
