package com.starframe.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Adapter for auto-sliding ViewPager2 image carousels (Onboarding & Live Auditions banner).
 */
public class OnboardingSliderAdapter extends RecyclerView.Adapter<OnboardingSliderAdapter.SlideViewHolder> {

    public interface OnSlideClickListener {
        void onSlideClick(int position);
    }

    @DrawableRes
    private final int[] imageResIds;
    @Nullable
    private final OnSlideClickListener clickListener;

    public OnboardingSliderAdapter(@DrawableRes int[] imageResIds) {
        this(imageResIds, null);
    }

    public OnboardingSliderAdapter(@DrawableRes int[] imageResIds,
                                   @Nullable OnSlideClickListener clickListener) {
        this.imageResIds = imageResIds;
        this.clickListener = clickListener;
    }

    @NonNull
    @Override
    public SlideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_onboarding_slide, parent, false);
        return new SlideViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SlideViewHolder holder, int position) {
        holder.ivSlide.setImageResource(imageResIds[position]);
        if (clickListener != null) {
            holder.itemView.setOnClickListener(v ->
                    clickListener.onSlideClick(holder.getBindingAdapterPosition())
            );
        } else {
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        }
    }

    @Override
    public int getItemCount() {
        return imageResIds.length;
    }

    static class SlideViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivSlide;

        SlideViewHolder(@NonNull View itemView) {
            super(itemView);
            ivSlide = itemView.findViewById(R.id.ivSlideImage);
        }
    }
}
