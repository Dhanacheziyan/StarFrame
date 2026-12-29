package com.starframe.app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Vertical feed adapter for original user-uploaded reels/shot-lists.
 * Plays native Media3 ExoPlayer video streams only when a user-uploaded URI exists.
 * Manages a single shared ExoPlayer instance for smooth memory usage.
 */
public class ReelFeedAdapter extends RecyclerView.Adapter<ReelFeedAdapter.ReelViewHolder> {

    private final List<ReelItem> items;
    @Nullable
    private ExoPlayer activePlayer;
    @Nullable
    private PlayerView activePlayerView;
    private int activePosition = RecyclerView.NO_POSITION;

    public ReelFeedAdapter(List<ReelItem> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ReelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reel_card, parent, false);
        return new ReelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReelViewHolder holder, int position) {
        ReelItem item = items.get(position);
        holder.bind(item, position);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private void playReel(Context context, ReelItem item, PlayerView targetView, View placeholder, int position) {
        if (!item.hasVideo() || item.getOriginalVideoUri() == null) {
            return;
        }

        releaseActivePlayer();

        ExoPlayer player = new ExoPlayer.Builder(context).build();
        MediaItem mediaItem = MediaItem.fromUri(item.getOriginalVideoUri());
        player.setMediaItem(mediaItem);
        player.prepare();
        player.setPlayWhenReady(true);

        placeholder.setVisibility(View.GONE);
        targetView.setVisibility(View.VISIBLE);
        targetView.setPlayer(player);

        activePlayer = player;
        activePlayerView = targetView;
        activePosition = position;
    }

    public void pauseActivePlayer() {
        if (activePlayer != null) {
            activePlayer.pause();
        }
    }

    public void releaseActivePlayer() {
        if (activePlayerView != null) {
            activePlayerView.setPlayer(null);
            activePlayerView.setVisibility(View.GONE);
            activePlayerView = null;
        }
        if (activePlayer != null) {
            activePlayer.release();
            activePlayer = null;
        }
        int prevPos = activePosition;
        activePosition = RecyclerView.NO_POSITION;
        if (prevPos != RecyclerView.NO_POSITION && prevPos < items.size()) {
            notifyItemChanged(prevPos);
        }
    }

    class ReelViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvCreator;
        private final TextView tvCreatorRole;
        private final TextView tvTitle;
        private final TextView tvMeta;
        private final PlayerView playerView;
        private final LinearLayout layoutPlaceholder;
        private final TextView tvPlaceholderStatus;

        ReelViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCreator = itemView.findViewById(R.id.tvReelCreator);
            tvCreatorRole = itemView.findViewById(R.id.tvReelCreatorRole);
            tvTitle = itemView.findViewById(R.id.tvReelTitle);
            tvMeta = itemView.findViewById(R.id.tvReelMeta);
            playerView = itemView.findViewById(R.id.playerViewReel);
            layoutPlaceholder = itemView.findViewById(R.id.layoutReelPlaceholder);
            tvPlaceholderStatus = itemView.findViewById(R.id.tvPlaceholderStatus);
        }

        void bind(ReelItem item, int position) {
            tvCreator.setText(item.getCreatorName());
            tvCreatorRole.setText(item.getCreatorRole());
            tvTitle.setText(item.getTitle());
            tvMeta.setText(item.getShotListMeta());

            boolean isPlayingHere = (position == activePosition && activePlayer != null);
            if (isPlayingHere) {
                layoutPlaceholder.setVisibility(View.GONE);
                playerView.setVisibility(View.VISIBLE);
                playerView.setPlayer(activePlayer);
            } else {
                playerView.setPlayer(null);
                playerView.setVisibility(View.GONE);
                layoutPlaceholder.setVisibility(View.VISIBLE);
                tvPlaceholderStatus.setText(
                        item.hasVideo() ? R.string.home_reel_tap_to_play : R.string.home_reel_no_video
                );
            }

            layoutPlaceholder.setOnClickListener(v -> {
                int adapterPos = getBindingAdapterPosition();
                if (adapterPos != RecyclerView.NO_POSITION && item.hasVideo()) {
                    playReel(itemView.getContext(), item, playerView, layoutPlaceholder, adapterPos);
                }
            });
        }
    }
}
