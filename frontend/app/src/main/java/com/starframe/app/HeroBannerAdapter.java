package com.starframe.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * Auto-sliding adapter for the top Home hero banner showcasing
 * StarFrame's core features and real-world filmmaking needs.
 */
public class HeroBannerAdapter extends RecyclerView.Adapter<HeroBannerAdapter.HeroViewHolder> {

    public static class HeroSlide {
        @DrawableRes
        public final int imageRes;
        public final String badge;
        public final String title;
        public final String subtitle;

        public HeroSlide(@DrawableRes int imageRes, String badge, String title, String subtitle) {
            this.imageRes = imageRes;
            this.badge = badge;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    public interface OnSlideClickListener {
        void onSlideClicked(int position);
    }

    private final List<HeroSlide> slides;
    private final OnSlideClickListener listener;

    public HeroBannerAdapter(List<HeroSlide> slides, OnSlideClickListener listener) {
        this.slides = slides;
        this.listener = listener;
    }

    @NonNull
    @Override
    public HeroViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hero_slide, parent, false);
        return new HeroViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HeroViewHolder holder, int position) {
        HeroSlide slide = slides.get(position);
        holder.ivBg.setImageResource(slide.imageRes);
        holder.tvBadge.setText(slide.badge);
        holder.tvTitle.setText(slide.title);
        holder.tvSubtitle.setText(slide.subtitle);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSlideClicked(holder.getBindingAdapterPosition());
            }
        });
    }

    @Override
    public int getItemCount() {
        return slides.size();
    }

    static class HeroViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivBg;
        final TextView tvBadge;
        final TextView tvTitle;
        final TextView tvSubtitle;

        HeroViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBg = itemView.findViewById(R.id.ivHeroSlideBg);
            tvBadge = itemView.findViewById(R.id.tvHeroBadge);
            tvTitle = itemView.findViewById(R.id.tvHeroTitle);
            tvSubtitle = itemView.findViewById(R.id.tvHeroSubtitle);
        }
    }
}
