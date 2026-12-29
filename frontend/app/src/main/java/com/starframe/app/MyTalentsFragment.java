package com.starframe.app;

import android.content.Context;
import android.content.Intent;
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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * My Talents portfolio showcase screen matching the clean white + royal blue Figma UI.
 * Uploads (Video, Shorts, Images) are filtered cleanly across Showcase / Videos / Gallery
 * and tagged as visible to all followers.
 */
public class MyTalentsFragment extends Fragment {

    private TextView tabShowcase;
    private TextView tabVideos;
    private TextView tabGallery;
    private LinearLayout containerItems;
    private int currentTab = 0;

    public MyTalentsFragment() {
        // Required empty public constructor
    }

    public static MyTalentsFragment newInstance() {
        return new MyTalentsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_my_talents, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String name = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "Dhanacheziyan");
        ((TextView) view.findViewById(R.id.tvTalentsName)).setText(name);
        ProfileSettingsFragment.loadAvatarInto(requireContext(), view.findViewById(R.id.ivTalentsAvatar));

        tabShowcase = view.findViewById(R.id.tabShowcase);
        tabVideos = view.findViewById(R.id.tabVideos);
        tabGallery = view.findViewById(R.id.tabGallery);
        containerItems = view.findViewById(R.id.containerTalentsItems);

