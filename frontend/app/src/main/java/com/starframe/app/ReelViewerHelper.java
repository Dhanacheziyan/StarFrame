package com.starframe.app;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

/**
 * Full-screen Instagram Reels-style viewer for user-uploaded videos and images.
 * Features tap-to-play/pause (ExoPlayer when a real mediaUri is provided),
 * persistent real like count toggle, share sheet, and credits overlay.
 */
public final class ReelViewerHelper {

    private ReelViewerHelper() {}

    public static void show(Context context,
                            String creatorName,
                            String title,
                            String caption,
                            String category,
                            String mediaUriStr,
                            int baseLikeCount) {
        Dialog dialog = new Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen);

        SharedPreferences prefs = context.getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String likeKey = "liked_" + (creatorName + "_" + title).toLowerCase().replaceAll("[^a-z0-9]+", "_");
        String countKey = "like_count_" + (creatorName + "_" + title).toLowerCase().replaceAll("[^a-z0-9]+", "_");

        final boolean[] isLiked = {prefs.getBoolean(likeKey, false)};
        final int[] likeCount = {prefs.getInt(countKey, baseLikeCount)};
        final boolean[] isPlaying = {true};
        final boolean isVideo = !"IMAGES".equalsIgnoreCase(category);
        final ExoPlayer[] playerRef = {null};

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Color.parseColor("#05070E"));

        // Media layer (ExoPlayer for real video URIs, ImageView for images, cinematic stage for previews)
        ImageView centerStateIcon = new ImageView(context);
        centerStateIcon.setImageResource(R.drawable.ic_play_circle);
        centerStateIcon.setAlpha(0f);
        FrameLayout.LayoutParams stateLp = new FrameLayout.LayoutParams(dp(context, 76), dp(context, 76), Gravity.CENTER);
        centerStateIcon.setLayoutParams(stateLp);

        if (isVideo && mediaUriStr != null && !mediaUriStr.trim().isEmpty()) {
            PlayerView playerView = new PlayerView(context);
            playerView.setUseController(false);
            playerView.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

            ExoPlayer player = new ExoPlayer.Builder(context).build();
            player.setMediaItem(MediaItem.fromUri(Uri.parse(mediaUriStr)));
            player.setRepeatMode(Player.REPEAT_MODE_ONE);
            player.prepare();
            player.setPlayWhenReady(true);
            playerView.setPlayer(player);
            playerRef[0] = player;
            root.addView(playerView);
        } else if (!isVideo && mediaUriStr != null && !mediaUriStr.trim().isEmpty()) {
            ImageView iv = new ImageView(context);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            try {
                iv.setImageURI(Uri.parse(mediaUriStr));
            } catch (Exception ignored) {}
            root.addView(iv);
        } else {
            // Cinematic backdrop stage for preview entries (no hardcoded third-party video)
            ImageView backdrop = new ImageView(context);
            backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
            backdrop.setImageResource(R.drawable.onboard2);
            backdrop.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            root.addView(backdrop);
        }

        // Subtle dark gradient scrim for crisp text readability
        View scrim = new View(context);
        GradientDrawable scrimBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#6605070E"), Color.parseColor("#1A05070E"), Color.parseColor("#E605070E")}
        );
        scrim.setBackground(scrimBg);
        scrim.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(scrim);

        // Tap anywhere to Play / Pause videos
        if (isVideo) {
            root.setOnClickListener(v -> {
                isPlaying[0] = !isPlaying[0];
                if (playerRef[0] != null) {
                    playerRef[0].setPlayWhenReady(isPlaying[0]);
                }
                centerStateIcon.animate().cancel();
                centerStateIcon.setImageResource(R.drawable.ic_play_circle);
                if (!isPlaying[0]) {
                    centerStateIcon.setAlpha(0.92f);
                    Toast.makeText(context, "Paused", Toast.LENGTH_SHORT).show();
                } else {
                    centerStateIcon.animate().alpha(0f).setDuration(260L).start();
                    Toast.makeText(context, "Playing", Toast.LENGTH_SHORT).show();
                }
            });
            root.addView(centerStateIcon);
        }

        // Top Bar: Back Arrow (safely below display cutout / status area)
        ImageView btnBack = new ImageView(context);
        btnBack.setImageResource(R.drawable.ic_arrow_back);
        btnBack.setPadding(dp(context, 10), dp(context, 10), dp(context, 10), dp(context, 10));
        FrameLayout.LayoutParams backLp = new FrameLayout.LayoutParams(dp(context, 44), dp(context, 44), Gravity.TOP | Gravity.START);
        backLp.setMargins(dp(context, 10), dp(context, 36), 0, 0);
        btnBack.setLayoutParams(backLp);
        btnBack.setOnClickListener(v -> dialog.dismiss());
        root.addView(btnBack);

        // Right-Side Action Rail: Like Count | Share | Creator Avatar
        LinearLayout rightRail = new LinearLayout(context);
        rightRail.setOrientation(LinearLayout.VERTICAL);
        rightRail.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout.LayoutParams railLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        railLp.setMargins(0, 0, dp(context, 14), dp(context, 92));
        rightRail.setLayoutParams(railLp);

        // Like Button + Real Count
        FrameLayout likeCircle = makeRailCircle(context);
        ImageView ivLike = new ImageView(context);
        ivLike.setImageResource(isLiked[0] ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
        ivLike.setLayoutParams(new FrameLayout.LayoutParams(dp(context, 24), dp(context, 24), Gravity.CENTER));
        likeCircle.addView(ivLike);

        TextView tvLikeCount = new TextView(context);
        tvLikeCount.setText(formatCount(likeCount[0]));
        tvLikeCount.setTextColor(Color.WHITE);
        tvLikeCount.setTextSize(12f);
        tvLikeCount.setTypeface(null, Typeface.BOLD);
        tvLikeCount.setGravity(Gravity.CENTER);
        tvLikeCount.setPadding(0, dp(context, 4), 0, dp(context, 16));

        View.OnClickListener likeClick = v -> {
            isLiked[0] = !isLiked[0];
            likeCount[0] = Math.max(0, likeCount[0] + (isLiked[0] ? 1 : -1));
            ivLike.setImageResource(isLiked[0] ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
            tvLikeCount.setText(formatCount(likeCount[0]));
            prefs.edit()
                    .putBoolean(likeKey, isLiked[0])
                    .putInt(countKey, likeCount[0])
                    .apply();
        };
        likeCircle.setOnClickListener(likeClick);
        tvLikeCount.setOnClickListener(likeClick);

        // Share Button
        FrameLayout shareCircle = makeRailCircle(context);
        ImageView ivShare = new ImageView(context);
        ivShare.setImageResource(R.drawable.ic_share);
        ivShare.setLayoutParams(new FrameLayout.LayoutParams(dp(context, 22), dp(context, 22), Gravity.CENTER));
        shareCircle.addView(ivShare);
        shareCircle.setOnClickListener(v -> {
            String slug = creatorName.toLowerCase().replaceAll("[^a-z0-9]+", "");
            if (slug.isEmpty()) slug = "creator";
            String webUrl = "https://starframe.app/u/" + slug;
            String playUrl = "https://play.google.com/store/apps/details?id=com.starframe.app";
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT,
                    "Watch \"" + title + "\" by " + creatorName + " on StarFrame!\n\n"
                            + "View profile: " + webUrl + "\nGet StarFrame App: " + playUrl);
            context.startActivity(Intent.createChooser(share, "Share Reel"));
        });

        TextView tvShareLabel = new TextView(context);
        tvShareLabel.setText("Share");
        tvShareLabel.setTextColor(Color.WHITE);
        tvShareLabel.setTextSize(11.5f);
        tvShareLabel.setGravity(Gravity.CENTER);
        tvShareLabel.setPadding(0, dp(context, 4), 0, dp(context, 18));

        // Creator Avatar Circle
        TextView creatorBadge = new TextView(context);
        creatorBadge.setText(creatorName.substring(0, Math.min(2, creatorName.length())).toUpperCase());
        creatorBadge.setTextColor(Color.WHITE);
        creatorBadge.setTextSize(14f);
        creatorBadge.setTypeface(null, Typeface.BOLD);
        creatorBadge.setGravity(Gravity.CENTER);
        creatorBadge.setBackgroundResource(R.drawable.bg_purple_glow_badge);
        creatorBadge.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));

        rightRail.addView(likeCircle);
        rightRail.addView(tvLikeCount);
        rightRail.addView(shareCircle);
        rightRail.addView(tvShareLabel);
        rightRail.addView(creatorBadge);
        root.addView(rightRail);

        // Bottom Title / Caption / Credits Overlay
        LinearLayout bottomInfo = new LinearLayout(context);
        bottomInfo.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams botLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        botLp.setMargins(dp(context, 18), 0, dp(context, 86), dp(context, 30));
        bottomInfo.setLayoutParams(botLp);

        TextView tvTitle = new TextView(context);
        tvTitle.setText(creatorName + " - " + title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(18f);
        tvTitle.setTypeface(null, Typeface.BOLD);

        TextView tvCaption = new TextView(context);
        tvCaption.setText(caption == null || caption.isEmpty() ? "Original StarFrame " + category.toLowerCase() : caption);
        tvCaption.setTextColor(Color.parseColor("#E2E8F0"));
        tvCaption.setTextSize(13f);
        tvCaption.setPadding(0, dp(context, 6), 0, 0);

        TextView tvCredits = new TextView(context);
        tvCredits.setText("Credits: " + creatorName);
        tvCredits.setTextColor(Color.parseColor("#CBD5E1"));
        tvCredits.setTextSize(11.5f);
        tvCredits.setPadding(0, dp(context, 8), 0, 0);

        bottomInfo.addView(tvTitle);
        bottomInfo.addView(tvCaption);
        bottomInfo.addView(tvCredits);
        root.addView(bottomInfo);

        dialog.setOnDismissListener(d -> {
            if (playerRef[0] != null) {
                playerRef[0].release();
                playerRef[0] = null;
            }
        });

        dialog.setContentView(root);
        dialog.show();
        MainActivity.applyEdgeToEdge(dialog.getWindow(), true);
    }

    private static FrameLayout makeRailCircle(Context context) {
        FrameLayout c = new FrameLayout(context);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#660F172A"));
        bg.setStroke(dp(context, 1), Color.parseColor("#44FFFFFF"));
        c.setBackground(bg);
        c.setLayoutParams(new LinearLayout.LayoutParams(dp(context, 46), dp(context, 46)));
        c.setClickable(true);
        c.setFocusable(true);
        return c;
    }

    private static String formatCount(int count) {
        if (count >= 1000) {
            return String.format(java.util.Locale.US, "%.1fk", count / 1000.0);
        }
        return String.valueOf(count);
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
