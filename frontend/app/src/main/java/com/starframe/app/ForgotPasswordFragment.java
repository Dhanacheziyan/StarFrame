package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.gson.JsonObject;
import com.starframe.app.network.ApiClient;
import com.starframe.app.network.TokenManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Forgot Password & Real 6-Digit Email OTP Login screen.
 * Step 1: Sends a 6-digit OTP to the user's real email inbox via Django SMTP (/api/auth/send-otp/).
 * Step 2: Verifies OTP, resets password if entered, saves JWT tokens & logs straight into Home.
 */
public class ForgotPasswordFragment extends Fragment {

    private EditText etResetEmail;
    private EditText etOtpCode;
    private EditText etNewPassword;
    private TextView tvResetConfirmation;
    private Button btnSendResetLink;
    private Button btnVerifyOtpLogin;
    private LinearLayout layoutOtpSection;

    public ForgotPasswordFragment() {
        // Required empty public constructor
    }

    public static ForgotPasswordFragment newInstance() {
        return new ForgotPasswordFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_forgot_password, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etResetEmail = view.findViewById(R.id.etResetEmail);
        etOtpCode = view.findViewById(R.id.etOtpCode);
        etNewPassword = view.findViewById(R.id.etNewPassword);
        tvResetConfirmation = view.findViewById(R.id.tvResetConfirmation);
        btnSendResetLink = view.findViewById(R.id.btnSendResetLink);
        btnVerifyOtpLogin = view.findViewById(R.id.btnVerifyOtpLogin);
        layoutOtpSection = view.findViewById(R.id.layoutOtpSection);
        TextView tvBackToLogin = view.findViewById(R.id.tvBackToLogin);

        btnSendResetLink.setOnClickListener(v -> sendOtp());
        btnVerifyOtpLogin.setOnClickListener(v -> verifyOtpAndLogin());
        tvBackToLogin.setOnClickListener(v -> navigateBackToLogin());
    }

    private void sendOtp() {
        String email = etResetEmail.getText().toString().trim();
        String emailError = EmailValidator.validate(email);
        if (emailError != null) {
            etResetEmail.setError(emailError);
            etResetEmail.requestFocus();
            return;
        }

        btnSendResetLink.setEnabled(false);
        btnSendResetLink.setText("Sending OTP…");

        JsonObject body = new JsonObject();
        body.addProperty("email", email.toLowerCase(java.util.Locale.US));

        ApiClient.getService(requireContext())
                .sendPasswordOtp(body)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) return;
                        btnSendResetLink.setEnabled(true);
                        btnSendResetLink.setText("Resend OTP");

                        if (response.isSuccessful()) {
                            showStatus("6-digit OTP sent to " + email + ". Check your inbox!");
                            layoutOtpSection.setVisibility(View.VISIBLE);
                            etOtpCode.requestFocus();
                        } else {
                            showStatus("Could not send verification code right now. Please try again shortly.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        btnSendResetLink.setEnabled(true);
                        btnSendResetLink.setText("Send 6-Digit OTP");
                        showStatus("Unable to connect right now. Please check your internet connection and try again.");
                    }
                });
    }

    private void verifyOtpAndLogin() {
        String email = etResetEmail.getText().toString().trim().toLowerCase(java.util.Locale.US);
        String otp = etOtpCode.getText().toString().trim();
        String newPassword = etNewPassword.getText().toString();

        if (TextUtils.isEmpty(otp) || otp.length() != 6) {
            etOtpCode.setError("Enter the 6-digit OTP from your email");
            etOtpCode.requestFocus();
            return;
        }
        if (!TextUtils.isEmpty(newPassword) && newPassword.length() < 6) {
            etNewPassword.setError("Password must be at least 6 characters");
            etNewPassword.requestFocus();
            return;
        }

        btnVerifyOtpLogin.setEnabled(false);
        btnVerifyOtpLogin.setText("Verifying…");

        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("otp", otp);
        if (!TextUtils.isEmpty(newPassword)) {
            body.addProperty("new_password", newPassword);
        }

        ApiClient.getService(requireContext())
                .verifyPasswordOtp(body)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) return;
                        btnVerifyOtpLogin.setEnabled(true);
                        btnVerifyOtpLogin.setText("Verify OTP & Login");

                        if (response.isSuccessful() && response.body() != null) {
                            JsonObject res = response.body();
                            String access = res.has("access") ? res.get("access").getAsString() : "";
                            String refresh = res.has("refresh") ? res.get("refresh").getAsString() : "";
                            if (!access.isEmpty()) {
                                TokenManager.saveTokens(requireContext(), access, refresh);
                            }

                            SharedPreferences prefs = requireContext()
                                    .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
                            if (!TextUtils.isEmpty(newPassword)) {
                                LoginFragment.registerLocalAccount(prefs, email, newPassword);
                            }
                            prefs.edit()
                                    .putBoolean(SplashActivity.KEY_IS_LOGGED_IN, true)
                                    .putString(LoginFragment.KEY_USER_EMAIL, email)
                                    .putBoolean(LoginFragment.KEY_EMAIL_VERIFIED, true)
                                    .apply();

                            Toast.makeText(requireContext(), "Verified & logged in ✔", Toast.LENGTH_SHORT).show();
                            FragmentManager fm = requireActivity().getSupportFragmentManager();
                            fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
                            fm.beginTransaction()
                                    .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                                    .replace(R.id.fragmentContainer, HomeFragment.newInstance())
                                    .commit();
                        } else {
                            showStatus("Invalid or expired OTP. Please try again.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        btnVerifyOtpLogin.setEnabled(true);
                        btnVerifyOtpLogin.setText("Verify OTP & Login");
                        showStatus("Connection timed out. Please check your internet and try again.");
                    }
                });
    }

    private void showStatus(String msg) {
        tvResetConfirmation.setText(msg);
        tvResetConfirmation.setAlpha(0f);
        tvResetConfirmation.setVisibility(View.VISIBLE);
        tvResetConfirmation.animate().alpha(1f).setDuration(220L).start();
    }

    private void navigateBackToLogin() {
        if (!isAdded()) return;
        if (requireActivity().getSupportFragmentManager().getBackStackEntryCount() > 0) {
            requireActivity().getSupportFragmentManager().popBackStack();
        } else {
            requireActivity()
                    .getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, LoginFragment.newInstance())
                    .commit();
        }
    }
}
