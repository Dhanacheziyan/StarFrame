package com.starframe.app;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

/**
 * Screen 2: Dark neon onboarding screen for StarFrame.
 * Features an auto-sliding 3-image ViewPager2 carousel synced with the 3-dot
 * page indicator, a neon-bordered StarFrame info card, and a royal blue
 * "Get Started ->" button that navigates to PreferencesFragment.
 */
public class OnboardingFragment extends Fragment {

    private static final long AUTO_SLIDE_DELAY_MS = 3000L;

    private final int[] slideImages = {
            R.drawable.onboard1,
            R.drawable.onboard2,
            R.drawable.onboard3,
            R.drawable.onboard4
    };

    private ViewPager2 viewPager;
    private View[] indicatorDots;

    private final Handler slideHandler = new Handler(Looper.getMainLooper());
    private final Runnable autoSlideRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || viewPager == null || slideImages.length == 0) {
                return;
            }
            int next = (viewPager.getCurrentItem() + 1) % slideImages.length;
            viewPager.setCurrentItem(next, true);
            slideHandler.postDelayed(this, AUTO_SLIDE_DELAY_MS);
        }
    };

    private final ViewPager2.OnPageChangeCallback pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            super.onPageSelected(position);
            updateIndicatorDots(position);
            // Reset timer so manual swipe feels smooth
            slideHandler.removeCallbacks(autoSlideRunnable);
            slideHandler.postDelayed(autoSlideRunnable, AUTO_SLIDE_DELAY_MS);
        }
    };

    public OnboardingFragment() {
        // Required empty public constructor
    }

    public static OnboardingFragment newInstance() {
        return new OnboardingFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_onboarding, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewPager = view.findViewById(R.id.vpOnboardingSlides);
        indicatorDots = new View[]{
                view.findViewById(R.id.dotOne),
                view.findViewById(R.id.dotTwo),
                view.findViewById(R.id.dotThree),
                view.findViewById(R.id.dotFour)
        };

        OnboardingSliderAdapter adapter = new OnboardingSliderAdapter(slideImages);
        viewPager.setAdapter(adapter);
        viewPager.registerOnPageChangeCallback(pageChangeCallback);

        updateIndicatorDots(0);

        Button btnGetStarted = view.findViewById(R.id.btnGetStarted);
        btnGetStarted.setOnClickListener(v -> navigateToPreferences());
    }

    private void updateIndicatorDots(int activeIndex) {
        if (indicatorDots == null || !isAdded()) {
            return;
        }
        int activeWidth = dp(24);
        int inactiveWidth = dp(6);
        int height = dp(6);

        for (int i = 0; i < indicatorDots.length; i++) {
            View dot = indicatorDots[i];
            boolean isActive = (i == activeIndex);
            dot.setBackgroundResource(isActive
                    ? R.drawable.dot_indicator_active
                    : R.drawable.dot_indicator_inactive);

            ViewGroup.LayoutParams lp = dot.getLayoutParams();
            lp.width = isActive ? activeWidth : inactiveWidth;
            lp.height = height;
            dot.setLayoutParams(lp);
        }
    }

    private void navigateToPreferences() {
        if (!isAdded()) {
            return;
        }

        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(
                        android.R.anim.fade_in,
                        android.R.anim.fade_out,
                        android.R.anim.fade_in,
                        android.R.anim.fade_out
                )
                .replace(R.id.fragmentContainer, LoginFragment.newInstance())
                .addToBackStack("onboarding")
                .commit();
    }

    @Override
    public void onResume() {
        super.onResume();
        slideHandler.removeCallbacks(autoSlideRunnable);
        slideHandler.postDelayed(autoSlideRunnable, AUTO_SLIDE_DELAY_MS);
    }

    @Override
    public void onPause() {
        slideHandler.removeCallbacks(autoSlideRunnable);
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        slideHandler.removeCallbacks(autoSlideRunnable);
        if (viewPager != null) {
            viewPager.unregisterOnPageChangeCallback(pageChangeCallback);
            viewPager = null;
        }
        super.onDestroyView();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
