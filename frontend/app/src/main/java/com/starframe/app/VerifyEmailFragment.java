package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.gson.JsonObject;
import com.starframe.app.network.ApiClient;
import com.starframe.app.network.TokenManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Live Email Verification screen powered by real 6-digit SMTP OTP delivery.
 * Automatically sends an OTP when opened after Create Account, verifies it
 * against Django (/api/auth/verify-otp/), marks is_email_verified = true,
 * and logs the user straight into Home.
 */
public class VerifyEmailFragment extends Fragment {

    public static final String ARG_EMAIL = "arg_email";

    private static final long RESEND_COUNTDOWN_MS = 30_000L;
    private static final long TICK_INTERVAL_MS = 1_000L;

    private String userEmail = "";
    private EditText etVerifyOtp;
    private TextView tvVerifyStatus;
    private TextView tvResendTimer;
    private Button btnVerifyNow;
    private CountDownTimer resendTimer;

    public VerifyEmailFragment() {
        // Required empty public constructor
    }

    public static VerifyEmailFragment newInstance(String email) {
        VerifyEmailFragment fragment = new VerifyEmailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_EMAIL, email);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_verify_email, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvRegisteredEmail = view.findViewById(R.id.tvRegisteredEmail);
        etVerifyOtp = view.findViewById(R.id.etVerifyOtp);
        tvVerifyStatus = view.findViewById(R.id.tvVerifyStatus);
        btnVerifyNow = view.findViewById(R.id.btnVerifyNow);
        tvResendTimer = view.findViewById(R.id.tvResendTimer);
        Button btnGoToLogin = view.findViewById(R.id.btnGoToLogin);

        Bundle args = getArguments();
        userEmail = args != null ? args.getString(ARG_EMAIL, "").trim().toLowerCase(java.util.Locale.US) : "";
        if (!TextUtils.isEmpty(userEmail)) {
            tvRegisteredEmail.setText(userEmail);
            tvRegisteredEmail.setVisibility(View.VISIBLE);
        }

        btnVerifyNow.setOnClickListener(v -> verifyOtpCode());
        etVerifyOtp.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() > 0 && tvVerifyStatus != null) {
                    tvVerifyStatus.setVisibility(View.GONE);
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        tvResendTimer.setOnClickListener(v -> {
            if (tvResendTimer.isEnabled()) {
                sendVerificationOtp();
            }
        });
        btnGoToLogin.setOnClickListener(v -> navigateToLogin());

        // Immediately send real 6-digit OTP to the user's inbox
        sendVerificationOtp();
    }

    private void sendVerificationOtp() {
        if (TextUtils.isEmpty(userEmail)) return;
        showStatus("Sending 6-digit verification code to " + userEmail + "…");
        startResendCountdown();

        JsonObject body = new JsonObject();
        body.addProperty("email", userEmail);

        ApiClient.getService(requireContext())
                .sendPasswordOtp(body)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful()) {
                            showStatus("OTP sent! Check your Gmail inbox (or Spam folder).");
                        } else {
                            showStatus("Could not send OTP (HTTP " + response.code() + "). Check server logs.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        // When the user switches to Gmail to copy the OTP, the initial send request
                        // may time out / abort even though the email was already delivered — stay clean!
                        if (etVerifyOtp != null && etVerifyOtp.getText().toString().trim().length() > 0) {
                            tvVerifyStatus.setVisibility(View.GONE);
                        } else {
                            showStatus("Connection interrupted. Tap Resend OTP if you didn't receive the code.");
                        }
                    }
                });
    }

    private void verifyOtpCode() {
        String otp = etVerifyOtp.getText().toString().trim();
        if (otp.length() != 6) {
            etVerifyOtp.setError("Enter the 6-digit code from your email");
            etVerifyOtp.requestFocus();
            return;
        }

        btnVerifyNow.setEnabled(false);
        btnVerifyNow.setText("Verifying…");

        JsonObject body = new JsonObject();
        body.addProperty("email", userEmail);
        body.addProperty("otp", otp);

        ApiClient.getService(requireContext())
                .verifyPasswordOtp(body)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) return;
                        btnVerifyNow.setEnabled(true);
                        btnVerifyNow.setText("Verify & Continue");

                        if (response.isSuccessful() && response.body() != null) {
                            JsonObject res = response.body();
                            String access = res.has("access") ? res.get("access").getAsString() : "";
                            String refresh = res.has("refresh") ? res.get("refresh").getAsString() : "";
                            if (!access.isEmpty()) {
                                TokenManager.saveTokens(requireContext(), access, refresh);
                            }

                            SharedPreferences prefs = requireContext()
                                    .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
                            prefs.edit()
                                    .putBoolean(SplashActivity.KEY_IS_LOGGED_IN, true)
                                    .putString(LoginFragment.KEY_USER_EMAIL, userEmail)
                                    .putBoolean(LoginFragment.KEY_EMAIL_VERIFIED, true)
                                    .apply();

                            Toast.makeText(requireContext(), "Email verified! Welcome to StarFrame ✔", Toast.LENGTH_SHORT).show();
                            FragmentManager fm = requireActivity().getSupportFragmentManager();
                            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
                            fm.beginTransaction()
                                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                                    .replace(R.id.fragmentContainer, HomeFragment.newInstance())
                                    .commit();
                        } else {
                            showStatus("Invalid or expired OTP. Please check and try again.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        btnVerifyNow.setEnabled(true);
                        btnVerifyNow.setText("Verify & Continue");
                        showStatus("Connection timed out. Please check your internet and tap Verify again.");
                    }
                });
    }

    private void showStatus(String msg) {
        tvVerifyStatus.setText(msg);
        tvVerifyStatus.setVisibility(View.VISIBLE);
    }

    private void startResendCountdown() {
        cancelResendTimer();

        tvResendTimer.setEnabled(false);
        tvResendTimer.setClickable(false);
        tvResendTimer.setFocusable(false);
        tvResendTimer.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_gray));

        resendTimer = new CountDownTimer(RESEND_COUNTDOWN_MS, TICK_INTERVAL_MS) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (!isAdded()) return;
                int secondsRemaining = (int) Math.ceil(millisUntilFinished / 1000.0);
                tvResendTimer.setText(getString(R.string.verify_resend_countdown, secondsRemaining));
            }

            @Override
            public void onFinish() {
                if (!isAdded()) return;
                tvResendTimer.setText("Resend OTP");
                tvResendTimer.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_cyan_link));
                tvResendTimer.setEnabled(true);
                tvResendTimer.setClickable(true);
                tvResendTimer.setFocusable(true);
            }
        }.start();
    }

    private void navigateToLogin() {
        if (!isAdded()) return;
        FragmentManager fm = requireActivity().getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, LoginFragment.newInstance())
                .commit();
    }

    private void cancelResendTimer() {
        if (resendTimer != null) {
            resendTimer.cancel();
            resendTimer = null;
        }
    }

    @Override
    public void onDestroyView() {
        cancelResendTimer();
        super.onDestroyView();
    }
}
