package com.starframe.app;

/**
 * Model representing a recommended local crew member on the Home screen.
 */
public class CrewMember {
    private final String id;
    private final String name;
    private final String role;
    private final String city;
    private final String creditsLabel;
    private boolean following;

    public CrewMember(String id, String name, String role, String city, String creditsLabel) {
        this.id = id;
        this.name = name;
        this.role = role;
        this.city = city;
        this.creditsLabel = creditsLabel;
        this.following = false;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getRole() {
        return role;
    }

    public String getCity() {
        return city;
    }

    public String getCreditsLabel() {
        return creditsLabel;
    }

    public boolean isFollowing() {
        return following;
    }

    public void toggleFollow() {
        this.following = !this.following;
    }
}