        view.findViewById(R.id.btnTalentsBack).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(HomeFragment.newInstance());
            }
        });
        view.findViewById(R.id.btnUploadWork).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                                android.R.anim.fade_in, android.R.anim.fade_out)
                        .replace(R.id.fragmentContainer, UploadWorkFragment.newInstance())
                        .addToBackStack("talents")
                        .commit()
        );
        view.findViewById(R.id.btnShareProfile).setOnClickListener(v -> {
            String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "");
            if (slug.isEmpty()) slug = "creator";
            String webUrl = "https://starframe.app/u/" + slug;
            String playUrl = "https://play.google.com/store/apps/details?id=com.starframe.app";
            String shareText = "Check out " + name + "'s filmmaking profile on StarFrame!\n\n"
                    + "View on Web (login to view): " + webUrl + "\n"
                    + "Get the StarFrame App: " + playUrl;
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, shareText);
            startActivity(Intent.createChooser(share, "Share Profile"));
        });

        tabShowcase.setOnClickListener(v -> selectTab(0));
        tabVideos.setOnClickListener(v -> selectTab(1));
        tabGallery.setOnClickListener(v -> selectTab(2));

        selectTab(currentTab);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            ProfileSettingsFragment.loadAvatarInto(requireContext(), getView().findViewById(R.id.ivTalentsAvatar));
        }
        if (containerItems != null) {
            selectTab(currentTab);
        }
    }

    private void selectTab(int index) {
        currentTab = index;
        int active = Color.parseColor("#DC2626");
        int inactive = ContextCompat.getColor(requireContext(), R.color.sf_text_muted);

        tabShowcase.setTextColor(index == 0 ? active : inactive);
        tabShowcase.setTypeface(null, index == 0 ? Typeface.BOLD : Typeface.NORMAL);
        tabVideos.setTextColor(index == 1 ? active : inactive);
        tabVideos.setTypeface(null, index == 1 ? Typeface.BOLD : Typeface.NORMAL);
        tabGallery.setTextColor(index == 2 ? active : inactive);
        tabGallery.setTypeface(null, index == 2 ? Typeface.BOLD : Typeface.NORMAL);

        containerItems.removeAllViews();

        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);

        try {
            // Strictly show real user-uploaded Videos, Shorts & Images from + Upload Work
            JSONArray arr = new JSONArray(prefs.getString(UploadWorkFragment.KEY_MY_TALENTS_UPLOADS, "[]"));
            java.util.List<JSONObject> filtered = new java.util.ArrayList<>();

            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject obj = arr.getJSONObject(i);
                String category = obj.optString("category", inferCategory(obj.optString("track", "")));
                boolean include = (index == 0)
                        || (index == 1 && ("VIDEO".equalsIgnoreCase(category) || "SHORTS".equalsIgnoreCase(category)))
                        || (index == 2 && "IMAGES".equalsIgnoreCase(category));
                if (include) {
                    filtered.add(obj);
                }
            }

            // Render as crisp 2-column square portfolio boxes
            int gap = dp(10);
            for (int i = 0; i < filtered.size(); i += 2) {
                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rp.bottomMargin = gap;
                row.setLayoutParams(rp);

                row.addView(buildGridBox(filtered.get(i), true, gap));
                if (i + 1 < filtered.size()) {
                    row.addView(buildGridBox(filtered.get(i + 1), false, gap));
                } else {
                    View spacer = new View(requireContext());
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, 0, 1f);
                    sp.leftMargin = gap / 2;
                    spacer.setLayoutParams(sp);
                    row.addView(spacer);
                }

                containerItems.addView(row);
            }
        } catch (JSONException ignored) {
            // Safe fallback
        }
    }

    private View buildGridBox(JSONObject obj, boolean isLeft, int gap) {
        String category = obj.optString("category", inferCategory(obj.optString("track", "")));
        String titleText = obj.optString("title", obj.optString("track", "Upload"));
        String summaryText = obj.optString("summary", "");
        String mediaUriStr = obj.optString("mediaUri", "");

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_white_card);
        box.setElevation(dp(2));
        box.setClickable(true);
        box.setFocusable(true);
        box.setPadding(dp(10), dp(10), dp(10), dp(12));

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (isLeft) {
            bp.rightMargin = gap / 2;
        } else {
            bp.leftMargin = gap / 2;
        }
        box.setLayoutParams(bp);

        // Visual thumbnail box
        android.widget.FrameLayout thumbFrame = new android.widget.FrameLayout(requireContext());
        thumbFrame.setBackgroundColor("IMAGES".equalsIgnoreCase(category)
                ? ContextCompat.getColor(requireContext(), R.color.sf_surface_card_alt)
                : Color.parseColor("#0A0D18"));
        thumbFrame.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(126)));

        if ("IMAGES".equalsIgnoreCase(category) && !mediaUriStr.isEmpty()) {
            android.widget.ImageView iv = new android.widget.ImageView(requireContext());
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            try {
                iv.setImageURI(android.net.Uri.parse(mediaUriStr));
            } catch (Exception ignored) {}
            thumbFrame.addView(iv);
        } else {
            android.widget.ImageView icon = new android.widget.ImageView(requireContext());
            icon.setImageResource("IMAGES".equalsIgnoreCase(category)
                    ? R.drawable.ic_onboarding_clapperboard
                    : R.drawable.ic_play_circle);
            android.widget.FrameLayout.LayoutParams ip = new android.widget.FrameLayout.LayoutParams(dp(36), dp(36), Gravity.CENTER);
            icon.setLayoutParams(ip);
            thumbFrame.addView(icon);
        }

        // Category pill overlaid at top-left
        TextView badge = new TextView(requireContext());
        badge.setText(category.toUpperCase());
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(9.5f);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setBackgroundResource(R.drawable.bg_crimson_pill);
        badge.setPadding(dp(8), dp(2), dp(8), dp(2));
        android.widget.FrameLayout.LayoutParams badgeLp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        badgeLp.setMargins(dp(6), dp(6), 0, 0);
        badge.setLayoutParams(badgeLp);
        thumbFrame.addView(badge);

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(titleText);
        tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        tvTitle.setTextSize(13f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setSingleLine(true);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvTitle.setPadding(0, dp(8), 0, 0);

        TextView tvMeta = new TextView(requireContext());
        tvMeta.setText("Followers visible");
        tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
        tvMeta.setTextSize(10.5f);
        tvMeta.setPadding(0, dp(2), 0, 0);

        box.addView(thumbFrame);
        box.addView(tvTitle);
        box.addView(tvMeta);

        box.setOnClickListener(v -> {
            String author = obj.optString("author", "Creator");
            ReelViewerHelper.show(
                    requireContext(),
                    author,
                    titleText,
                    summaryText,
                    category,
                    mediaUriStr,
                    0
            );
        });

        return box;
    }

    private String inferCategory(String track) {
        String lower = track.toLowerCase();
        if (lower.contains("image")) return "IMAGES";
        if (lower.contains("short")) return "SHORTS";
        return "VIDEO";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
