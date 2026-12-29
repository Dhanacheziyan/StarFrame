package com.starframe.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import com.razorpay.Checkout;

import org.json.JSONObject;

/**
 * Helper launching Razorpay Android Checkout for StarFrame creator plans.
 *
 * SECURITY:
 * - Only put the PUBLIC Razorpay Key ID (rzp_test_... / rzp_live_...) here.
 * - NEVER embed your Razorpay Key Secret in the Android app; keep it in backend/.env.
 */
public final class RazorpayPaymentHelper {

    // Replace with your real Razorpay Test/Live Key ID from https://dashboard.razorpay.com
    public static final String RAZORPAY_KEY_ID = "rzp_test_YOUR_KEY_ID";

    public static final String KEY_PENDING_PLAN_NAME = "pending_rzp_plan_name";
    public static final String KEY_PENDING_PLAN_LIMIT = "pending_rzp_plan_limit";

    private RazorpayPaymentHelper() {
        // Utility class
    }

    public static boolean isConfigured() {
        return RAZORPAY_KEY_ID != null
                && RAZORPAY_KEY_ID.startsWith("rzp_")
                && !RAZORPAY_KEY_ID.contains("YOUR_KEY_ID");
    }

    /**
     * Opens Razorpay Checkout (UPI / Cards / NetBanking / Wallets).
     *
     * @param activity    Host activity implementing PaymentResultListener
     * @param planName    Plan title (e.g. "Pro Filmmaker")
     * @param amountInr   Amount in whole rupees (converted to paise internally)
     * @param uploadLimit Upload limit unlocked on payment success (-1 = unlimited)
     */
    public static void startPlanCheckout(Activity activity,
                                         String planName,
                                         int amountInr,
                                         int uploadLimit) {
        SharedPreferences prefs = activity.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_PENDING_PLAN_NAME, planName)
                .putInt(KEY_PENDING_PLAN_LIMIT, uploadLimit)
                .apply();

        String email = prefs.getString(LoginFragment.KEY_USER_EMAIL, "user@starframe.app");
        String mobile = prefs.getString(ProfileSettingsFragment.KEY_USER_MOBILE, "");

        Checkout checkout = new Checkout();
        checkout.setKeyID(RAZORPAY_KEY_ID);

        try {
            JSONObject options = new JSONObject();
            options.put("name", "StarFrame");
            options.put("description", planName + " Subscription (Monthly)");
            options.put("currency", "INR");
            options.put("amount", amountInr * 100); // Razorpay expects paise
            options.put("theme.color", "#2B4FD8");

            JSONObject prefill = new JSONObject();
            prefill.put("email", email);
            if (!mobile.isEmpty()) {
                prefill.put("contact", mobile);
            }
            options.put("prefill", prefill);

            checkout.open(activity, options);
        } catch (Exception e) {
            android.widget.Toast.makeText(
                    activity,
                    "Unable to open Razorpay checkout: " + e.getMessage(),
                    android.widget.Toast.LENGTH_LONG
            ).show();
        }
    }
}
