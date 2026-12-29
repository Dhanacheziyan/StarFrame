package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * Screen 5: Dark neon registration screen for StarFrame.
 * Validates full name, email, password, and confirm password, then navigates
 * to VerifyEmailFragment.
 */
public class CreateAccountFragment extends Fragment {

    public static final String KEY_USER_NAME = "user_full_name";
    private static final int MIN_PASSWORD_LENGTH = 6;

    private EditText etFullName;
    private EditText etSignupEmail;
    private EditText etSignupPassword;
    private EditText etConfirmPassword;
    private ImageButton btnToggleSignupPassword;
    private ImageButton btnToggleConfirmPassword;

    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;

    public CreateAccountFragment() {
        // Required empty public constructor
    }

    public static CreateAccountFragment newInstance() {
        return new CreateAccountFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_create_account, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etFullName = view.findViewById(R.id.etFullName);
        etSignupEmail = view.findViewById(R.id.etSignupEmail);
        etSignupPassword = view.findViewById(R.id.etSignupPassword);
        etConfirmPassword = view.findViewById(R.id.etConfirmPassword);
        btnToggleSignupPassword = view.findViewById(R.id.btnToggleSignupPassword);
        btnToggleConfirmPassword = view.findViewById(R.id.btnToggleConfirmPassword);

        Button btnSignUp = view.findViewById(R.id.btnSignUp);
        TextView tvBackToLogin = view.findViewById(R.id.tvBackToLogin);

        btnToggleSignupPassword.setOnClickListener(v -> {
            isPasswordVisible = toggleFieldVisibility(etSignupPassword, btnToggleSignupPassword, isPasswordVisible);
        });
        btnToggleConfirmPassword.setOnClickListener(v -> {
            isConfirmPasswordVisible = toggleFieldVisibility(etConfirmPassword, btnToggleConfirmPassword, isConfirmPasswordVisible);
        });

        btnSignUp.setOnClickListener(v -> attemptSignUp());
        tvBackToLogin.setOnClickListener(v -> navigateBackToLogin());
    }

    private boolean toggleFieldVisibility(EditText field, ImageButton toggleBtn, boolean currentlyVisible) {
        int selection = field.getSelectionEnd();
        boolean newState = !currentlyVisible;

        if (newState) {
            field.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            toggleBtn.setImageResource(R.drawable.ic_eye_open);
        } else {
            field.setTransformationMethod(PasswordTransformationMethod.getInstance());
            toggleBtn.setImageResource(R.drawable.ic_eye_closed);
        }

        if (selection >= 0) {
            field.setSelection(selection);
        }
        return newState;
    }

    private void attemptSignUp() {
        String fullName = etFullName.getText().toString().trim();
        String email = etSignupEmail.getText().toString().trim();
        String password = etSignupPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        if (TextUtils.isEmpty(fullName)) {
            etFullName.setError(getString(R.string.signup_error_name));
            etFullName.requestFocus();
            return;
        }

        String emailError = EmailValidator.validate(email);
        if (emailError != null) {
            etSignupEmail.setError(emailError);
            etSignupEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password) || password.length() < MIN_PASSWORD_LENGTH) {
            etSignupPassword.setError(getString(R.string.login_error_password));
            etSignupPassword.requestFocus();
            return;
        }

        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError(getString(R.string.signup_error_password_mismatch));
            etConfirmPassword.requestFocus();
            return;
        }

        // Save registered account with SHA-256 hashed password (never plaintext)
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        LoginFragment.registerLocalAccount(prefs, email, password);
        prefs.edit()
                .putString(KEY_USER_NAME, fullName)
                .putString(LoginFragment.KEY_USER_EMAIL, email)
                .putBoolean(LoginFragment.KEY_IS_ADMIN, false)
                .apply();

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
                .replace(R.id.fragmentContainer, VerifyEmailFragment.newInstance(email))
                .addToBackStack("create_account")
                .commit();
    }

    private void navigateBackToLogin() {
        if (!isAdded()) {
            return;
        }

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
