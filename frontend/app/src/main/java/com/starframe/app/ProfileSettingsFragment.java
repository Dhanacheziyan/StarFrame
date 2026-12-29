package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;

/**
 * Profile Settings screen matching the Figma design.
 * Persists avatar, full name, mobile number, email, private account toggle, and bio.
 */
public class ProfileSettingsFragment extends Fragment {

    public static final String KEY_USER_MOBILE = "user_mobile";
    public static final String KEY_USER_BIO = "user_bio";
    public static final String KEY_AVATAR_URI = "user_avatar_uri";

    private ImageView ivAvatar;
    @Nullable
    private Uri selectedAvatarUri;

    private final ActivityResultLauncher<String> avatarPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isAdded()) {
                    // Copy picked photo into permanent internal app storage so it persists across restarts
                    Uri savedLocalUri = copyAvatarToInternalStorage(requireContext(), uri);
                    if (savedLocalUri != null) {
                        selectedAvatarUri = savedLocalUri;
                        ivAvatar.setImageURI(null); // force refresh if same filename overwritten
                        ivAvatar.setImageURI(savedLocalUri);
                        requireContext()
                                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                                .edit()
                                .putString(KEY_AVATAR_URI, savedLocalUri.toString())
                                .apply();
                        Toast.makeText(requireContext(), "Profile photo updated across StarFrame!", Toast.LENGTH_SHORT).show();
                        uploadAvatarToServer(savedLocalUri);
                    } else {
                        selectedAvatarUri = uri;
                        ivAvatar.setImageURI(uri);
                    }
                }
            });

    public static Uri copyAvatarToInternalStorage(Context context, Uri sourceUri) {
        try {
            java.io.File outFile = new java.io.File(context.getFilesDir(), "starframe_user_avatar.jpg");
            try (java.io.InputStream in = context.getContentResolver().openInputStream(sourceUri);
                 java.io.OutputStream out = new java.io.FileOutputStream(outFile)) {
                if (in == null) return null;
                byte[] buffer = new byte[4096];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
            }
            return Uri.fromFile(outFile);
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean loadAvatarInto(Context context, ImageView imageView) {
        if (context == null || imageView == null) return false;
        SharedPreferences prefs = context.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_AVATAR_URI, "");
        if (saved.isEmpty()) return false;
        try {
            Uri uri = Uri.parse(saved);
            imageView.setImageURI(null);
            imageView.setImageURI(uri);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            imageView.setPadding(0, 0, 0, 0);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public ProfileSettingsFragment() {
        // Required empty public constructor
    }

    public static ProfileSettingsFragment newInstance() {
        return new ProfileSettingsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);

        ivAvatar = view.findViewById(R.id.ivSettingsAvatar);
        EditText etName = view.findViewById(R.id.etSettingsName);
        EditText etMobile = view.findViewById(R.id.etSettingsMobile);
        EditText etEmail = view.findViewById(R.id.etSettingsEmail);
        EditText etBio = view.findViewById(R.id.etSettingsBio);
        SwitchCompat switchPrivate = view.findViewById(R.id.switchPrivateAccount);

        // Load existing saved profile details (synced across the entire app)
        loadAvatarInto(requireContext(), ivAvatar);
        etName.setText(prefs.getString(CreateAccountFragment.KEY_USER_NAME, ""));
        etMobile.setText(prefs.getString(KEY_USER_MOBILE, ""));
        etEmail.setText(prefs.getString(LoginFragment.KEY_USER_EMAIL, ""));
        etBio.setText(prefs.getString(KEY_USER_BIO, ""));
        boolean isPrivate = !prefs.getBoolean(ProfileFragment.KEY_PROFILE_PUBLIC, true);
        switchPrivate.setChecked(isPrivate);

        view.findViewById(R.id.btnProfileSettingsBack).setOnClickListener(v -> navigateBackOrHome());

        view.findViewById(R.id.btnProfileSettingsMenu).setOnClickListener(v -> {
            String currentName = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "creator");
            android.widget.PopupMenu menu = new android.widget.PopupMenu(requireContext(), v);
            menu.getMenu().add(0, 1, 0, "Copy Profile Link");
            menu.getMenu().add(0, 2, 1, "Settings");
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    String slug = currentName.toLowerCase().replaceAll("[^a-z0-9]+", "");
                    if (slug.isEmpty()) slug = "creator";
                    String webUrl = "https://starframe.app/u/" + slug;
                    android.content.ClipboardManager cm = (android.content.ClipboardManager)
                            requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("StarFrame Profile Link", webUrl));
                    }
                    Toast.makeText(requireContext(), "Link copied: " + webUrl, Toast.LENGTH_SHORT).show();
                    return true;
                } else if (item.getItemId() == 2) {
                    requireActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                    android.R.anim.fade_in, android.R.anim.fade_out)
                            .replace(R.id.fragmentContainer, SettingsFragment.newInstance())
                            .addToBackStack("profile_settings")
                            .commit();
                    return true;
                }
                return false;
            });
            menu.show();
        });

        view.findViewById(R.id.frameEditAvatar).setOnClickListener(v ->
                avatarPicker.launch("image/*")
        );

        view.findViewById(R.id.btnSaveProfileChanges).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String mobile = etMobile.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String bio = etBio.getText().toString().trim();

            SharedPreferences.Editor editor = prefs.edit();
            if (!TextUtils.isEmpty(name)) {
                editor.putString(CreateAccountFragment.KEY_USER_NAME, name);
            }
            editor.putString(KEY_USER_MOBILE, mobile);
            if (!TextUtils.isEmpty(email)) {
                editor.putString(LoginFragment.KEY_USER_EMAIL, email);
            }
            editor.putString(KEY_USER_BIO, bio);
            editor.putBoolean(ProfileFragment.KEY_PROFILE_PUBLIC, !switchPrivate.isChecked());
            if (selectedAvatarUri != null) {
                editor.putString(KEY_AVATAR_URI, selectedAvatarUri.toString());
            }
            editor.apply();

            Toast.makeText(requireContext(), "Profile changes saved!", Toast.LENGTH_SHORT).show();
            navigateBackOrHome();
        });
    }

    private void uploadAvatarToServer(Uri fileUri) {
        if (fileUri == null || fileUri.getPath() == null) return;
        java.io.File file = new java.io.File(fileUri.getPath());
        if (!file.exists()) return;

        okhttp3.RequestBody reqFile = okhttp3.RequestBody.create(
                okhttp3.MediaType.parse("image/jpeg"), file);
        okhttp3.MultipartBody.Part part = okhttp3.MultipartBody.Part.createFormData(
                "avatar", file.getName(), reqFile);

        com.starframe.app.network.ApiClient.getService(requireContext())
                .uploadAvatar(part)
                .enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
                    @Override
                    public void onResponse(@NonNull retrofit2.Call<com.google.gson.JsonObject> call,
                                           @NonNull retrofit2.Response<com.google.gson.JsonObject> response) {
                        // Avatar synced to server for multi-device visibility
                    }

                    @Override
                    public void onFailure(@NonNull retrofit2.Call<com.google.gson.JsonObject> call,
                                          @NonNull Throwable t) {
                        // Local copy remains saved and visible offline
                    }
                });
    }

    private void navigateBackOrHome() {
        if (requireActivity().getSupportFragmentManager().getBackStackEntryCount() > 0) {
            requireActivity().getSupportFragmentManager().popBackStack();
        } else if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).switchRootTab(HomeFragment.newInstance());
        }
    }
}
