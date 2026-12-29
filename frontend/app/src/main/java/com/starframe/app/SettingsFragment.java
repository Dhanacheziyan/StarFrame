package com.starframe.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

/**
 * Settings screen matching the Figma design in StarFrame's Royal Blue + White + Crimson theme.
 */
public class SettingsFragment extends Fragment {

    public static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    public static final String KEY_DARK_MODE = "dark_mode_enabled";

    public SettingsFragment() {
        // Required empty public constructor
    }

    public static SettingsFragment newInstance() {
        return new SettingsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);

        view.findViewById(R.id.btnSettingsBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        view.findViewById(R.id.rowAccountProfile).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.fragmentContainer, ProfileSettingsFragment.newInstance())
                        .addToBackStack("settings")
                        .commit()
        );

        view.findViewById(R.id.rowPrivacySecurity).setOnClickListener(v -> {
            boolean isPublic = prefs.getBoolean(ProfileFragment.KEY_PROFILE_PUBLIC, true);
            new AlertDialog.Builder(requireContext())
                    .setTitle("Privacy & Security")
                    .setMessage("Account Visibility: " + (isPublic ? "Public" : "Private")
                            + "\n\nChange your account privacy inside Account Profile, or reset your password from Login → Forgot Password.")
                    .setPositiveButton("Open Account Profile", (d, w) ->
                            requireActivity().getSupportFragmentManager()
                                    .beginTransaction()
                                    .replace(R.id.fragmentContainer, ProfileSettingsFragment.newInstance())
                                    .addToBackStack("settings")
                                    .commit()
                    )
                    .setNegativeButton("Close", null)
                    .show();
        });

        view.findViewById(R.id.rowSubscription).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.fragmentContainer, SubscriptionFragment.newInstance())
                        .addToBackStack("settings")
                        .commit()
        );

        SwitchCompat switchNotif = view.findViewById(R.id.switchNotifications);
        boolean enabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
        switchNotif.setChecked(enabled);
        switchNotif.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, checked).apply();
            Toast.makeText(
                    requireContext(),
                    checked ? "Notifications enabled" : "Notifications muted",
                    Toast.LENGTH_SHORT
            ).show();
        });

        SwitchCompat switchDarkMode = view.findViewById(R.id.switchDarkMode);
        boolean darkEnabled = prefs.getBoolean(KEY_DARK_MODE, false);
        switchDarkMode.setChecked(darkEnabled);
        switchDarkMode.setOnCheckedChangeListener((buttonView, checked) -> {
            prefs.edit().putBoolean(KEY_DARK_MODE, checked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
            );
        });

        android.widget.TextView tvHelpLabel = view.findViewById(R.id.tvHelpCenterLabel);
        android.widget.TextView tvHelpBody = view.findViewById(R.id.tvHelpCenterBody);
        view.findViewById(R.id.rowHelpCenter).setOnClickListener(v -> {
            boolean show = tvHelpBody.getVisibility() != View.VISIBLE;
            tvHelpBody.setVisibility(show ? View.VISIBLE : View.GONE);
            tvHelpLabel.setText(show ? "Help Center  ▴" : "Help Center  ▾");
        });

        view.findViewById(R.id.rowAboutStarFrame).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.fragmentContainer, AboutStarFrameFragment.newInstance())
                        .addToBackStack("settings")
                        .commit()
        );

        view.findViewById(R.id.btnSettingsLogout).setOnClickListener(v ->
                new AlertDialog.Builder(requireContext())
                        .setTitle("Logout Account")
                        .setMessage("Are you sure you want to log out of StarFrame?")
                        .setPositiveButton("Logout", (d, w) -> {
                            prefs.edit().putBoolean(SplashActivity.KEY_IS_LOGGED_IN, false).apply();
                            if (getActivity() instanceof MainActivity) {
                                ((MainActivity) getActivity()).switchRootTab(LoginFragment.newInstance());
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show()
        );
    }
}
