package com.starframe.app;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONException;

/**
 * Screen 10A: Jobs & Digital Call Sheets screen.
 * - Tab 1: Casting Callboard with neon crew requirement cards & 1-Tap Apply.
 * - Tab 2: Digital Call Sheets with reporting time, scene notes & Open in Google Maps.
 */
public class JobsFragment extends Fragment {

    private TextView tabCasting;
    private TextView tabCallSheets;
    private LinearLayout containerJobsList;

    public JobsFragment() {
        // Required empty public constructor
    }

    public static JobsFragment newInstance() {
        return new JobsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_jobs, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tabCasting = view.findViewById(R.id.tabCasting);
        tabCallSheets = view.findViewById(R.id.tabCallSheets);
        containerJobsList = view.findViewById(R.id.containerJobsList);

        tabCasting.setOnClickListener(v -> showCastingCallboard());
        tabCallSheets.setOnClickListener(v -> showCallSheets());

        showCastingCallboard();
    }

    private void showCastingCallboard() {
        tabCasting.setSelected(true);
        tabCallSheets.setSelected(false);
        containerJobsList.removeAllViews();

        String city = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PreferencesFragment.KEY_USER_CITY, "Chennai");

        addCastingCard("1st Assistant Director", "Midnight Express (Indie Short)", city, "Jan 18 – Jan 22, 2027");
        addCastingCard("Gaffer / Lighting Tech", "Neon Rain (Music Video)", city, "Jan 25 – Jan 26, 2027");
        addCastingCard("Offline Editor", "Harbour Line (Feature Doc)", city, "Feb 02 – Feb 14, 2027");
    }

    private void addCastingCard(String role, String project, String city, String dates) {
        LinearLayout card = createNeonCard();

        TextView tvRole = new TextView(requireContext());
        tvRole.setText(role);
        tvRole.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
        tvRole.setTextSize(16f);
        tvRole.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvProject = new TextView(requireContext());
        tvProject.setText(project);
        tvProject.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_cyan_link));
        tvProject.setTextSize(13f);
        tvProject.setPadding(0, dp(4), 0, 0);

        TextView tvMeta = new TextView(requireContext());
        tvMeta.setText(city + " · Shoot Dates: " + dates);
        tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_gray));
        tvMeta.setTextSize(12.5f);
        tvMeta.setPadding(0, dp(6), 0, 0);

        AppCompatButton btnApply = new AppCompatButton(requireContext());
        btnApply.setText(R.string.jobs_apply_button);
        btnApply.setAllCaps(false);
        btnApply.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
        btnApply.setBackgroundResource(R.drawable.bg_button_royal_blue);
        btnApply.setStateListAnimator(null);

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        btnParams.topMargin = dp(14);
        btnApply.setLayoutParams(btnParams);

        btnApply.setOnClickListener(v -> {
            int portfolioCount = getPortfolioCount();
            int verifiedCredits = getVerifiedCreditCount();
            btnApply.setEnabled(false);
            btnApply.setAlpha(0.75f);
            btnApply.setText(R.string.jobs_applied_button);
            Toast.makeText(
                    requireContext(),
                    "Applied to " + role + " with " + verifiedCredits
                            + " verified credit(s) & " + portfolioCount + " portfolio item(s).",
                    Toast.LENGTH_LONG
            ).show();
        });

        card.addView(tvRole);
        card.addView(tvProject);
        card.addView(tvMeta);
        card.addView(btnApply);
        containerJobsList.addView(card);
    }

    private void showCallSheets() {
        tabCasting.setSelected(false);
        tabCallSheets.setSelected(true);
        containerJobsList.removeAllViews();

        addCallSheetCard(
                "Midnight Express — Day 1",
                "Jan 18, 2027",
                "05:30 AM",
                "EXT. Metro Platform 4 — Night flashback establishing & tracking shot. Bring rain cover.",
                "Chennai Central Railway Station"
        );
        addCallSheetCard(
                "Neon Rain — Unit B",
                "Jan 25, 2027",
                "07:00 PM",
                "EXT. Old Warehouse Alley — Practical neon tubes + haze machine setup ready at 6:30 PM.",
                "Besant Nagar Beach Road, Chennai"
        );
    }

    private void addCallSheetCard(String title,
                                  String date,
                                  String reportTime,
                                  String sceneNotes,
                                  String mapLocation) {
        LinearLayout card = createNeonCard();

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(title);
        tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvSchedule = new TextView(requireContext());
        tvSchedule.setText("Date: " + date + "  ·  Report: " + reportTime);
        tvSchedule.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_gold_light));
        tvSchedule.setTextSize(13f);
        tvSchedule.setPadding(0, dp(6), 0, 0);

        TextView tvNotes = new TextView(requireContext());
        tvNotes.setText("Scene Notes: " + sceneNotes);
        tvNotes.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_subtitle));
        tvNotes.setTextSize(13f);
        tvNotes.setLineSpacing(dp(3), 1f);
        tvNotes.setPadding(0, dp(8), 0, 0);

        TextView btnMaps = new TextView(requireContext());
        btnMaps.setText(R.string.jobs_open_maps);
        btnMaps.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
        btnMaps.setGravity(android.view.Gravity.CENTER);
        btnMaps.setBackgroundResource(R.drawable.bg_preference_chip);
        btnMaps.setClickable(true);
        btnMaps.setFocusable(true);

        LinearLayout.LayoutParams mapParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        mapParams.topMargin = dp(14);
        btnMaps.setLayoutParams(mapParams);

        btnMaps.setOnClickListener(v -> openInGoogleMaps(mapLocation));

        card.addView(tvTitle);
        card.addView(tvSchedule);
        card.addView(tvNotes);
        card.addView(btnMaps);
        containerJobsList.addView(card);
    }

    private void openInGoogleMaps(String query) {
        Uri geoUri = Uri.parse("geo:0,0?q=" + Uri.encode(query));
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, geoUri);
        try {
            startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.jobs_maps_error, Toast.LENGTH_SHORT).show();
        }
    }

    private LinearLayout createNeonCard() {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_onboarding_neon_card);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
        card.setLayoutParams(lp);
        return card;
    }

    private int getPortfolioCount() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            return new JSONArray(prefs.getString(PracticeSubmissionFragment.KEY_PORTFOLIO_ITEMS, "[]")).length();
        } catch (JSONException e) {
            return 0;
        }
    }

    private int getVerifiedCreditCount() {
        return requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(ProfileFragment.KEY_VERIFIED_CREDIT_COUNT, 1);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
