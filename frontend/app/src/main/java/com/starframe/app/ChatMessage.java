package com.starframe.app;

/**
 * Model representing a chat message inside CineAiFragment.
 */
public class ChatMessage {
    private final String text;
    private final boolean fromUser;
    private final boolean shotListCard;

    public ChatMessage(String text, boolean fromUser, boolean shotListCard) {
        this.text = text;
        this.fromUser = fromUser;
        this.shotListCard = shotListCard;
    }

    public String getText() {
        return text;
    }

    public boolean isFromUser() {
        return fromUser;
    }

    public boolean isShotListCard() {
        return shotListCard;
    }
}
