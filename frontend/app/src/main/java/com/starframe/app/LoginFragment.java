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
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

/**
 * Screen 4: Dark neon login screen for StarFrame.
 * Validates email/password, toggles password visibility, and routes
 * authenticated users to HomeFragment (or AdminDashboardFragment for admin accounts).
 */
public class LoginFragment extends Fragment {

    public static final String KEY_USER_EMAIL = "user_email";
    public static final String KEY_IS_ADMIN = "is_admin";
    public static final String KEY_EMAIL_VERIFIED = "is_email_verified";

    private static final int MIN_PASSWORD_LENGTH = 6;

    private EditText etEmail;
    private EditText etPassword;
    private ImageButton btnTogglePassword;
    private boolean isPasswordVisible = false;
    private com.google.android.gms.auth.api.signin.GoogleSignInClient googleSignInClient;

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> googleSignInLauncher =
            registerForActivityResult(
                    new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (!isAdded()) return;
                        try {
                            com.google.android.gms.tasks.Task<com.google.android.gms.auth.api.signin.GoogleSignInAccount> task =
                                    com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                            com.google.android.gms.auth.api.signin.GoogleSignInAccount account =
                                    task.getResult(com.google.android.gms.common.api.ApiException.class);
                            if (account != null && account.getEmail() != null) {
                                SharedPreferences prefs = requireContext()
                                        .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
                                String email = account.getEmail().trim().toLowerCase(java.util.Locale.US);
                                String name = account.getDisplayName() != null ? account.getDisplayName() : "StarFrame Creator";
                                prefs.edit()
                                        .putBoolean(SplashActivity.KEY_IS_LOGGED_IN, true)
                                        .putString(KEY_USER_EMAIL, email)
                                        .putString(CreateAccountFragment.KEY_USER_NAME, name)
                                        .putBoolean(KEY_EMAIL_VERIFIED, true)
                                        .apply();
                                Toast.makeText(requireContext(), "Signed in as " + email + " ✔", Toast.LENGTH_SHORT).show();
                                navigateAfterLogin();
                            }
                        } catch (com.google.android.gms.common.api.ApiException e) {
                            Toast.makeText(
                                    requireContext(),
                                    "Google Sign-In setup needed (add SHA-1 in Firebase Console). Code: " + e.getStatusCode(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
            );

    public LoginFragment() {
        // Required empty public constructor
    }

    public static LoginFragment newInstance() {
        return new LoginFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etEmail = view.findViewById(R.id.etEmail);
        etPassword = view.findViewById(R.id.etPassword);
        btnTogglePassword = view.findViewById(R.id.btnTogglePassword);
        TextView tvForgotPassword = view.findViewById(R.id.tvForgotPassword);
        Button btnLogin = view.findViewById(R.id.btnLogin);
        TextView tvCreateAccount = view.findViewById(R.id.tvCreateAccount);

        btnTogglePassword.setOnClickListener(v -> togglePasswordVisibility());
        tvForgotPassword.setOnClickListener(v -> navigateToForgotPassword());
        btnLogin.setOnClickListener(v -> attemptLogin());
        tvCreateAccount.setOnClickListener(v -> navigateToCreateAccount());

        com.google.android.gms.auth.api.signin.GoogleSignInOptions gso =
                new com.google.android.gms.auth.api.signin.GoogleSignInOptions.Builder(
                        com.google.android.gms.auth.api.signin.GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestEmail()
                        .build();
        googleSignInClient = com.google.android.gms.auth.api.signin.GoogleSignIn.getClient(requireActivity(), gso);

        View btnGoogle = view.findViewById(R.id.btnGoogleSignIn);
        btnGoogle.setOnClickListener(v -> {
            googleSignInClient.signOut().addOnCompleteListener(task -> {
                if (isAdded()) {
                    googleSignInLauncher.launch(googleSignInClient.getSignInIntent());
                }
            });
        });
    }

    private void navigateToForgotPassword() {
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
                .replace(R.id.fragmentContainer, ForgotPasswordFragment.newInstance())
                .addToBackStack("login")
                .commit();
    }

    private void navigateToCreateAccount() {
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
                .replace(R.id.fragmentContainer, CreateAccountFragment.newInstance())
                .addToBackStack("login")
                .commit();
    }

    private void togglePasswordVisibility() {
        int selection = etPassword.getSelectionEnd();
        isPasswordVisible = !isPasswordVisible;

        if (isPasswordVisible) {
            etPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnTogglePassword.setImageResource(R.drawable.ic_eye_open);
        } else {
            etPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnTogglePassword.setImageResource(R.drawable.ic_eye_closed);
        }

        if (selection >= 0) {
            etPassword.setSelection(selection);
        }
    }

    private void attemptLogin() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        String emailError = EmailValidator.validate(email);
        if (emailError != null) {
            etEmail.setError(emailError);
            etEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password) || password.length() < MIN_PASSWORD_LENGTH) {
            etPassword.setError(getString(R.string.login_error_password));
            etPassword.requestFocus();
            return;
        }

        // Strictly verify email + registered password hash before allowing login
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        int authResult = verifyLocalAccount(prefs, email, password);
        if (authResult == -1) {
            etEmail.setError("No account found for this email. Please tap Create Account first.");
            etEmail.requestFocus();
            return;
        }
        if (authResult == 0) {
            etPassword.setError("Incorrect password. Enter the exact password for this account.");
            etPassword.requestFocus();
            return;
        }

        prefs.edit()
                .putBoolean(SplashActivity.KEY_IS_LOGGED_IN, true)
                .putString(KEY_USER_EMAIL, email.toLowerCase(java.util.Locale.US))
                .apply();

        navigateAfterLogin();
    }

    public static final String KEY_REGISTERED_ACCOUNTS = "registered_accounts_json";

    public static void registerLocalAccount(SharedPreferences prefs, String email, String password) {
        String key = email.trim().toLowerCase(java.util.Locale.US);
        String hash = sha256(key + ":" + password);
        try {
            org.json.JSONObject map = new org.json.JSONObject(prefs.getString(KEY_REGISTERED_ACCOUNTS, "{}"));
            map.put(key, hash);
            prefs.edit().putString(KEY_REGISTERED_ACCOUNTS, map.toString()).apply();
        } catch (org.json.JSONException ignored) {}
    }

    /**
     * Returns:
     *   1  -> Email & password hash match
     *   0  -> Email exists, wrong password
     *  -1  -> Email not registered yet
     */
    public static int verifyLocalAccount(SharedPreferences prefs, String email, String password) {
        String key = email.trim().toLowerCase(java.util.Locale.US);
        try {
            org.json.JSONObject map = new org.json.JSONObject(prefs.getString(KEY_REGISTERED_ACCOUNTS, "{}"));
            if (!map.has(key)) {
                return -1;
            }
            String storedHash = map.optString(key, "");
            String inputHash = sha256(key + ":" + password);
            return storedHash.equals(inputHash) ? 1 : 0;
        } catch (org.json.JSONException e) {
            return -1;
        }
    }

    private static String sha256(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format(java.util.Locale.US, "%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private void navigateAfterLogin() {
        if (!isAdded()) {
            return;
        }

        FragmentManager fm = requireActivity().getSupportFragmentManager();
        fm.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

        fm.beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(R.id.fragmentContainer, HomeFragment.newInstance())
                .commit();
    }
}
