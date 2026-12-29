package com.starframe.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Screen 1: Full-screen cosmic splash screen for StarFrame.
 * Expands the official StarFrame logo smoothly from a single glowing dot
 * at the exact center of the screen until it fits cleanly, then routes to
 * OnboardingFragment or HomeFragment inside MainActivity.
 */
public class SplashActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "starframe_prefs";
    public static final String KEY_IS_LOGGED_IN = "is_logged_in";

    public static final String EXTRA_START_DESTINATION = "extra_start_destination";
    public static final String DEST_ONBOARDING = "onboarding";
    public static final String DEST_HOME = "home";

    private static final long DOT_INTRO_MS = 220L;
    private static final long LOGO_EXPAND_DURATION_MS = 1650L;
    private static final long SPLASH_DELAY_MS = 4000L;

    private final Handler navigationHandler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = this::navigateNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        boolean darkEnabled = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getBoolean(SettingsFragment.KEY_DARK_MODE, false);
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
                darkEnabled
                        ? androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
                        : androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
        );
        super.onCreate(savedInstanceState);
        enableFullScreenTheatreMode();
        setContentView(R.layout.activity_splash);

        View centerDot = findViewById(R.id.viewCenterDot);
        ImageView logoImageView = findViewById(R.id.ivSplashLogo);

        startDotToFitAnimation(centerDot, logoImageView);

        navigationHandler.postDelayed(navigateRunnable, SPLASH_DELAY_MS);
    }

    /**
     * Hides status and navigation bars edge-to-edge for a theatre-like splash experience.
     */
    private void enableFullScreenTheatreMode() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        View decorView = getWindow().getDecorView();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), decorView);

        if (controller != null) {
            controller.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            );
            controller.hide(WindowInsetsCompat.Type.systemBars());
        }
    }

    /**
     * Shows a glowing dot at the screen center, then smoothly blooms the
     * StarFrame logo from scale 0.02 (a single dot) until it fits cleanly at 1.0.
     */
    private void startDotToFitAnimation(View dot, ImageView logo) {
        // 1. Quick glowing dot pop at center
        dot.setAlpha(0f);
        dot.setScaleX(0.2f);
        dot.setScaleY(0.2f);
        dot.animate()
                .alpha(1f)
                .scaleX(1.2f)
                .scaleY(1.2f)
                .setDuration(DOT_INTRO_MS)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    // 2. Fade dot away as logo expands outward from it
                    dot.animate()
                            .alpha(0f)
                            .scaleX(2.8f)
                            .scaleY(2.8f)
                            .setDuration(550L)
                            .start();

                    // 3. Bloom logo from center dot (0.02 -> 1.0) to cleanly fit screen
                    logo.setAlpha(0f);
                    logo.setScaleX(0.02f);
                    logo.setScaleY(0.02f);
                    logo.animate()
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(LOGO_EXPAND_DURATION_MS)
                            .setInterpolator(new OvershootInterpolator(0.65f))
                            .start();
                })
                .start();
    }

    /**
     * Routes to HomeFragment if the user is already logged in,
     * otherwise opens OnboardingFragment (hosted by MainActivity).
     */
    private void navigateNext() {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        boolean isLoggedIn = isUserLoggedIn();
        String destination = isLoggedIn ? DEST_HOME : DEST_ONBOARDING;

        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        intent.putExtra(EXTRA_START_DESTINATION, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private boolean isUserLoggedIn() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    @Override
    protected void onDestroy() {
        navigationHandler.removeCallbacks(navigateRunnable);
        super.onDestroy();
    }
}
