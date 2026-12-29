package com.starframe.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Instagram-style profile viewer for StarFrame users.
 * Follow status works strictly via request -> acceptance:
 *  - "none": videos & images locked until request sent and accepted
 *  - "requested": follow request sent & user notified; waiting for acceptance
 *  - "following": accepted; full videos & images portfolio unlocked
 */
public class UserProfileFragment extends Fragment {

    private static final String ARG_NAME = "arg_name";
    private static final String ARG_ROLE = "arg_role";
    private static final String ARG_CITY = "arg_city";
    private static final String ARG_BIO = "arg_bio";
    private static final String ARG_VERIFIED = "arg_verified";
    private static final String ARG_FOLLOWERS = "arg_followers";
    private static final String ARG_LIKES = "arg_likes";

    public static final String FOLLOW_NONE = "none";
    public static final String FOLLOW_REQUESTED = "requested";
    public static final String FOLLOW_FOLLOWING = "following";

    private static class WorkItem {
        final String title;
        final String category; // VIDEO or IMAGES

        WorkItem(String title, String category) {
            this.title = title;
            this.category = category;
        }
    }

    private String userName;
    private String userRole;
    private String userCity;
    private String userBio;
    private boolean isEmailVerified;
    private int followersCount;
    private int likesCount;
    private int currentTab = 0;

    private TextView btnFollow;
    private LinearLayout cardLocked;
    private TextView tvLockedTitle;
    private TextView tvLockedSubtitle;
    private LinearLayout sectionUnlocked;
    private LinearLayout containerWorks;
    private TextView tabAll;
    private TextView tabVideos;
    private TextView tabImages;

    private final List<WorkItem> sampleWorks = Arrays.asList(
            new WorkItem("Showreel 2026", "VIDEO"),
            new WorkItem("Night Scene Frame", "IMAGES"),
            new WorkItem("Short Film Teaser", "VIDEO"),
            new WorkItem("On-Set Still", "IMAGES")
    );

    public UserProfileFragment() {
        // Required empty public constructor
    }

    public static UserProfileFragment newInstance(String name, String role, String city, String bio) {
        return newInstance(name, role, city, bio, false, 0, 0);
    }

    public static UserProfileFragment newInstance(String name, String role, String city, String bio,
                                                  boolean isEmailVerified, int followersCount, int likesCount) {
        UserProfileFragment f = new UserProfileFragment();
        Bundle args = new Bundle();
        args.putString(ARG_NAME, name);
        args.putString(ARG_ROLE, role);
        args.putString(ARG_CITY, city);
        args.putString(ARG_BIO, bio);
        args.putBoolean(ARG_VERIFIED, isEmailVerified);
        args.putInt(ARG_FOLLOWERS, followersCount);
        args.putInt(ARG_LIKES, likesCount);
        f.setArguments(args);
        return f;
    }

