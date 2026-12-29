package com.starframe.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Horizontal RecyclerView adapter for recommended local crew cards.
 */
public class CrewRecommendationAdapter
        extends RecyclerView.Adapter<CrewRecommendationAdapter.CrewViewHolder> {

    public interface OnCrewActionListener {
        void onFollowToggled(CrewMember member);

        void onHireClicked(CrewMember member);
    }

    private final List<CrewMember> items;
    private final OnCrewActionListener listener;

    public CrewRecommendationAdapter(List<CrewMember> items, OnCrewActionListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public CrewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_crew_card, parent, false);
        return new CrewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CrewViewHolder holder, int position) {
        CrewMember member = items.get(position);
        holder.bind(member, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class CrewViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvInitials;
        private final TextView tvName;
        private final TextView tvRole;
        private final TextView tvCredits;
        private final TextView btnFollow;
        private final TextView btnHire;

        CrewViewHolder(@NonNull View itemView) {
            super(itemView);
            tvInitials = itemView.findViewById(R.id.tvCrewInitials);
            tvName = itemView.findViewById(R.id.tvCrewName);
            tvRole = itemView.findViewById(R.id.tvCrewRole);
            tvCredits = itemView.findViewById(R.id.tvCrewCredits);
            btnFollow = itemView.findViewById(R.id.btnCrewFollow);
            btnHire = itemView.findViewById(R.id.btnCrewHire);
        }

        void bind(CrewMember member, OnCrewActionListener listener) {
            tvInitials.setText(extractInitials(member.getName()));
            tvName.setText(member.getName());
            tvRole.setText(member.getRole());
            tvCredits.setText(member.getCreditsLabel());

            btnFollow.setSelected(member.isFollowing());
            btnFollow.setText(member.isFollowing() ? R.string.home_following : R.string.home_follow);

            btnFollow.setOnClickListener(v -> {
                member.toggleFollow();
                btnFollow.setSelected(member.isFollowing());
                btnFollow.setText(member.isFollowing() ? R.string.home_following : R.string.home_follow);
                if (listener != null) {
                    listener.onFollowToggled(member);
                }
            });

            btnHire.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onHireClicked(member);
                }
            });
        }

        private String extractInitials(String name) {
            if (name == null || name.trim().isEmpty()) {
                return "SF";
            }
            String[] parts = name.trim().split("\\s+");
            if (parts.length == 1) {
                return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
            }
            return (String.valueOf(parts[0].charAt(0)) + parts[parts.length - 1].charAt(0)).toUpperCase();
        }
    }
}
