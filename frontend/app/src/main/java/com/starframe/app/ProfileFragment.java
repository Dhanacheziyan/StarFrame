package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Screen 10B: User Profile with Public/Private toggle, 1-page IMDb-style PDF
 * Cinema CV export via Android PdfDocument, Portfolio tab (auto-saved practice
 * submissions), and Verified Credits tab (Accept/Reject pending tags).
 */
public class ProfileFragment extends Fragment {

    public static final String KEY_PROFILE_PUBLIC = "profile_is_public";
    public static final String KEY_VERIFIED_CREDIT_COUNT = "verified_credit_count";

    private static class CreditTag {
        final String project;
        final String role;
        final String year;
        boolean verified;
        boolean rejected;

        CreditTag(String project, String role, String year, boolean verified) {
            this.project = project;
            this.role = role;
            this.year = year;
            this.verified = verified;
        }
    }

    private final List<CreditTag> creditTags = new ArrayList<>();
    private TextView tabPortfolio;
    private TextView tabVerifiedCredits;
    private LinearLayout containerContent;

    private String userName;
    private String userEmail;
    private String userRole;
    private String userTrack;
    private String userCity;

    public ProfileFragment() {
        // Required empty public constructor
    }

    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);

        userName = prefs.getString(CreateAccountFragment.KEY_USER_NAME, getString(R.string.home_default_name));
        userEmail = prefs.getString(LoginFragment.KEY_USER_EMAIL, "creator@starframe.app");
        userRole = prefs.getString(PreferencesFragment.KEY_USER_ROLE, PreferencesFragment.ROLE_CREATOR);
        userTrack = prefs.getString(PreferencesFragment.KEY_PRIMARY_TRACK, PreferencesFragment.TRACK_DIRECTION);
        userCity = prefs.getString(PreferencesFragment.KEY_USER_CITY, "Chennai");

        TextView tvAvatar = view.findViewById(R.id.tvProfileAvatar);
        TextView tvName = view.findViewById(R.id.tvProfileName);
        TextView tvSpec = view.findViewById(R.id.tvProfileSpecialization);
        TextView tvVisibility = view.findViewById(R.id.tvVisibilityLabel);
        SwitchCompat switchVisibility = view.findViewById(R.id.switchProfileVisibility);
        Button btnExportPdf = view.findViewById(R.id.btnExportCvPdf);

        tabPortfolio = view.findViewById(R.id.tabPortfolio);
        tabVerifiedCredits = view.findViewById(R.id.tabVerifiedCredits);
        containerContent = view.findViewById(R.id.containerProfileTabContent);

        tvAvatar.setText(extractInitials(userName));
        tvName.setText(userName);
        tvSpec.setText(userRole + " · " + userTrack + " · " + userCity);

        boolean isPublic = prefs.getBoolean(KEY_PROFILE_PUBLIC, true);
        switchVisibility.setChecked(isPublic);
        tvVisibility.setText(isPublic ? R.string.profile_public : R.string.profile_private);
        switchVisibility.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean(KEY_PROFILE_PUBLIC, checked).apply();
            tvVisibility.setText(checked ? R.string.profile_public : R.string.profile_private);
        });

        view.findViewById(R.id.btnProfileBack).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(HomeFragment.newInstance());
            }
        });
        view.findViewById(R.id.btnProfileLogout).setOnClickListener(v -> {
            prefs.edit().putBoolean(SplashActivity.KEY_IS_LOGGED_IN, false).apply();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(LoginFragment.newInstance());
            }
        });

        btnExportPdf.setOnClickListener(v -> exportCinemaCvPdf());

        seedCreditTagsIfEmpty();
        tabPortfolio.setOnClickListener(v -> showPortfolioTab());
        tabVerifiedCredits.setOnClickListener(v -> showVerifiedCreditsTab());

        showPortfolioTab();
    }

    private void seedCreditTagsIfEmpty() {
        if (!creditTags.isEmpty()) {
            return;
        }
        creditTags.add(new CreditTag("Midnight Express (Short)", "Assistant Director", "2026", true));
        creditTags.add(new CreditTag("Platform 4 (Music Video)", "Camera Operator", "2026", false));
    }

    private void showPortfolioTab() {
        tabPortfolio.setBackgroundResource(R.drawable.bg_chip_blush_active);
        tabPortfolio.setTextColor(Color.parseColor("#DC2626"));
        tabVerifiedCredits.setBackgroundResource(R.drawable.bg_chip_white_inactive);
        tabVerifiedCredits.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        containerContent.removeAllViews();

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(UploadWorkFragment.KEY_MY_TALENTS_UPLOADS, "[]");

        try {
            JSONArray array = new JSONArray(raw);
            if (array.length() == 0) {
                TextView empty = new TextView(requireContext());
                empty.setText("No uploads yet. Tap + Upload Work in My Talents to build your portfolio.");
                empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
                empty.setGravity(Gravity.CENTER);
                empty.setPadding(dp(12), dp(24), dp(12), dp(24));
                containerContent.addView(empty);
                return;
            }

            for (int i = array.length() - 1; i >= 0; i--) {
                JSONObject item = array.getJSONObject(i);
                LinearLayout card = createLightCard();

                TextView tvTrack = new TextView(requireContext());
                tvTrack.setText(item.optString("category", "WORK") + " · Shared with Followers");
                tvTrack.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
                tvTrack.setTextSize(11.5f);
                tvTrack.setTypeface(null, android.graphics.Typeface.BOLD);

                TextView tvSummary = new TextView(requireContext());
                tvSummary.setText(item.optString("title", item.optString("summary", "")));
                tvSummary.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
                tvSummary.setTextSize(14f);
                tvSummary.setTypeface(null, android.graphics.Typeface.BOLD);
                tvSummary.setPadding(0, dp(4), 0, 0);

                card.addView(tvTrack);
                card.addView(tvSummary);
                containerContent.addView(card);
            }
        } catch (JSONException ignored) {
            // Keep UI stable if stored JSON is invalid
        }
    }

    private void showVerifiedCreditsTab() {
        tabPortfolio.setBackgroundResource(R.drawable.bg_chip_white_inactive);
        tabPortfolio.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        tabVerifiedCredits.setBackgroundResource(R.drawable.bg_chip_blush_active);
        tabVerifiedCredits.setTextColor(Color.parseColor("#DC2626"));
        containerContent.removeAllViews();

        int verifiedCount = 0;
        for (CreditTag tag : creditTags) {
            if (tag.rejected) {
                continue;
            }
            if (tag.verified) {
                verifiedCount++;
            }

            LinearLayout card = createLightCard();

            TextView tvProject = new TextView(requireContext());
            tvProject.setText(tag.project);
            tvProject.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
            tvProject.setTextSize(15f);
            tvProject.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvRole = new TextView(requireContext());
            tvRole.setText(tag.role + " · " + tag.year);
            tvRole.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            tvRole.setTextSize(13f);
            tvRole.setPadding(0, dp(4), 0, 0);

            card.addView(tvProject);
            card.addView(tvRole);

            if (tag.verified) {
                TextView badge = new TextView(requireContext());
                badge.setText(R.string.profile_verified_badge);
                badge.setTextColor(Color.parseColor("#16A34A"));
                badge.setTextSize(12.5f);
                badge.setTypeface(null, android.graphics.Typeface.BOLD);
                badge.setPadding(0, dp(10), 0, 0);
                card.addView(badge);
            } else {
                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rp.topMargin = dp(12);
                row.setLayoutParams(rp);

                TextView btnAccept = new TextView(requireContext());
                btnAccept.setText(R.string.profile_accept);
                btnAccept.setGravity(Gravity.CENTER);
                btnAccept.setTextColor(Color.WHITE);
                btnAccept.setBackgroundResource(R.drawable.bg_button_royal_blue);
                LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, dp(38), 1f);
                btnAccept.setLayoutParams(ap);
                btnAccept.setOnClickListener(v -> {
                    tag.verified = true;
                    showVerifiedCreditsTab();
                });

                TextView btnReject = new TextView(requireContext());
                btnReject.setText(R.string.profile_reject);
                btnReject.setGravity(Gravity.CENTER);
                btnReject.setTextColor(Color.parseColor("#DC2626"));
                btnReject.setBackgroundResource(R.drawable.bg_chip_blush_active);
                LinearLayout.LayoutParams rejP = new LinearLayout.LayoutParams(0, dp(38), 1f);
                rejP.leftMargin = dp(10);
                btnReject.setLayoutParams(rejP);
                btnReject.setOnClickListener(v -> {
                    tag.rejected = true;
                    showVerifiedCreditsTab();
                });

                row.addView(btnAccept);
                row.addView(btnReject);
                card.addView(row);
            }

            containerContent.addView(card);
        }

        requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_VERIFIED_CREDIT_COUNT, verifiedCount)
                .apply();
    }

    private LinearLayout createLightCard() {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_card);
        card.setElevation(dp(2));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        return card;
    }

    /**
     * Generates a clean 1-page IMDb-style Cinema CV using Android's PdfDocument API.
     */
    private void exportCinemaCvPdf() {
        PdfDocument pdf = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();
        PdfDocument.Page page = pdf.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        Paint headerBg = new Paint();
        headerBg.setColor(Color.parseColor("#0A0D18"));
        canvas.drawRect(0, 0, 595, 130, headerBg);

        Paint titlePaint = new Paint();
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(26f);
        titlePaint.setFakeBoldText(true);
        canvas.drawText(userName, 40, 58, titlePaint);

        Paint goldPaint = new Paint();
        goldPaint.setColor(Color.parseColor("#F59E0B"));
        goldPaint.setTextSize(13f);
        canvas.drawText(userRole + "  |  " + userTrack + "  |  " + userCity, 40, 84, goldPaint);

        Paint contactPaint = new Paint();
        contactPaint.setColor(Color.parseColor("#CBD5E1"));
        contactPaint.setTextSize(11f);
        canvas.drawText("Email: " + userEmail + "   ·   Generated via StarFrame", 40, 108, contactPaint);

        Paint sectionPaint = new Paint();
        sectionPaint.setColor(Color.parseColor("#111827"));
        sectionPaint.setTextSize(15f);
        sectionPaint.setFakeBoldText(true);

        Paint bodyPaint = new Paint();
        bodyPaint.setColor(Color.parseColor("#374151"));
        bodyPaint.setTextSize(12f);

        int y = 175;
        canvas.drawText("VERIFIED CREDITS", 40, y, sectionPaint);
        y += 24;
        for (CreditTag tag : creditTags) {
            if (tag.verified && !tag.rejected) {
                canvas.drawText("✔  " + tag.project + " — " + tag.role + " (" + tag.year + ")", 40, y, bodyPaint);
                y += 20;
            }
        }

        y += 20;
        canvas.drawText("PORTFOLIO & PRACTICAL WORKS", 40, y, sectionPaint);
        y += 24;
        String raw = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PracticeSubmissionFragment.KEY_PORTFOLIO_ITEMS, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            if (array.length() == 0) {
                canvas.drawText("•  No practice submissions added yet.", 40, y, bodyPaint);
            } else {
                for (int i = 0; i < array.length() && y < 780; i++) {
                    JSONObject obj = array.getJSONObject(i);
                    String line = "•  [" + obj.optString("track") + "] "
                            + obj.optString("summary")
                            + " (CineAI: " + obj.optInt("score") + "/100)";
                    canvas.drawText(line, 40, y, bodyPaint);
                    y += 20;
                }
            }
        } catch (JSONException ignored) {
            canvas.drawText("•  Portfolio data unavailable.", 40, y, bodyPaint);
        }

        pdf.finishPage(page);

        File dir = requireContext().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (dir == null) {
            dir = requireContext().getFilesDir();
        }
        String fileName = "StarFrame_Cinema_CV.pdf";
        File file = new File(dir, fileName);

        try (FileOutputStream fos = new FileOutputStream(file)) {
            pdf.writeTo(fos);
            Toast.makeText(
                    requireContext(),
                    "Cinema CV saved: " + file.getAbsolutePath(),
                    Toast.LENGTH_LONG
            ).show();
        } catch (IOException e) {
            Toast.makeText(requireContext(), "Failed to export PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        } finally {
            pdf.close();
        }
    }

    private LinearLayout createNeonCard() {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_onboarding_neon_card);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        return card;
    }

    private String extractInitials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "SF";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
