package com.starframe.app;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.starframe.app.network.ApiClient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Find Professionals screen polished 1-to-1 with the Figma design:
 * - Dark navy -> royal blue gradient header
 * - Floating pill search bar with live filtering
 * - Interactive blush-active / white-inactive filter chips
 * - CineAI Picks horizontal cards with sparkle badge & crimson Follow buttons
 * - Top Professionals vertical white cards with royal blue Follow buttons
 */
public class FindProfessionalsFragment extends Fragment {

    private static class Pro {
        final int userId;
        final String username;
        final String city;
        final String name;
        final String role;
        final String category;
        final boolean hasPhoto;
        final boolean emailVerified;
        final int followersCount;
        final int likesCount;

        Pro(String name, String role, String category, boolean hasPhoto,
            boolean emailVerified, int followersCount, int likesCount) {
            this(0, name.toLowerCase().replace(" ", ""), "Chennai", name, role, category, hasPhoto, emailVerified, followersCount, likesCount);
        }

        Pro(int userId, String username, String city, String name, String role, String category,
            boolean hasPhoto, boolean emailVerified, int followersCount, int likesCount) {
            this.userId = userId;
            this.username = username;
            this.city = city;
            this.name = name;
            this.role = role;
            this.category = category;
            this.hasPhoto = hasPhoto;
            this.emailVerified = emailVerified;
            this.followersCount = followersCount;
            this.likesCount = likesCount;
        }

        int popularityScore() {
            return followersCount + likesCount;
        }
    }

    private final List<Pro> allUsers = new ArrayList<>();
    private LinearLayout containerPicks;
    private LinearLayout containerTop;
    private String activeFilter = "All";
    private String searchQuery = "";

    private TextView chipAll;
    private TextView chipDirectors;
    private TextView chipActors;
    private TextView chipDops;

    public FindProfessionalsFragment() {
        // Required empty public constructor
    }

