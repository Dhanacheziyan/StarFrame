package com.starframe.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.firebase.messaging.FirebaseMessaging;
import com.razorpay.PaymentResultListener;

/**
 * Host activity for StarFrame fragments with the floating dark pill bottom
 * navigation bar and floating red CineAI quick button on main app screens.
 */
public class MainActivity extends AppCompatActivity implements PaymentResultListener {

    private View layoutBottomNav;
    private ImageButton fabCineAi;
    private ImageButton navHome;
    private ImageButton navTalents;
    private ImageButton navLearn;
    private ImageButton navPeople;
    private ImageButton navSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyEdgeToEdge(getWindow(), false);
        setContentView(R.layout.activity_main);

        layoutBottomNav = findViewById(R.id.layoutFloatingBottomNav);
        fabCineAi = findViewById(R.id.fabCineAi);
        navHome = findViewById(R.id.navHome);
        navTalents = findViewById(R.id.navTalents);
        navLearn = findViewById(R.id.navLearn);
        navPeople = findViewById(R.id.navPeople);
        navSettings = findViewById(R.id.navSettings);

        // Keep floating bottom nav safely above gesture/3-button bar while screens fill edge-to-edge
        int baseBottomMargin = Math.round(14 * getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(layoutBottomNav, (v, insets) -> {
            Insets navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            lp.bottomMargin = baseBottomMargin + navBars.bottom;
            v.setLayoutParams(lp);
            return insets;
        });

        setupNavigationListeners();

        getSupportFragmentManager().registerFragmentLifecycleCallbacks(
                new FragmentManager.FragmentLifecycleCallbacks() {
                    @Override
                    public void onFragmentViewCreated(FragmentManager fm, Fragment f, View v, Bundle savedInstanceState) {
                        applyFragmentTopInset(f, v);
                    }

                    @Override
                    public void onFragmentStarted(FragmentManager fm, Fragment f) {
                        updateChromeForFragment(f);
                    }

                    @Override
                    public void onFragmentResumed(FragmentManager fm, Fragment f) {
                        updateChromeForFragment(f);
                    }
                },
                false
        );

        if (savedInstanceState == null) {
            String startDest = getIntent().getStringExtra(SplashActivity.EXTRA_START_DESTINATION);
            String notifType = getIntent().getStringExtra(StarFrameMessagingService.EXTRA_NOTIFICATION_TYPE);
            Fragment initialFragment = resolveInitialFragment(startDest, notifType);

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, initialFragment)
                    .commit();
        }

