package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * StarFrame Home screen matching the dark cosmic Figma UI:
 * - STARFRAME header + profile shortcut
 * - Post-Production featured hero banner
 * - White "Pick up where you left off" Direction progress card
 * - Horizontal white "Follow Requests" cards with coral Accept pills
 */
public class HomeFragment extends Fragment {

    private static final long AUDITION_SLIDE_DELAY_MS = 3000L;
    private static final long HERO_SLIDE_DELAY_MS = 4000L;

    private final int[] auditionSlides = {
            R.drawable.audt1,
            R.drawable.audt2,
            R.drawable.audt3,
            R.drawable.audt4,
            R.drawable.onboard2
    };

    private ViewPager2 vpHeroFeatures;
    private LinearLayout layoutHeroDots;
    private int heroSlideCount = 4;

    private ViewPager2 vpAuditionsBanner;
    private final Handler slideHandler = new Handler(Looper.getMainLooper());
    private final Runnable heroSlideRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || vpHeroFeatures == null || heroSlideCount == 0) {
                return;
            }
            int next = (vpHeroFeatures.getCurrentItem() + 1) % heroSlideCount;
            vpHeroFeatures.setCurrentItem(next, true);
            slideHandler.postDelayed(this, HERO_SLIDE_DELAY_MS);
        }
    };
    private final ViewPager2.OnPageChangeCallback heroPageCallback = new ViewPager2.OnPageChangeCallback() {
        @Override
        public void onPageSelected(int position) {
            updateHeroDots(position);
        }
    };
    private final Runnable auditionSlideRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || vpAuditionsBanner == null || auditionSlides.length == 0) {
                return;
            }
            int next = (vpAuditionsBanner.getCurrentItem() + 1) % auditionSlides.length;
            vpAuditionsBanner.setCurrentItem(next, true);
            slideHandler.postDelayed(this, AUDITION_SLIDE_DELAY_MS);
        }
    };

    public static final String KEY_FOLLOW_REQUESTS = "pending_follow_requests_json";
    private LinearLayout containerFollowRequests;
    private final List<String> followRequests = new ArrayList<>();

    public HomeFragment() {
        // Required empty public constructor
    }

    public static HomeFragment newInstance() {
        return new HomeFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int dirProgress = prefs.getInt(LearnFragment.KEY_PROGRESS_DIRECTION, 40);
        ((ProgressBar) view.findViewById(R.id.progressHomeResume)).setProgress(dirProgress);

        view.findViewById(R.id.btnHomeNotifications).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(AuditionsFragment.newNotificationsInstance());
            }
        });

        view.findViewById(R.id.cardResumeLesson).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(LearnFragment.newInstance());
            }
        });

        setupHeroFeatureCarousel(view);

        view.findViewById(R.id.cardAuditionsBanner).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(AuditionsFragment.newInstance());
            }
        });

        // Navigate strictly when the + Post button is clicked (not the card background)
        view.findViewById(R.id.btnHomePostAudition).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.fragmentContainer, PostAuditionFragment.newInstance())
                        .addToBackStack("home")
                        .commit()
        );

        vpAuditionsBanner = view.findViewById(R.id.vpAuditionsBanner);
        vpAuditionsBanner.setAdapter(new OnboardingSliderAdapter(auditionSlides, position -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(AuditionsFragment.newInstance());
            }
        }));

        containerFollowRequests = view.findViewById(R.id.containerFollowRequests);
        renderFollowRequests();
    }

    private void setupHeroFeatureCarousel(View root) {
        vpHeroFeatures = root.findViewById(R.id.vpHeroFeatures);
        layoutHeroDots = root.findViewById(R.id.layoutHeroDots);

        List<HeroBannerAdapter.HeroSlide> slides = new ArrayList<>();
        // Temporary placeholders — swap with your custom feature showcase images anytime
        slides.add(new HeroBannerAdapter.HeroSlide(
                R.drawable.onboard1,
                "CAST & CREW",
                "Hire & Book Top Talent",
                "Search Directors, DOPs & Actors and book appointments directly."
        ));
        slides.add(new HeroBannerAdapter.HeroSlide(
                R.drawable.onboard2,
                "LIVE AUDITIONS",
                "Promote Casting Calls",
                "Broadcast auditions & notify all filmmakers in seconds."
        ));
        slides.add(new HeroBannerAdapter.HeroSlide(
                R.drawable.onboard3,
                "CINEAI",
                "Smart Film Copilot",
                "Generate scene shot-lists & get tailored crew recommendations."
        ));
        slides.add(new HeroBannerAdapter.HeroSlide(
                R.drawable.onboard4,
                "TEACH & LEARN",
                "Grow Together",
                "Share filmmaking tips, breakdowns & verified project credits."
        ));

        heroSlideCount = slides.size();
        // Pure promotional showcase banner — no navigation on tap
        vpHeroFeatures.setAdapter(new HeroBannerAdapter(slides, null));
        vpHeroFeatures.registerOnPageChangeCallback(heroPageCallback);
        updateHeroDots(0);
    }

    private void updateHeroDots(int activeIndex) {
        if (layoutHeroDots == null || !isAdded()) {
            return;
        }
        layoutHeroDots.removeAllViews();
        for (int i = 0; i < heroSlideCount; i++) {
            View dot = new View(requireContext());
            boolean active = (i == activeIndex);
            dot.setBackgroundResource(active
                    ? R.drawable.dot_indicator_active
                    : R.drawable.dot_indicator_inactive);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    dp(active ? 16 : 5), dp(5));
            if (i > 0) {
                lp.leftMargin = dp(4);
            }
            dot.setLayoutParams(lp);
            layoutHeroDots.addView(dot);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        slideHandler.removeCallbacks(heroSlideRunnable);
        slideHandler.removeCallbacks(auditionSlideRunnable);
        slideHandler.postDelayed(heroSlideRunnable, HERO_SLIDE_DELAY_MS);
        slideHandler.postDelayed(auditionSlideRunnable, AUDITION_SLIDE_DELAY_MS);
    }

    @Override
    public void onPause() {
        slideHandler.removeCallbacks(heroSlideRunnable);
        slideHandler.removeCallbacks(auditionSlideRunnable);
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        slideHandler.removeCallbacks(heroSlideRunnable);
        slideHandler.removeCallbacks(auditionSlideRunnable);
        if (vpHeroFeatures != null) {
            vpHeroFeatures.unregisterOnPageChangeCallback(heroPageCallback);
            vpHeroFeatures = null;
        }
        vpAuditionsBanner = null;
        super.onDestroyView();
    }

    public static void addPendingFollowRequest(Context context, String name) {
        SharedPreferences prefs = context.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            org.json.JSONArray arr = loadFollowRequestsArray(prefs);
            for (int i = 0; i < arr.length(); i++) {
                if (name.equalsIgnoreCase(arr.optString(i))) return;
            }
            org.json.JSONArray updated = new org.json.JSONArray();
            updated.put(name);
            for (int i = 0; i < arr.length(); i++) updated.put(arr.get(i));
            prefs.edit().putString(KEY_FOLLOW_REQUESTS, updated.toString()).apply();
        } catch (org.json.JSONException ignored) {}
    }

    public static void removePendingFollowRequest(Context context, String name) {
        SharedPreferences prefs = context.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        org.json.JSONArray arr = loadFollowRequestsArray(prefs);
        org.json.JSONArray updated = new org.json.JSONArray();
        for (int i = 0; i < arr.length(); i++) {
            String existing = arr.optString(i);
            if (!name.equalsIgnoreCase(existing)) updated.put(existing);
        }
        prefs.edit().putString(KEY_FOLLOW_REQUESTS, updated.toString()).apply();
    }

    private static org.json.JSONArray loadFollowRequestsArray(SharedPreferences prefs) {
        if (!prefs.contains(KEY_FOLLOW_REQUESTS)) {
            org.json.JSONArray defaults = new org.json.JSONArray();
            defaults.put("akash");
            defaults.put("yaswanth");
            defaults.put("santhosh");
            prefs.edit().putString(KEY_FOLLOW_REQUESTS, defaults.toString()).apply();
            return defaults;
        }
        try {
            return new org.json.JSONArray(prefs.getString(KEY_FOLLOW_REQUESTS, "[]"));
        } catch (org.json.JSONException e) {
            return new org.json.JSONArray();
        }
    }

    private void renderFollowRequests() {
        containerFollowRequests.removeAllViews();
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        followRequests.clear();
        org.json.JSONArray arr = loadFollowRequestsArray(prefs);
        for (int i = 0; i < arr.length(); i++) {
            String n = arr.optString(i);
            if (!n.isEmpty()) followRequests.add(n);
        }

        if (followRequests.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No pending follow requests.");
            empty.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            empty.setTextSize(12.5f);
            empty.setPadding(0, dp(8), 0, dp(8));
            containerFollowRequests.addView(empty);
            return;
        }

        for (String name : new ArrayList<>(followRequests)) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setBackgroundResource(R.drawable.bg_white_card);
            card.setElevation(dp(3));
            card.setPadding(dp(12), dp(10), dp(12), dp(12));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(122), ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(12);
            lp.bottomMargin = dp(4);
            card.setLayoutParams(lp);

            // Top dismiss X button
            TextView tvDismiss = new TextView(requireContext());
            tvDismiss.setText("×");
            tvDismiss.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_subtle));
            tvDismiss.setTextSize(15f);
            tvDismiss.setGravity(Gravity.END);
            tvDismiss.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            tvDismiss.setOnClickListener(v -> {
                removePendingFollowRequest(requireContext(), name);
                UserProfileFragment.setFollowStatus(requireContext(), name, UserProfileFragment.FOLLOW_NONE);
                renderFollowRequests();
            });

            // Circular profile avatar (always visible whether followed or not; tap to inspect profile)
            TextView avatar = new TextView(requireContext());
            avatar.setText(name.substring(0, Math.min(2, name.length())).toUpperCase());
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(14f);
            avatar.setTypeface(null, Typeface.BOLD);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackgroundResource(R.drawable.bg_purple_glow_badge);
            LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(50), dp(50));
            avatar.setLayoutParams(avLp);
            // TODO: Load real user avatar URL via Glide/Picasso once Django /api/profile/ is live.

            View.OnClickListener openRequester = v ->
                    requireActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                    android.R.anim.fade_in, android.R.anim.fade_out)
                            .replace(
                                    R.id.fragmentContainer,
                                    UserProfileFragment.newInstance(
                                            name,
                                            "StarFrame Creator",
                                            "Chennai",
                                            "Sent you a follow request on StarFrame.",
                                            false,
                                            120,
                                            240
                                    )
                            )
                            .addToBackStack("home")
                            .commit();
            avatar.setOnClickListener(openRequester);

            TextView tvName = new TextView(requireContext());
            tvName.setText(name);
            tvName.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
            tvName.setTextSize(12.5f);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setGravity(Gravity.CENTER);
            tvName.setSingleLine(true);
            tvName.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nameLp.topMargin = dp(6);
            nameLp.bottomMargin = dp(8);
            tvName.setLayoutParams(nameLp);
            tvName.setOnClickListener(openRequester);

            TextView btnAccept = new TextView(requireContext());
            btnAccept.setText("Accept");
            btnAccept.setTextColor(Color.WHITE);
            btnAccept.setTextSize(12f);
            btnAccept.setTypeface(null, Typeface.BOLD);
            btnAccept.setGravity(Gravity.CENTER);
            btnAccept.setBackgroundResource(R.drawable.bg_accept_coral);
            LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
            btnAccept.setLayoutParams(abLp);
            btnAccept.setOnClickListener(v -> {
                removePendingFollowRequest(requireContext(), name);
                UserProfileFragment.setFollowStatus(requireContext(), name, UserProfileFragment.FOLLOW_FOLLOWING);
                // TODO: POST /api/users/{id}/accept-follow/ to send real push notification to the requester's device.
                Toast.makeText(
                        requireContext(),
                        "Accepted " + name + "! Notification sent to " + name + ".",
                        Toast.LENGTH_LONG
                ).show();
                renderFollowRequests();
            });

            card.addView(tvDismiss);
            card.addView(avatar);
            card.addView(tvName);
            card.addView(btnAccept);
            containerFollowRequests.addView(card);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
