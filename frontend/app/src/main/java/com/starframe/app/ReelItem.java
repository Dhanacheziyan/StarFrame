package com.starframe.app;

import android.net.Uri;

import androidx.annotation.Nullable;

/**
 * Model representing an original user-uploaded reel or shot-list post.
 * Strictly supports user-owned/original Media3 ExoPlayer URIs (no third-party videos).
 */
public class ReelItem {
    private final String id;
    private final String creatorName;
    private final String creatorRole;
    private final String title;
    private final String shotListMeta;
    @Nullable
    private final Uri originalVideoUri;

    public ReelItem(String id,
                    String creatorName,
                    String creatorRole,
                    String title,
                    String shotListMeta,
                    @Nullable Uri originalVideoUri) {
        this.id = id;
        this.creatorName = creatorName;
        this.creatorRole = creatorRole;
        this.title = title;
        this.shotListMeta = shotListMeta;
        this.originalVideoUri = originalVideoUri;
    }

    public String getId() {
        return id;
    }

    public String getCreatorName() {
        return creatorName;
    }

    public String getCreatorRole() {
        return creatorRole;
    }

    public String getTitle() {
        return title;
    }

    public String getShotListMeta() {
        return shotListMeta;
    }

    @Nullable
    public Uri getOriginalVideoUri() {
        return originalVideoUri;
    }

    public boolean hasVideo() {
        return originalVideoUri != null;
    }
}