    public static FindProfessionalsFragment newInstance() {
        return new FindProfessionalsFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_find_professionals, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnFindBack).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(HomeFragment.newInstance());
            }
        });

        chipAll = view.findViewById(R.id.chipAll);
        chipDirectors = view.findViewById(R.id.chipDirectors);
        chipActors = view.findViewById(R.id.chipActors);
        chipDops = view.findViewById(R.id.chipDops);

        chipAll.setOnClickListener(v -> setFilter("All"));
        chipDirectors.setOnClickListener(v -> setFilter("Directors"));
        chipActors.setOnClickListener(v -> setFilter("Actors"));
        chipDops.setOnClickListener(v -> setFilter("DOPs"));

        EditText etSearch = view.findViewById(R.id.etSearchProfessionals);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                renderTopProfessionals();
                fetchLiveUsers(searchQuery);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        if (allUsers.isEmpty()) {
            allUsers.add(new Pro("vijay", "Director", "Directors", true, true, 1850, 4200));
            allUsers.add(new Pro("ashwin", "Music Director", "All", true, true, 1420, 3100));
            allUsers.add(new Pro("meera", "DOP", "DOPs", true, true, 1290, 2900));
            allUsers.add(new Pro("karthik", "Actor", "Actors", true, true, 1180, 2600));
            allUsers.add(new Pro("sriram", "Music Composer", "All", true, true, 840, 1750));
            allUsers.add(new Pro("dhanush", "DOP", "DOPs", true, false, 620, 1100));
            allUsers.add(new Pro("narendran", "Editor", "All", false, false, 310, 480));
        }

        // Seed one already-following profile once so the user can preview an unlocked profile immediately
        android.content.SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, android.content.Context.MODE_PRIVATE);
        if (!prefs.getBoolean("seeded_following_vijay", false)) {
            UserProfileFragment.setFollowStatus(requireContext(), "vijay", UserProfileFragment.FOLLOW_FOLLOWING);
            prefs.edit().putBoolean("seeded_following_vijay", true).apply();
        }

        containerPicks = view.findViewById(R.id.containerCineAiPicks);
        containerTop = view.findViewById(R.id.containerTopProfessionals);
        renderCineAiPicks();
        renderTopProfessionals();
        fetchLiveUsers("");
    }

    private void fetchLiveUsers(String query) {
        if (!isAdded()) return;
        ApiClient.getService(requireContext()).searchUsers(query).enqueue(new Callback<JsonArray>() {
            @Override
            public void onResponse(@NonNull Call<JsonArray> call, @NonNull Response<JsonArray> response) {
                if (!isAdded() || !response.isSuccessful() || response.body() == null) return;
                Set<String> existing = new HashSet<>();
                for (Pro p : allUsers) {
                    existing.add(p.username.toLowerCase());
                }
                boolean added = false;
                for (JsonElement el : response.body()) {
                    if (!el.isJsonObject()) continue;
                    JsonObject obj = el.getAsJsonObject();
                    String name = obj.has("name") && !obj.get("name").isJsonNull()
                            ? obj.get("name").getAsString() : "";
                    String username = obj.has("username") && !obj.get("username").isJsonNull()
                            ? obj.get("username").getAsString() : name.toLowerCase();
                    int userId = obj.has("id") ? obj.get("id").getAsInt() : 0;
                    String city = obj.has("city") && !obj.get("city").isJsonNull()
                            ? obj.get("city").getAsString() : "Chennai";
                    if (name.isEmpty() || existing.contains(username.toLowerCase())) continue;
                    String role = obj.has("role") && !obj.get("role").isJsonNull()
                            ? obj.get("role").getAsString() : "Creator";
                    String rl = role.toLowerCase();
                    String cat = rl.contains("director") ? "Directors"
                            : rl.contains("actor") ? "Actors"
                            : (rl.contains("dop") || rl.contains("cinema")) ? "DOPs" : "All";
                    boolean verified = obj.has("is_email_verified") && obj.get("is_email_verified").getAsBoolean();
                    int followers = obj.has("followers_count") ? obj.get("followers_count").getAsInt() : 0;
                    int likes = obj.has("likes_count") ? obj.get("likes_count").getAsInt() : 0;
                    allUsers.add(0, new Pro(userId, username, city, name, role, cat, false, verified, followers, likes));
                    existing.add(username.toLowerCase());
                    added = true;
                }
                if (added) {
                    renderCineAiPicks();
                    renderTopProfessionals();
                }
            }

            @Override
            public void onFailure(@NonNull Call<JsonArray> call, @NonNull Throwable t) {
                // Keep offline list when server is unreachable
            }
        });
    }

    private void setFilter(String filter) {
        activeFilter = filter;
        styleChip(chipAll, "All".equals(filter));
        styleChip(chipDirectors, "Directors".equals(filter));
        styleChip(chipActors, "Actors".equals(filter));
        styleChip(chipDops, "DOPs".equals(filter));
        renderCineAiPicks();
        renderTopProfessionals();
    }

    private void renderCineAiPicks() {
        containerPicks.removeAllViews();
        List<Pro> ranked = new ArrayList<>();
        for (Pro p : allUsers) {
            boolean matchesRole = "All".equals(activeFilter)
                    || p.category.equalsIgnoreCase(activeFilter)
                    || p.role.toLowerCase().contains(activeFilter.toLowerCase().replace("s", ""));
            if (matchesRole && p.emailVerified) {
                ranked.add(p);
            }
        }
        // Rank CineAI Picks strictly by real engagement: followers + likes
        java.util.Collections.sort(ranked, (a, b) -> Integer.compare(b.popularityScore(), a.popularityScore()));

        int maxPicks = Math.min(5, ranked.size());
        for (int i = 0; i < maxPicks; i++) {
            addPickCard(containerPicks, ranked.get(i));
        }
    }

    private void styleChip(TextView chip, boolean active) {
        chip.setBackgroundResource(active ? R.drawable.bg_chip_blush_active : R.drawable.bg_chip_white_inactive);
        chip.setTextColor(active ? Color.parseColor("#DC2626") : ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        chip.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
    }

    private void addPickCard(LinearLayout parent, Pro pro) {
        FrameLayout cardFrame = new FrameLayout(requireContext());
        cardFrame.setBackgroundResource(R.drawable.bg_white_card);
        cardFrame.setElevation(dp(2));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(156), ViewGroup.LayoutParams.WRAP_CONTENT);
        fp.rightMargin = dp(12);
        fp.bottomMargin = dp(4);
        cardFrame.setLayoutParams(fp);

        // Top-right red sparkle badge
        ImageView sparkle = new ImageView(requireContext());
        sparkle.setImageResource(R.drawable.ic_cineai_sparkle);
        sparkle.setColorFilter(Color.parseColor("#DC2626"));
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.TOP | Gravity.END);
        sp.setMargins(0, dp(10), dp(10), 0);
        sparkle.setLayoutParams(sp);

        LinearLayout inner = new LinearLayout(requireContext());
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setGravity(Gravity.CENTER_HORIZONTAL);
        inner.setPadding(dp(14), dp(16), dp(14), dp(14));

        TextView avatar = new TextView(requireContext());
        avatar.setText(pro.name.substring(0, Math.min(2, pro.name.length())).toUpperCase());
        avatar.setTextColor(Color.WHITE);
        avatar.setTextSize(16f);
        avatar.setTypeface(null, Typeface.BOLD);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackgroundResource(R.drawable.bg_purple_glow_badge);
        avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(58), dp(58)));

        TextView tvName = new TextView(requireContext());
        tvName.setText(pro.name + (pro.emailVerified ? " ✔" : ""));
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        tvName.setTextSize(14f);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setPadding(0, dp(10), 0, 0);

        TextView tvRole = new TextView(requireContext());
        tvRole.setText(pro.role);
        tvRole.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
        tvRole.setTextSize(11.5f);
        tvRole.setPadding(0, dp(2), 0, 0);

        TextView tvStats = new TextView(requireContext());
        tvStats.setText(formatCount(pro.followersCount) + " followers · " + formatCount(pro.likesCount) + " likes");
        tvStats.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
        tvStats.setTextSize(10f);
        tvStats.setPadding(0, dp(3), 0, dp(10));

        String status = UserProfileFragment.getFollowStatus(requireContext(), pro.name);
        TextView btnFollow = new TextView(requireContext());
        applyFollowButtonStyle(btnFollow, status, true);
        btnFollow.setTextSize(12.5f);
        btnFollow.setTypeface(null, Typeface.BOLD);
        btnFollow.setGravity(Gravity.CENTER);
        btnFollow.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34)));
        btnFollow.setOnClickListener(v -> {
            String cur = UserProfileFragment.getFollowStatus(requireContext(), pro.name);
            if (UserProfileFragment.FOLLOW_NONE.equals(cur)) {
                UserProfileFragment.setFollowStatus(requireContext(), pro.name, UserProfileFragment.FOLLOW_REQUESTED);
                HomeFragment.addPendingFollowRequest(requireContext(), pro.name);
                applyFollowButtonStyle(btnFollow, UserProfileFragment.FOLLOW_REQUESTED, true);
                Toast.makeText(requireContext(), "Follow request sent to " + pro.name + "! They will be notified.", Toast.LENGTH_LONG).show();
            } else if (UserProfileFragment.FOLLOW_REQUESTED.equals(cur)) {
                UserProfileFragment.setFollowStatus(requireContext(), pro.name, UserProfileFragment.FOLLOW_NONE);
                HomeFragment.removePendingFollowRequest(requireContext(), pro.name);
                applyFollowButtonStyle(btnFollow, UserProfileFragment.FOLLOW_NONE, true);
                Toast.makeText(requireContext(), "Request cancelled", Toast.LENGTH_SHORT).show();
            } else {
                openUserProfile(pro);
            }
        });

        cardFrame.setClickable(true);
        cardFrame.setFocusable(true);
        cardFrame.setOnClickListener(v -> openUserProfile(pro));

        inner.addView(avatar);
        inner.addView(tvName);
        inner.addView(tvRole);
        inner.addView(tvStats);
        inner.addView(btnFollow);

        cardFrame.addView(inner);
        cardFrame.addView(sparkle);
        parent.addView(cardFrame);
    }

    private void renderTopProfessionals() {
        containerTop.removeAllViews();

        List<Pro> sortedUsers = new ArrayList<>(allUsers);
        java.util.Collections.sort(sortedUsers, (a, b) -> Integer.compare(b.popularityScore(), a.popularityScore()));

        for (Pro pro : sortedUsers) {
            boolean matchesChip = "All".equals(activeFilter)
                    || pro.category.equalsIgnoreCase(activeFilter)
                    || pro.role.toLowerCase().contains(activeFilter.toLowerCase().replace("s", ""));
            String cleanQuery = searchQuery.startsWith("@") ? searchQuery.substring(1) : searchQuery;
            boolean matchesQuery = cleanQuery.isEmpty()
                    || pro.name.toLowerCase().contains(cleanQuery)
                    || pro.username.toLowerCase().contains(cleanQuery)
                    || pro.role.toLowerCase().contains(cleanQuery)
                    || pro.city.toLowerCase().contains(cleanQuery);

            if (!matchesChip || !matchesQuery) {
                continue;
            }

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_white_card);
            row.setElevation(dp(1));
            row.setPadding(dp(12), dp(12), dp(14), dp(12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            row.setLayoutParams(lp);

            TextView avatar = new TextView(requireContext());
            avatar.setText(pro.hasPhoto ? pro.name.substring(0, Math.min(2, pro.name.length())).toUpperCase() : "");
            avatar.setTextColor(Color.WHITE);
            avatar.setTextSize(14f);
            avatar.setTypeface(null, Typeface.BOLD);
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackgroundResource(pro.hasPhoto ? R.drawable.bg_purple_glow_badge : R.drawable.bg_chip_white_inactive);
            if (!pro.hasPhoto) {
                avatar.setBackgroundColor(Color.parseColor("#CBD5E1"));
            }
            avatar.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));

            LinearLayout info = new LinearLayout(requireContext());
            info.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ip.leftMargin = dp(12);
            info.setLayoutParams(ip);

            TextView tvName = new TextView(requireContext());
            tvName.setText(pro.name + (pro.emailVerified ? " ✔" : ""));
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
            tvName.setTextSize(14.5f);
            tvName.setTypeface(null, Typeface.BOLD);

            TextView tvRole = new TextView(requireContext());
            tvRole.setText("@" + pro.username + " · " + pro.role + " · " + pro.city + " · " + formatCount(pro.followersCount) + " followers");
            tvRole.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            tvRole.setTextSize(11.5f);
            tvRole.setPadding(0, dp(2), 0, 0);

            info.addView(tvName);
            info.addView(tvRole);

            String status = UserProfileFragment.getFollowStatus(requireContext(), pro.name);
            TextView btnFollow = new TextView(requireContext());
            applyFollowButtonStyle(btnFollow, status, false);
            btnFollow.setTextSize(12f);
            btnFollow.setTypeface(null, Typeface.BOLD);
            btnFollow.setGravity(Gravity.CENTER);
            btnFollow.setLayoutParams(new LinearLayout.LayoutParams(dp(92), dp(34)));
            btnFollow.setOnClickListener(v -> {
                String cur = UserProfileFragment.getFollowStatus(requireContext(), pro.name);
                if (UserProfileFragment.FOLLOW_NONE.equals(cur)) {
                    UserProfileFragment.setFollowStatus(requireContext(), pro.name, UserProfileFragment.FOLLOW_REQUESTED);
                    HomeFragment.addPendingFollowRequest(requireContext(), pro.name);
                    applyFollowButtonStyle(btnFollow, UserProfileFragment.FOLLOW_REQUESTED, false);
                    sendServerFollowRequest(pro, true);
                    Toast.makeText(requireContext(), "Follow request sent to @" + pro.username + "!", Toast.LENGTH_LONG).show();
                } else if (UserProfileFragment.FOLLOW_REQUESTED.equals(cur)) {
                    UserProfileFragment.setFollowStatus(requireContext(), pro.name, UserProfileFragment.FOLLOW_NONE);
                    HomeFragment.removePendingFollowRequest(requireContext(), pro.name);
                    applyFollowButtonStyle(btnFollow, UserProfileFragment.FOLLOW_NONE, false);
                    sendServerFollowRequest(pro, false);
                    Toast.makeText(requireContext(), "Request cancelled", Toast.LENGTH_SHORT).show();
                } else {
                    openUserProfile(pro);
                }
            });

            row.setClickable(true);
            row.setFocusable(true);
            row.setOnClickListener(v -> openUserProfile(pro));

            row.addView(avatar);
            row.addView(info);
            row.addView(btnFollow);
            containerTop.addView(row);
        }
    }

    private void sendServerFollowRequest(Pro pro, boolean send) {
        if (!isAdded() || pro.userId <= 0) return;
        ApiClient.getService(requireContext()).sendOrCancelFollowRequest(pro.userId)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call, @NonNull Response<JsonObject> response) {
                        // Server saved FollowRequest + AppNotification (+ FCM push if configured)
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        // Offline fallback already saved locally
                    }
                });
    }

    private String formatCount(int count) {
        if (count >= 1000) {
            return String.format(java.util.Locale.US, "%.1fK", count / 1000.0);
        }
        return String.valueOf(count);
    }

    private void applyFollowButtonStyle(TextView btn, String status, boolean crimsonDefault) {
        if (UserProfileFragment.FOLLOW_FOLLOWING.equals(status)) {
            btn.setText("Following");
            btn.setBackgroundResource(R.drawable.bg_chip_white_inactive);
            btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        } else if (UserProfileFragment.FOLLOW_REQUESTED.equals(status)) {
            btn.setText("Requested");
            btn.setBackgroundResource(R.drawable.bg_chip_white_inactive);
            btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
        } else {
            btn.setText("Follow");
            btn.setBackgroundResource(crimsonDefault ? R.drawable.bg_crimson_pill : R.drawable.bg_button_royal_blue);
            btn.setTextColor(Color.WHITE);
        }
    }

    private void openUserProfile(Pro pro) {
        String bio = "StarFrame " + pro.role + " passionate about cinematic storytelling and original projects.";
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out,
                        android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(
                        R.id.fragmentContainer,
                        UserProfileFragment.newInstance(
                                pro.name,
                                pro.role,
                                "Chennai",
                                bio,
                                pro.emailVerified,
                                pro.followersCount,
                                pro.likesCount
                        )
                )
                .addToBackStack("find_pros")
                .commit();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
