package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen 11B: Admin Dashboard accessible strictly via Admin role login.
 * Shows platform analytics cards (Total Users, Portfolios, Active Casting Calls),
 * interactive moderation queue (review/remove flagged uploads, verify/suspend accounts),
 * and a Logout button.
 */
public class AdminDashboardFragment extends Fragment {

    private static class ModerationItem {
        final String title;
        final String subtitle;
        final String primaryLabel;
        final String secondaryLabel;
        String statusLabel;

        ModerationItem(String title, String subtitle, String primaryLabel, String secondaryLabel) {
            this.title = title;
            this.subtitle = subtitle;
            this.primaryLabel = primaryLabel;
            this.secondaryLabel = secondaryLabel;
            this.statusLabel = null;
        }
    }

    private final List<ModerationItem> queue = new ArrayList<>();
    private LinearLayout containerModerationList;

    public AdminDashboardFragment() {
        // Required empty public constructor
    }

    public static AdminDashboardFragment newInstance() {
        return new AdminDashboardFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        boolean isAdmin = prefs.getBoolean(LoginFragment.KEY_IS_ADMIN, false);
        if (!isAdmin) {
            Toast.makeText(requireContext(), R.string.admin_unauthorized, Toast.LENGTH_SHORT).show();
            redirectToLogin();
            return;
        }

        TextView tvPortfolios = view.findViewById(R.id.tvStatPortfolios);
        int localPortfolios = getLocalPortfolioCount(prefs);
        tvPortfolios.setText(String.valueOf(312 + localPortfolios));

        TextView btnLogout = view.findViewById(R.id.btnAdminLogout);
        btnLogout.setOnClickListener(v -> logout());

        containerModerationList = view.findViewById(R.id.containerModerationList);
        seedModerationQueueIfEmpty();
        renderModerationQueue();
    }

    private void seedModerationQueueIfEmpty() {
        if (!queue.isEmpty()) {
            return;
        }
        queue.add(new ModerationItem(
                "Flagged Upload: \"Night Chase Cut\"",
                "Reported for potential third-party audio watermark",
                "Approve",
                "Remove"
        ));
        queue.add(new ModerationItem(
                "Account Review: Vikram R. (Recruiter)",
                "Verification request for Indie Studio casting badge",
                "Verify",
                "Suspend"
        ));
        queue.add(new ModerationItem(
                "Flagged Upload: \"Street Frame Reel\"",
                "Duplicate submission flagged by automated check",
                "Approve",
                "Remove"
        ));
    }

    private void renderModerationQueue() {
        containerModerationList.removeAllViews();

        for (ModerationItem item : queue) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_onboarding_neon_card);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(12);
            card.setLayoutParams(lp);

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(item.title);
            tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
            tvTitle.setTextSize(14.5f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvSub = new TextView(requireContext());
            tvSub.setText(item.subtitle);
            tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_gray));
            tvSub.setTextSize(12.5f);
            tvSub.setPadding(0, dp(4), 0, 0);

            card.addView(tvTitle);
            card.addView(tvSub);

            if (item.statusLabel != null) {
                TextView tvStatus = new TextView(requireContext());
                tvStatus.setText(item.statusLabel);
                boolean positive = item.statusLabel.startsWith("Approved") || item.statusLabel.startsWith("Verified");
                tvStatus.setTextColor(ContextCompat.getColor(
                        requireContext(),
                        positive ? R.color.sf_verified_green : R.color.sf_reject_red
                ));
                tvStatus.setTextSize(12.5f);
                tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
                tvStatus.setPadding(0, dp(10), 0, 0);
                card.addView(tvStatus);
            } else {
                LinearLayout btnRow = new LinearLayout(requireContext());
                btnRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rp.topMargin = dp(12);
                btnRow.setLayoutParams(rp);

                TextView btnPrimary = new TextView(requireContext());
                btnPrimary.setText(item.primaryLabel);
                btnPrimary.setGravity(Gravity.CENTER);
                btnPrimary.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
                btnPrimary.setBackgroundResource(R.drawable.bg_button_royal_blue);
                LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, dp(38), 1f);
                btnPrimary.setLayoutParams(p1);
                btnPrimary.setOnClickListener(v -> {
                    item.statusLabel = item.primaryLabel.equals("Verify") ? "Verified ✔" : "Approved ✔";
                    Toast.makeText(requireContext(), item.statusLabel, Toast.LENGTH_SHORT).show();
                    renderModerationQueue();
                });

                TextView btnSecondary = new TextView(requireContext());
                btnSecondary.setText(item.secondaryLabel);
                btnSecondary.setGravity(Gravity.CENTER);
                btnSecondary.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_reject_red));
                btnSecondary.setBackgroundResource(R.drawable.bg_dark_input);
                LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, dp(38), 1f);
                p2.leftMargin = dp(10);
                btnSecondary.setLayoutParams(p2);
                btnSecondary.setOnClickListener(v -> {
                    item.statusLabel = item.secondaryLabel.equals("Suspend") ? "Suspended" : "Removed";
                    Toast.makeText(requireContext(), item.statusLabel, Toast.LENGTH_SHORT).show();
                    renderModerationQueue();
                });

                btnRow.addView(btnPrimary);
                btnRow.addView(btnSecondary);
                card.addView(btnRow);
            }

            containerModerationList.addView(card);
        }
    }

    private void logout() {
        requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(SplashActivity.KEY_IS_LOGGED_IN, false)
                .putBoolean(LoginFragment.KEY_IS_ADMIN, false)
                .apply();
        redirectToLogin();
    }

    private void redirectToLogin() {
        if (!isAdded()) {
            return;
        }
        FragmentManager fm = requireActivity().getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, LoginFragment.newInstance())
                .commit();
    }

    private int getLocalPortfolioCount(SharedPreferences prefs) {
        try {
            return new JSONArray(prefs.getString(PracticeSubmissionFragment.KEY_PORTFOLIO_ITEMS, "[]")).length();
        } catch (JSONException e) {
            return 0;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