        requestNotificationPermissionIfNeeded();
        syncFcmTokenSafely();
    }

    private void syncFcmTokenSafely() {
        try {
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token -> {
                if (token != null && !token.trim().isEmpty()) {
                    getSharedPreferences(SplashActivity.PREFS_NAME, MODE_PRIVATE)
                            .edit()
                            .putString(StarFrameMessagingService.KEY_FCM_TOKEN, token)
                            .apply();
                    StarFrameMessagingService.syncTokenToServer(this, token);
                }
            });
        } catch (Exception ignored) {
            // Firebase unavailable on emulators without Play Services
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String notifType = intent.getStringExtra(StarFrameMessagingService.EXTRA_NOTIFICATION_TYPE);
        if (notifType != null) {
            switchRootTab(resolveFragmentForNotification(notifType));
        }
    }

    private Fragment resolveInitialFragment(String startDest, String notifType) {
        if (notifType != null) {
            return resolveFragmentForNotification(notifType);
        }
        return SplashActivity.DEST_HOME.equals(startDest)
                ? HomeFragment.newInstance()
                : OnboardingFragment.newInstance();
    }

    private Fragment resolveFragmentForNotification(String notifType) {
        if ("message".equals(notifType)) {
            return ChatFragment.newInstance();
        } else if ("credit".equals(notifType)) {
            return ProfileFragment.newInstance();
        } else if ("appointment".equals(notifType)) {
            return FindProfessionalsFragment.newInstance();
        }
        return AuditionsFragment.newInstance();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        1001
                );
            }
        }
    }

    /**
     * Makes any Activity or Dialog window stretch truly edge-to-edge across all
     * screen sizes, notches/punch-holes, gesture bars, and 3-button nav bars.
     */
    public static void applyEdgeToEdge(Window window, boolean hideSystemBars) {
        if (window == null) return;
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(false);
            controller.setAppearanceLightNavigationBars(false);
            if (hideSystemBars) {
                controller.setSystemBarsBehavior(
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsetsCompat.Type.systemBars());
            }
        }
    }

    private void applyFragmentTopInset(Fragment f, View root) {
        if (root == null) return;
        // Find the top header container so colored headers stay full edge-to-edge while text sits safely below the status bar / notch
        View target = root;
        if (root instanceof android.widget.ScrollView && ((ViewGroup) root).getChildCount() > 0) {
            View child = ((ViewGroup) root).getChildAt(0);
            if (child instanceof ViewGroup && ((ViewGroup) child).getChildCount() > 0) {
                target = ((ViewGroup) child).getChildAt(0);
            }
        } else if (root instanceof android.widget.FrameLayout && ((ViewGroup) root).getChildCount() > 0) {
            View child = ((ViewGroup) root).getChildAt(0);
            if (child instanceof android.widget.LinearLayout && ((ViewGroup) child).getChildCount() > 0) {
                target = ((ViewGroup) child).getChildAt(0);
            }
        } else if (root instanceof ViewGroup && ((ViewGroup) root).getChildCount() > 0) {
            target = ((ViewGroup) root).getChildAt(0);
        }

        // Auth/onboarding screens don't use a full-bleed blue header, pad root safely instead
        if (f instanceof OnboardingFragment
                || f instanceof LoginFragment
                || f instanceof CreateAccountFragment
                || f instanceof ForgotPasswordFragment
                || f instanceof VerifyEmailFragment
                || f instanceof PreferencesFragment) {
            target = root;
        }

        final View insetTarget = target;
        final int origPaddingTop = insetTarget.getPaddingTop();
        final int origPaddingLeft = insetTarget.getPaddingLeft();
        final int origPaddingRight = insetTarget.getPaddingRight();
        final int origPaddingBottom = insetTarget.getPaddingBottom();
        final ViewGroup.LayoutParams origLp = insetTarget.getLayoutParams();
        final int origHeight = (origLp != null && origLp.height > 0) ? origLp.height : -1;

        final int[] lastTop = {-1};
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets topBars = insets.getInsets(
                    WindowInsetsCompat.Type.statusBars() | WindowInsetsCompat.Type.displayCutout());
            int top = topBars.top;
            if (top != lastTop[0]) {
                lastTop[0] = top;
                insetTarget.setPadding(origPaddingLeft, origPaddingTop + top, origPaddingRight, origPaddingBottom);
                if (origHeight > 0) {
                    ViewGroup.LayoutParams lp = insetTarget.getLayoutParams();
                    if (lp != null) {
                        lp.height = origHeight + top;
                        insetTarget.setLayoutParams(lp);
                    }
                }
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    private void setupNavigationListeners() {
        navHome.setOnClickListener(v -> switchRootTab(HomeFragment.newInstance()));
        navTalents.setOnClickListener(v -> switchRootTab(MyTalentsFragment.newInstance()));
        navLearn.setOnClickListener(v -> switchRootTab(LearnFragment.newInstance()));
        navPeople.setOnClickListener(v -> switchRootTab(FindProfessionalsFragment.newInstance()));
        navSettings.setOnClickListener(v -> switchRootTab(ProfileSettingsFragment.newInstance()));
        fabCineAi.setOnClickListener(v ->
                getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(
                                android.R.anim.fade_in,
                                android.R.anim.fade_out,
                                android.R.anim.fade_in,
                                android.R.anim.fade_out
                        )
                        .replace(R.id.fragmentContainer, CineAiFragment.newInstance())
                        .addToBackStack("cineai")
                        .commit()
        );
    }

    public void switchRootTab(Fragment fragment) {
        updateChromeForFragment(fragment);
        FragmentManager fm = getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void updateChromeForFragment(Fragment f) {
        // Strict whitelist: Bottom Navigation Bar & CineAI button appear ONLY when logged in
        // and inside main app screens (NEVER on Onboarding, Login, Create Account, Forgot Password, etc.).
        boolean isLoggedIn = getSharedPreferences(SplashActivity.PREFS_NAME, MODE_PRIVATE)
                .getBoolean(SplashActivity.KEY_IS_LOGGED_IN, false);

        boolean isMainTab = (f instanceof HomeFragment)
                || (f instanceof MyTalentsFragment)
                || (f instanceof LearnFragment)
                || (f instanceof FindProfessionalsFragment)
                || (f instanceof AuditionsFragment)
                || (f instanceof UserProfileFragment);

        boolean showChrome = isLoggedIn && isMainTab;
        int vis = showChrome ? View.VISIBLE : View.GONE;
        layoutBottomNav.setVisibility(vis);
        fabCineAi.setVisibility(vis);

        if (!showChrome) {
            return;
        }

        int active = Color.parseColor("#FFFFFF");
        int inactive = Color.parseColor("#7C88A6");

        navHome.setColorFilter(f instanceof HomeFragment ? active : inactive);
        navTalents.setColorFilter(f instanceof MyTalentsFragment ? active : inactive);
        navLearn.setColorFilter(f instanceof LearnFragment || f instanceof PracticeSubmissionFragment ? active : inactive);
        navPeople.setColorFilter(f instanceof FindProfessionalsFragment ? active : inactive);
        navSettings.setColorFilter(f instanceof ProfileFragment ? active : inactive);
    }

    @Override
    public void onPaymentSuccess(String razorpayPaymentId) {
        android.content.SharedPreferences prefs =
                getSharedPreferences(SplashActivity.PREFS_NAME, MODE_PRIVATE);
        String planName = prefs.getString(RazorpayPaymentHelper.KEY_PENDING_PLAN_NAME, "Pro Filmmaker");
        int planLimit = prefs.getInt(RazorpayPaymentHelper.KEY_PENDING_PLAN_LIMIT, SubscriptionFragment.FREE_UPLOAD_LIMIT);

        prefs.edit()
                .putString(SubscriptionFragment.KEY_PLAN_NAME, planName)
                .putInt(SubscriptionFragment.KEY_UPLOAD_LIMIT, planLimit)
                .apply();

        android.widget.Toast.makeText(
                this,
                "Payment Success (" + razorpayPaymentId + ")! " + planName + " activated.",
                android.widget.Toast.LENGTH_LONG
        ).show();
    }

    @Override
    public void onPaymentError(int code, String response) {
        android.widget.Toast.makeText(
                this,
                "Payment cancelled or failed. Please try again.",
                android.widget.Toast.LENGTH_SHORT
        ).show();
    }
}
