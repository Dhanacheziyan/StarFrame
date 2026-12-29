package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * Screen 3: Dark neon user preferences setup screen.
 * Allows selecting Role, Primary Track, and City, persists them in SharedPreferences,
 * and navigates to LoginFragment on confirmation.
 */
public class PreferencesFragment extends Fragment {

    public static final String KEY_USER_ROLE = "user_role";
    public static final String KEY_PRIMARY_TRACK = "primary_track";
    public static final String KEY_USER_CITY = "user_city";

    public static final String ROLE_LEARNER = "Learner";
    public static final String ROLE_CREATOR = "Creator";
    public static final String ROLE_RECRUITER = "Recruiter";

    public static final String TRACK_DIRECTION = "Direction";
    public static final String TRACK_CINEMATOGRAPHY = "Cinematography";
    public static final String TRACK_EDITING = "Editing";

    private ImageView ivRoleBadgeIcon;
    private TextView chipRoleLearner;
    private TextView chipRoleCreator;
    private TextView chipRoleRecruiter;

    private TextView chipTrackDirection;
    private TextView chipTrackCinematography;
    private TextView chipTrackEditing;

    private EditText etCity;

    private String selectedRole = ROLE_LEARNER;
    private String selectedTrack = TRACK_DIRECTION;

    public PreferencesFragment() {
        // Required empty public constructor
    }

    public static PreferencesFragment newInstance() {
        return new PreferencesFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_preferences, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ivRoleBadgeIcon = view.findViewById(R.id.ivRoleBadgeIcon);

        chipRoleLearner = view.findViewById(R.id.chipRoleLearner);
        chipRoleCreator = view.findViewById(R.id.chipRoleCreator);
        chipRoleRecruiter = view.findViewById(R.id.chipRoleRecruiter);

        chipTrackDirection = view.findViewById(R.id.chipTrackDirection);
        chipTrackCinematography = view.findViewById(R.id.chipTrackCinematography);
        chipTrackEditing = view.findViewById(R.id.chipTrackEditing);

        etCity = view.findViewById(R.id.etCity);
        TextView tvConfirm = view.findViewById(R.id.tvConfirmPreferences);

        restoreSavedPreferences();
        setupRoleChips();
        setupTrackChips();

        tvConfirm.setOnClickListener(v -> confirmAndNavigate());
    }

    private void restoreSavedPreferences() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);

        selectedRole = prefs.getString(KEY_USER_ROLE, ROLE_LEARNER);
        selectedTrack = prefs.getString(KEY_PRIMARY_TRACK, TRACK_DIRECTION);
        String savedCity = prefs.getString(KEY_USER_CITY, "");
        if (!savedCity.isEmpty()) {
            etCity.setText(savedCity);
        }

        updateRoleSelectionUI(selectedRole);
        updateTrackSelectionUI(selectedTrack);
    }

    private void setupRoleChips() {
        chipRoleLearner.setOnClickListener(v -> updateRoleSelectionUI(ROLE_LEARNER));
        chipRoleCreator.setOnClickListener(v -> updateRoleSelectionUI(ROLE_CREATOR));
        chipRoleRecruiter.setOnClickListener(v -> updateRoleSelectionUI(ROLE_RECRUITER));
    }

    private void setupTrackChips() {
        chipTrackDirection.setOnClickListener(v -> updateTrackSelectionUI(TRACK_DIRECTION));
        chipTrackCinematography.setOnClickListener(v -> updateTrackSelectionUI(TRACK_CINEMATOGRAPHY));
        chipTrackEditing.setOnClickListener(v -> updateTrackSelectionUI(TRACK_EDITING));
    }

    private void updateRoleSelectionUI(String role) {
        selectedRole = role;
        chipRoleLearner.setSelected(ROLE_LEARNER.equals(role));
        chipRoleCreator.setSelected(ROLE_CREATOR.equals(role));
        chipRoleRecruiter.setSelected(ROLE_RECRUITER.equals(role));

        @DrawableRes int iconRes;
        if (ROLE_CREATOR.equals(role)) {
            iconRes = R.drawable.ic_role_creator;
        } else if (ROLE_RECRUITER.equals(role)) {
            iconRes = R.drawable.ic_role_recruiter;
        } else {
            iconRes = R.drawable.ic_role_learner;
        }

        ivRoleBadgeIcon.animate()
                .alpha(0f)
                .scaleX(0.8f)
                .scaleY(0.8f)
                .setDuration(110L)
                .withEndAction(() -> {
                    ivRoleBadgeIcon.setImageResource(iconRes);
                    ivRoleBadgeIcon.animate()
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(150L)
                            .start();
                })
                .start();
    }

    private void updateTrackSelectionUI(String track) {
        selectedTrack = track;
        chipTrackDirection.setSelected(TRACK_DIRECTION.equals(track));
        chipTrackCinematography.setSelected(TRACK_CINEMATOGRAPHY.equals(track));
        chipTrackEditing.setSelected(TRACK_EDITING.equals(track));
    }

    private void confirmAndNavigate() {
        String city = etCity.getText().toString().trim();
        if (TextUtils.isEmpty(city)) {
            etCity.setError(getString(R.string.pref_city_error));
            etCity.requestFocus();
            return;
        }

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_USER_ROLE, selectedRole)
                .putString(KEY_PRIMARY_TRACK, selectedTrack)
                .putString(KEY_USER_CITY, city)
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
                .replace(R.id.fragmentContainer, LoginFragment.newInstance())
                .addToBackStack("preferences")
                .commit();
    }
}
