package dev.italopaulino.droidtunes

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

private const val SHAKE_DURATION_MS = 400L

@Suppress("MagicNumber")
private val shakePositions = floatArrayOf(0f, 20f, -20f, 15f, -15f, 10f, -10f, 5f, -5f, 0f)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            App()
        }

        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val shake = ObjectAnimator.ofFloat(
                splashScreenView.view,
                View.TRANSLATION_X,
                *shakePositions,
            )

            shake.apply {
                duration = SHAKE_DURATION_MS
                doOnEnd { splashScreenView.remove() }
                start()
            }
        }
    }
}