    public static String followStatusKey(String name) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "_");
        return "follow_status_" + slug;
    }

    public static String getFollowStatus(Context context, String name) {
        SharedPreferences prefs = context.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(followStatusKey(name), FOLLOW_NONE);
    }

    public static void setFollowStatus(Context context, String name, String status) {
        SharedPreferences prefs = context.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(followStatusKey(name), status).apply();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_user_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        userName = args != null ? args.getString(ARG_NAME, "Creator") : "Creator";
        userRole = args != null ? args.getString(ARG_ROLE, "Filmmaker") : "Filmmaker";
        userCity = args != null ? args.getString(ARG_CITY, "Chennai") : "Chennai";
        userBio = args != null ? args.getString(ARG_BIO, "StarFrame cinema creator.") : "StarFrame cinema creator.";
        isEmailVerified = args != null && args.getBoolean(ARG_VERIFIED, false);
        followersCount = args != null ? args.getInt(ARG_FOLLOWERS, 0) : 0;
        likesCount = args != null ? args.getInt(ARG_LIKES, 0) : 0;

        String verifiedTick = isEmailVerified ? " ✔" : "";
        TextView tvAvatar = view.findViewById(R.id.tvUserProfileAvatar);
        tvAvatar.setText(userName.substring(0, Math.min(2, userName.length())).toUpperCase());
        tvAvatar.setClickable(true);
        tvAvatar.setFocusable(true);
        tvAvatar.setOnClickListener(v -> showFullscreenAvatarDialog());
        ((TextView) view.findViewById(R.id.tvUserProfileName)).setText(userName + verifiedTick);
        ((TextView) view.findViewById(R.id.tvUserProfileRole)).setText(userRole + " · " + userCity);
        ((TextView) view.findViewById(R.id.tvUserProfileBio)).setText(userBio);
        ((TextView) view.findViewById(R.id.tvStatPosts)).setText(String.valueOf(sampleWorks.size()));
        ((TextView) view.findViewById(R.id.tvStatFollowers)).setText(formatCount(followersCount));
        ((TextView) view.findViewById(R.id.tvStatFollowing)).setText(formatCount(Math.max(12, followersCount / 5)));

        btnFollow = view.findViewById(R.id.btnUserProfileFollow);
        cardLocked = view.findViewById(R.id.cardProfileLocked);
        tvLockedTitle = view.findViewById(R.id.tvLockedTitle);
        tvLockedSubtitle = view.findViewById(R.id.tvLockedSubtitle);
        sectionUnlocked = view.findViewById(R.id.sectionUnlockedPortfolio);
        containerWorks = view.findViewById(R.id.containerUserWorks);
        tabAll = view.findViewById(R.id.tabUserAll);
        tabVideos = view.findViewById(R.id.tabUserVideos);
        tabImages = view.findViewById(R.id.tabUserImages);

        view.findViewById(R.id.btnUserProfileBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        btnFollow.setOnClickListener(v -> onFollowClicked());

        tabAll.setOnClickListener(v -> renderWorksTab(0));
        tabVideos.setOnClickListener(v -> renderWorksTab(1));
        tabImages.setOnClickListener(v -> renderWorksTab(2));

        syncFollowUi();
    }

    private void onFollowClicked() {
        String current = getFollowStatus(requireContext(), userName);
        if (FOLLOW_NONE.equals(current)) {
            setFollowStatus(requireContext(), userName, FOLLOW_REQUESTED);
            HomeFragment.addPendingFollowRequest(requireContext(), userName);
            Toast.makeText(
                    requireContext(),
                    "Follow request sent to " + userName + "! Notification delivered.",
                    Toast.LENGTH_LONG
            ).show();
            // TODO: Send POST /api/users/{id}/follow/ to deliver real-time push notification to target device.
        } else if (FOLLOW_REQUESTED.equals(current)) {
            setFollowStatus(requireContext(), userName, FOLLOW_NONE);
            HomeFragment.removePendingFollowRequest(requireContext(), userName);
            Toast.makeText(requireContext(), "Follow request cancelled", Toast.LENGTH_SHORT).show();
        } else {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Unfollow " + userName + "?")
                    .setMessage("Their videos and images will be locked again until they accept a new follow request.")
                    .setPositiveButton("Unfollow", (d, w) -> {
                        setFollowStatus(requireContext(), userName, FOLLOW_NONE);
                        syncFollowUi();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return;
        }
        syncFollowUi();
    }

    private void syncFollowUi() {
        String status = getFollowStatus(requireContext(), userName);

        if (FOLLOW_FOLLOWING.equals(status)) {
            btnFollow.setText("Following ✔");
            btnFollow.setBackgroundResource(R.drawable.bg_chip_white_inactive);
            btnFollow.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
            cardLocked.setVisibility(View.GONE);
            sectionUnlocked.setVisibility(View.VISIBLE);
            renderWorksTab(currentTab);
        } else if (FOLLOW_REQUESTED.equals(status)) {
            btnFollow.setText("Requested");
            btnFollow.setBackgroundResource(R.drawable.bg_chip_white_inactive);
            btnFollow.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
            cardLocked.setVisibility(View.VISIBLE);
            sectionUnlocked.setVisibility(View.GONE);
            tvLockedTitle.setText("Follow Request Pending");
            tvLockedSubtitle.setText("We notified " + userName + ". Once they accept your request, you can view their videos and images here.");
        } else {
            btnFollow.setText("Follow");
            btnFollow.setBackgroundResource(R.drawable.bg_button_royal_blue);
            btnFollow.setTextColor(Color.WHITE);
            cardLocked.setVisibility(View.VISIBLE);
            sectionUnlocked.setVisibility(View.GONE);
            tvLockedTitle.setText("This Profile is Private");
            tvLockedSubtitle.setText("Send a follow request to view " + userName + "'s videos and images. Once they accept, all their works will unlock here.");
        }
    }

    private void renderWorksTab(int index) {
        currentTab = index;
        int active = Color.parseColor("#DC2626");
        int inactive = ContextCompat.getColor(requireContext(), R.color.sf_text_muted);

        tabAll.setTextColor(index == 0 ? active : inactive);
        tabAll.setTypeface(null, index == 0 ? Typeface.BOLD : Typeface.NORMAL);
        tabVideos.setTextColor(index == 1 ? active : inactive);
        tabVideos.setTypeface(null, index == 1 ? Typeface.BOLD : Typeface.NORMAL);
        tabImages.setTextColor(index == 2 ? active : inactive);
        tabImages.setTypeface(null, index == 2 ? Typeface.BOLD : Typeface.NORMAL);

        containerWorks.removeAllViews();

        List<WorkItem> filtered = new ArrayList<>();
        for (WorkItem w : sampleWorks) {
            if (index == 0
                    || (index == 1 && "VIDEO".equals(w.category))
                    || (index == 2 && "IMAGES".equals(w.category))) {
                filtered.add(w);
            }
        }

        int gap = dp(10);
        for (int i = 0; i < filtered.size(); i += 2) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = gap;
            row.setLayoutParams(rp);

            row.addView(buildWorkBox(filtered.get(i), true, gap));
            if (i + 1 < filtered.size()) {
                row.addView(buildWorkBox(filtered.get(i + 1), false, gap));
            } else {
                View spacer = new View(requireContext());
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, 0, 1f);
                sp.leftMargin = gap / 2;
                spacer.setLayoutParams(sp);
                row.addView(spacer);
            }
            containerWorks.addView(row);
        }
    }

    private View buildWorkBox(WorkItem item, boolean isLeft, int gap) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_white_card);
        box.setElevation(dp(2));
        box.setPadding(dp(10), dp(10), dp(10), dp(12));

        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        if (isLeft) bp.rightMargin = gap / 2;
        else bp.leftMargin = gap / 2;
        box.setLayoutParams(bp);

        FrameLayout thumb = new FrameLayout(requireContext());
        thumb.setBackgroundColor("IMAGES".equals(item.category)
                ? ContextCompat.getColor(requireContext(), R.color.sf_surface_card_alt)
                : Color.parseColor("#0A0D18"));
        thumb.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(120)));

        ImageView icon = new ImageView(requireContext());
        icon.setImageResource("IMAGES".equals(item.category)
                ? R.drawable.ic_onboarding_clapperboard
                : R.drawable.ic_play_circle);
        icon.setLayoutParams(new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER));
        thumb.addView(icon);

        TextView badge = new TextView(requireContext());
        badge.setText(item.category);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(9.5f);
        badge.setTypeface(null, Typeface.BOLD);
        badge.setBackgroundResource(R.drawable.bg_crimson_pill);
        badge.setPadding(dp(8), dp(2), dp(8), dp(2));
        FrameLayout.LayoutParams badgeLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        badgeLp.setMargins(dp(6), dp(6), 0, 0);
        badge.setLayoutParams(badgeLp);
        thumb.addView(badge);

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(item.title);
        tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        tvTitle.setTextSize(13f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setSingleLine(true);
        tvTitle.setEllipsize(TextUtils.TruncateAt.END);
        tvTitle.setPadding(0, dp(8), 0, 0);

        box.addView(thumb);
        box.addView(tvTitle);
        box.setOnClickListener(v ->
                ReelViewerHelper.show(
                        requireContext(),
                        userName,
                        item.title,
                        "A cinematic " + userRole.toLowerCase() + " showcase on StarFrame.",
                        item.category,
                        "",
                        Math.max(12, likesCount / 4)
                )
        );
        return box;
    }

    private String buildProfileUrl() {
        String slug = userName.toLowerCase().replaceAll("[^a-z0-9]+", "");
        if (slug.isEmpty()) slug = "creator";
        return "https://starframe.app/u/" + slug;
    }

    private void showFullscreenAvatarDialog() {
        android.app.Dialog dialog = new android.app.Dialog(requireContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);

        FrameLayout root = new FrameLayout(requireContext());
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#E60D1224"), Color.parseColor("#F21A1F38"), Color.parseColor("#F50A0D18")}
        );
        root.setBackground(bg);
        root.setOnClickListener(v -> dialog.dismiss());

        // Large centered circular avatar
        TextView bigAvatar = new TextView(requireContext());
        bigAvatar.setText(userName.substring(0, Math.min(2, userName.length())).toUpperCase());
        bigAvatar.setTextColor(Color.WHITE);
        bigAvatar.setTextSize(82f);
        bigAvatar.setTypeface(null, Typeface.BOLD);
        bigAvatar.setGravity(Gravity.CENTER);
        bigAvatar.setBackgroundResource(R.drawable.bg_purple_glow_badge);
        FrameLayout.LayoutParams avatarLp = new FrameLayout.LayoutParams(dp(250), dp(250), Gravity.CENTER);
        avatarLp.bottomMargin = dp(40);
        bigAvatar.setLayoutParams(avatarLp);
        bigAvatar.setOnClickListener(v -> {}); // keep open when tapping image itself

        // Bottom 3 circular action buttons: Follow | Share | Copy link
        LinearLayout actionsRow = new LinearLayout(requireContext());
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams rowLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        rowLp.bottomMargin = dp(56);
        actionsRow.setLayoutParams(rowLp);

        String status = getFollowStatus(requireContext(), userName);
        String followLabel = FOLLOW_FOLLOWING.equals(status) ? "Following"
                : (FOLLOW_REQUESTED.equals(status) ? "Requested" : "Follow");

        final TextView[] followLabelHolder = new TextView[1];
        View followBtn = buildCircleAction(R.drawable.ic_person, followLabel, followLabelHolder, v -> {
            onFollowClicked();
            String updated = getFollowStatus(requireContext(), userName);
            followLabelHolder[0].setText(
                    FOLLOW_FOLLOWING.equals(updated) ? "Following"
                            : (FOLLOW_REQUESTED.equals(updated) ? "Requested" : "Follow")
            );
        });

        View shareBtn = buildCircleAction(R.drawable.ic_share, "Share", null, v -> {
            String url = buildProfileUrl();
            String playUrl = "https://play.google.com/store/apps/details?id=com.starframe.app";
            android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(
                    android.content.Intent.EXTRA_TEXT,
                    "Check out " + userName + "'s profile on StarFrame!\n\nView profile: " + url + "\nGet StarFrame App: " + playUrl
            );
            startActivity(android.content.Intent.createChooser(share, "Share Profile"));
        });

        View copyBtn = buildCircleAction(R.drawable.ic_link, "Copy link", null, v -> {
            String url = buildProfileUrl();
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("StarFrame Profile Link", url));
            }
            Toast.makeText(requireContext(), "Link copied: " + url, Toast.LENGTH_SHORT).show();
        });

        actionsRow.addView(followBtn);
        actionsRow.addView(shareBtn);
        actionsRow.addView(copyBtn);

        root.addView(bigAvatar);
        root.addView(actionsRow);
        dialog.setContentView(root);
        dialog.show();
        MainActivity.applyEdgeToEdge(dialog.getWindow(), true);
    }

    private View buildCircleAction(int iconRes, String label, TextView[] labelRef, View.OnClickListener onClick) {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(92), ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.leftMargin = dp(8);
        cp.rightMargin = dp(8);
        col.setLayoutParams(cp);

        FrameLayout circle = new FrameLayout(requireContext());
        android.graphics.drawable.GradientDrawable cd = new android.graphics.drawable.GradientDrawable();
        cd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        cd.setColor(Color.parseColor("#181D2E"));
        cd.setStroke(dp(1), Color.parseColor("#334155"));
        circle.setBackground(cd);
        circle.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(58)));

        ImageView icon = new ImageView(requireContext());
        icon.setImageResource(iconRes);
        icon.setColorFilter(Color.WHITE);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER);
        icon.setLayoutParams(ip);
        circle.addView(icon);

        TextView tv = new TextView(requireContext());
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(12.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(8), 0, 0);
        if (labelRef != null && labelRef.length > 0) {
            labelRef[0] = tv;
        }

        col.addView(circle);
        col.addView(tv);
        col.setClickable(true);
        col.setFocusable(true);
        col.setOnClickListener(onClick);
        return col;
    }

    private String formatCount(int count) {
        if (count >= 1000) {
            return String.format(java.util.Locale.US, "%.1fK", count / 1000.0);
        }
        return String.valueOf(count);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (btnFollow != null) {
            syncFollowUi();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
