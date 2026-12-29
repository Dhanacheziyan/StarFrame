package com.starframe.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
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

import org.json.JSONArray;
import org.json.JSONException;

import java.util.Arrays;
import java.util.List;

/**
 * StarFrame Subscription Plans screen.
 * Free plan includes up to 50 uploads in My Talents; 50+ requires upgrading to a paid tier.
 */
public class SubscriptionFragment extends Fragment {

    public static final String KEY_PLAN_NAME = "subscription_plan_name";
    public static final String KEY_UPLOAD_LIMIT = "subscription_upload_limit";
    public static final int FREE_UPLOAD_LIMIT = 50;
    public static final int UNLIMITED = -1;

    private static class Plan {
        final String name;
        final String priceLabel;
        final int amountInr;
        final int uploadLimit; // -1 = unlimited
        final String badge;
        final String features;
        final boolean highlight;

        Plan(String name, String priceLabel, int amountInr, int uploadLimit, String badge, String features, boolean highlight) {
            this.name = name;
            this.priceLabel = priceLabel;
            this.amountInr = amountInr;
            this.uploadLimit = uploadLimit;
            this.badge = badge;
            this.features = features;
            this.highlight = highlight;
        }
    }

    private final List<Plan> plans = Arrays.asList(
            new Plan("Free Creator", "₹0 / month", 0, 50, "FREE",
                    "• Up to 50 uploads in My Talents\n• Free StarFrame Studio Editor\n• Live Auditions & Crew Search", false),
            new Plan("Starter", "₹149 / month", 149, 150, "50+ UPLOADS",
                    "• Up to 150 videos & portfolio works\n• Priority audition notifications\n• Shareable creator web profile", false),
            new Plan("Pro Filmmaker", "₹299 / month", 299, 500, "MOST POPULAR",
                    "• Up to 500 videos & portfolio works\n• Verified Creator badge eligibility\n• Higher visibility in Find Professionals", true),
            new Plan("Studio", "₹599 / month", 599, 1500, "TEAMS",
                    "• Up to 1,500 videos & works\n• Crew booking boost & call sheets\n• Priority support via email", false),
            new Plan("Production House", "₹1,299 / month", 1299, UNLIMITED, "UNLIMITED",
                    "• Unlimited videos & portfolio uploads\n• Featured audition promotions\n• Dedicated account assistance", false)
    );

    public static final String MERCHANT_UPI_ID = "asskrvsdhana1215@oksbi";
    public static final String MERCHANT_NAME = "StarFrame";

    private LinearLayout containerPlans;
    private TextView tvCurrentUsage;
    private Plan pendingUpiPlan;

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> upiPaymentLauncher =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (!isAdded() || pendingUpiPlan == null) return;
                        Plan plan = pendingUpiPlan;
                        pendingUpiPlan = null;

