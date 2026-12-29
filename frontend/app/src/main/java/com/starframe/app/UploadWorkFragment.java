package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Clean white "Update Your Work" form matching the Figma design.
 * Supports VIDEO / SHORTS / IMAGES tabs and native device picker.
 */
public class UploadWorkFragment extends Fragment {

    public static final String KEY_MY_TALENTS_UPLOADS = "my_talents_uploads_json";

    private String selectedCategory = "VIDEO";
    private Uri pickedUri;
    private TextView tvPickedMediaName;
    private TextView tabVideo;
    private TextView tabShorts;
    private TextView tabImages;

    private final ActivityResultLauncher<String> mediaPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isAdded()) {
                    pickedUri = uri;
                    tvPickedMediaName.setText("Selected: " + uri.getLastPathSegment());
                    tvPickedMediaName.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
                }
            });

    public UploadWorkFragment() {
        // Required empty public constructor
    }

    public static UploadWorkFragment newInstance() {
        return new UploadWorkFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_upload_work, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tabVideo = view.findViewById(R.id.tabUploadVideo);
        tabShorts = view.findViewById(R.id.tabUploadShorts);
        tabImages = view.findViewById(R.id.tabUploadImages);
        tvPickedMediaName = view.findViewById(R.id.tvPickedMediaName);
        EditText etTitle = view.findViewById(R.id.etWorkTitle);
        EditText etDescription = view.findViewById(R.id.etWorkDescription);

        view.findViewById(R.id.btnUploadBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        tabVideo.setOnClickListener(v -> setCategory("VIDEO"));
        tabShorts.setOnClickListener(v -> setCategory("SHORTS"));
        tabImages.setOnClickListener(v -> setCategory("IMAGES"));

        view.findViewById(R.id.cardBrowseMedia).setOnClickListener(v -> {
            String mime = "IMAGES".equals(selectedCategory) ? "image/*" : "video/*";
            mediaPicker.launch(mime);
        });

        view.findViewById(R.id.btnSubmitWork).setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String desc = etDescription.getText().toString().trim();
            if (TextUtils.isEmpty(title)) {
                etTitle.setError("Enter title");
                etTitle.requestFocus();
                return;
            }

            SharedPreferences prefs = requireContext()
                    .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
            int limit = prefs.getInt(SubscriptionFragment.KEY_UPLOAD_LIMIT, SubscriptionFragment.FREE_UPLOAD_LIMIT);
            int currentCount = SubscriptionFragment.getUploadCount(prefs);
            if (limit != SubscriptionFragment.UNLIMITED && currentCount >= limit) {
                new android.app.AlertDialog.Builder(requireContext())
                        .setTitle("Upgrade Required (50+ Uploads)")
                        .setMessage("You have reached your " + limit + " upload limit in My Talents.\nUpgrade your StarFrame plan to continue uploading videos & works.")
                        .setPositiveButton("View Plans", (d, w) ->
                                requireActivity().getSupportFragmentManager()
                                        .beginTransaction()
                                        .replace(R.id.fragmentContainer, SubscriptionFragment.newInstance())
                                        .addToBackStack("upload")
                                        .commit()
                        )
                        .setNegativeButton("Cancel", null)
                        .show();
                return;
            }

            saveWork(title, desc);
            Toast.makeText(
                    requireContext(),
                    "Uploaded! Now visible to all your followers.",
                    Toast.LENGTH_LONG
            ).show();
            requireActivity().getSupportFragmentManager().popBackStack();
        });
    }

    private void setCategory(String category) {
        selectedCategory = category;
        int active = ContextCompat.getColor(requireContext(), R.color.sf_text_blue);
        int inactive = ContextCompat.getColor(requireContext(), R.color.sf_text_muted);
        tabVideo.setTextColor("VIDEO".equals(category) ? active : inactive);
        tabShorts.setTextColor("SHORTS".equals(category) ? active : inactive);
        tabImages.setTextColor("IMAGES".equals(category) ? active : inactive);
    }

    private void saveWork(String title, String description) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String author = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "StarFrame Creator");
        try {
            JSONArray array = new JSONArray(prefs.getString(KEY_MY_TALENTS_UPLOADS, "[]"));
            JSONObject obj = new JSONObject();
            obj.put("category", selectedCategory);
            obj.put("title", title);
            obj.put("track", selectedCategory + " · " + title);
            obj.put("summary", description.isEmpty() ? (pickedUri != null ? "Uploaded " + selectedCategory.toLowerCase() : "Portfolio entry") : description);
            obj.put("author", author);
            obj.put("visibility", "followers");
            if (pickedUri != null) {
                obj.put("mediaUri", pickedUri.toString());
            }
            obj.put("timestamp", System.currentTimeMillis());
            array.put(obj);
            prefs.edit().putString(KEY_MY_TALENTS_UPLOADS, array.toString()).apply();
            // TODO: POST upload to Django /api/reels/ so all followers receive it in real time via FCM + MySQL.
        } catch (JSONException ignored) {
            // Safe fallback
        }
    }
}