                        String response = "";
                        if (result.getData() != null && result.getData().getStringExtra("response") != null) {
                            response = result.getData().getStringExtra("response");
                        }
                        String lower = response.toLowerCase(java.util.Locale.US);
                        if (lower.contains("status=success")) {
                            activatePlan(plan);
                        } else if (lower.contains("status=submitted")) {
                            Toast.makeText(
                                    requireContext(),
                                    "Payment pending confirmation for " + plan.name + ". Plan will activate once confirmed.",
                                    Toast.LENGTH_LONG
                            ).show();
                        } else {
                            Toast.makeText(
                                    requireContext(),
                                    "Payment cancelled or failed. Your current plan was not changed.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );

    public SubscriptionFragment() {
        // Required empty public constructor
    }

    public static SubscriptionFragment newInstance() {
        return new SubscriptionFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_subscription, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvCurrentUsage = view.findViewById(R.id.tvSubCurrentUsage);
        containerPlans = view.findViewById(R.id.containerSubscriptionPlans);

        view.findViewById(R.id.btnSubBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        renderPlans();
    }

    private void renderPlans() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String activePlan = prefs.getString(KEY_PLAN_NAME, "Free Creator");
        int activeLimit = prefs.getInt(KEY_UPLOAD_LIMIT, FREE_UPLOAD_LIMIT);
        int used = getUploadCount(prefs);

        String limitText = (activeLimit == UNLIMITED) ? "Unlimited" : String.valueOf(activeLimit);
        tvCurrentUsage.setText(activePlan + "  ·  " + used + " / " + limitText + " uploads used");

        containerPlans.removeAllViews();

        for (Plan plan : plans) {
            boolean isCurrent = activePlan.equals(plan.name);

            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_white_card);
            card.setElevation(dp(plan.highlight ? 5 : 2));
            card.setPadding(dp(18), dp(16), dp(18), dp(16));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(14);
            card.setLayoutParams(lp);

            LinearLayout topRow = new LinearLayout(requireContext());
            topRow.setOrientation(LinearLayout.HORIZONTAL);
            topRow.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvName = new TextView(requireContext());
            tvName.setText(plan.name);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
            tvName.setTextSize(17f);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvBadge = new TextView(requireContext());
            tvBadge.setText(isCurrent ? "ACTIVE" : plan.badge);
            tvBadge.setTextColor(Color.parseColor(isCurrent ? "#16A34A" : "#DC2626"));
            tvBadge.setTextSize(10f);
            tvBadge.setTypeface(null, Typeface.BOLD);
            tvBadge.setBackgroundResource(isCurrent ? R.drawable.bg_chip_white_inactive : R.drawable.bg_chip_blush_active);
            tvBadge.setPadding(dp(10), dp(4), dp(10), dp(4));

            topRow.addView(tvName);
            topRow.addView(tvBadge);

            TextView tvPrice = new TextView(requireContext());
            tvPrice.setText(plan.priceLabel);
            tvPrice.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
            tvPrice.setTextSize(19f);
            tvPrice.setTypeface(null, Typeface.BOLD);
            tvPrice.setPadding(0, dp(6), 0, dp(8));

            TextView tvFeatures = new TextView(requireContext());
            tvFeatures.setText(plan.features);
            tvFeatures.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_secondary));
            tvFeatures.setTextSize(12.5f);
            tvFeatures.setLineSpacing(dp(4), 1f);

            TextView btnSelect = new TextView(requireContext());
            btnSelect.setText(isCurrent ? "Current Plan ✔" : "Choose " + plan.name);
            btnSelect.setTextColor(isCurrent ? ContextCompat.getColor(requireContext(), R.color.sf_text_primary) : Color.WHITE);
            btnSelect.setTextSize(13.5f);
            btnSelect.setTypeface(null, Typeface.BOLD);
            btnSelect.setGravity(Gravity.CENTER);
            btnSelect.setBackgroundResource(
                    isCurrent ? R.drawable.bg_chip_white_inactive
                            : (plan.highlight ? R.drawable.bg_crimson_pill : R.drawable.bg_button_royal_blue)
            );
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
            bp.topMargin = dp(14);
            btnSelect.setLayoutParams(bp);

            if (!isCurrent) {
                btnSelect.setOnClickListener(v -> confirmPlanSelection(plan));
            }

            card.addView(topRow);
            card.addView(tvPrice);
            card.addView(tvFeatures);
            card.addView(btnSelect);
            containerPlans.addView(card);
        }
    }

    private void confirmPlanSelection(Plan plan) {
        if (plan.amountInr == 0) {
            activatePlan(plan);
            return;
        }

        // Launch ALL installed UPI apps on the user's phone (GPay, PhonePe, Paytm, BHIM, etc.)
        // Omit merchant `tr` parameter so personal UPI IDs resolve banking name cleanly across UPI apps.
        pendingUpiPlan = plan;
        android.net.Uri uri = android.net.Uri.parse("upi://pay").buildUpon()
                .appendQueryParameter("pa", MERCHANT_UPI_ID)
                .appendQueryParameter("pn", MERCHANT_NAME)
                .appendQueryParameter("tn", "StarFrame " + plan.name + " Plan")
                .appendQueryParameter("am", String.format(java.util.Locale.US, "%.2f", (double) plan.amountInr))
                .appendQueryParameter("cu", "INR")
                .build();

        android.content.Intent upiIntent = new android.content.Intent(android.content.Intent.ACTION_VIEW, uri);
        android.content.Intent chooser = android.content.Intent.createChooser(upiIntent, "Pay " + plan.priceLabel + " with UPI");
        try {
            upiPaymentLauncher.launch(chooser);
        } catch (android.content.ActivityNotFoundException e) {
            pendingUpiPlan = null;
            Toast.makeText(requireContext(), "No UPI app found on this phone. Install Google Pay, PhonePe, or Paytm.", Toast.LENGTH_LONG).show();
        }
    }

    private void activatePlan(Plan plan) {
        requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PLAN_NAME, plan.name)
                .putInt(KEY_UPLOAD_LIMIT, plan.uploadLimit)
                .apply();
        Toast.makeText(requireContext(), plan.name + " activated! 🎉", Toast.LENGTH_LONG).show();
        renderPlans();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (containerPlans != null) {
            renderPlans();
        }
    }

    public static int getUploadCount(SharedPreferences prefs) {
        try {
            return new JSONArray(prefs.getString(UploadWorkFragment.KEY_MY_TALENTS_UPLOADS, "[]")).length();
        } catch (JSONException e) {
            return 0;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
