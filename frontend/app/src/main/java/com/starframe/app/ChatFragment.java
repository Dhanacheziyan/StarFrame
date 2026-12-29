package com.starframe.app;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

/**
 * Screen 11A: Real-time crew messaging & Hire Inquiry cards.
 * Supports switching between the conversation list (with unread badges & role tags)
 * and the active message thread (#181D36 received, #2563EB sent).
 */
public class ChatFragment extends Fragment {

    private static class ThreadMessage {
        final String text;
        final boolean sentByMe;
        final boolean hireCard;

        ThreadMessage(String text, boolean sentByMe, boolean hireCard) {
            this.text = text;
            this.sentByMe = sentByMe;
            this.hireCard = hireCard;
        }
    }

    private static class Conversation {
        final String name;
        final String role;
        String lastMessage;
        int unreadCount;
        final List<ThreadMessage> messages = new ArrayList<>();

        Conversation(String name, String role, String lastMessage, int unreadCount) {
            this.name = name;
            this.role = role;
            this.lastMessage = lastMessage;
            this.unreadCount = unreadCount;
        }
    }

    private final List<Conversation> conversations = new ArrayList<>();
    private Conversation activeConversation;

    private LinearLayout layoutConversationList;
    private View layoutChatThread;
    private LinearLayout containerConversations;
    private LinearLayout containerThreadMessages;
    private ScrollView scrollThreadMessages;
    private TextView tvThreadName;
    private TextView tvThreadRole;
    private EditText etChatInput;

    public ChatFragment() {
        // Required empty public constructor
    }

    public static ChatFragment newInstance() {
        return new ChatFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutConversationList = view.findViewById(R.id.layoutConversationList);
        layoutChatThread = view.findViewById(R.id.layoutChatThread);
        containerConversations = view.findViewById(R.id.containerConversations);
        containerThreadMessages = view.findViewById(R.id.containerThreadMessages);
        scrollThreadMessages = view.findViewById(R.id.scrollThreadMessages);
        tvThreadName = view.findViewById(R.id.tvThreadName);
        tvThreadRole = view.findViewById(R.id.tvThreadRole);
        etChatInput = view.findViewById(R.id.etChatInput);

        ImageButton btnBack = view.findViewById(R.id.btnBackToConversations);
        TextView btnQuickHire = view.findViewById(R.id.btnQuickHireInquiry);
        ImageButton btnSend = view.findViewById(R.id.btnSendChat);

        seedConversationsIfEmpty();

        btnBack.setOnClickListener(v -> showConversationList());
        btnSend.setOnClickListener(v -> sendTextMessage());
        btnQuickHire.setOnClickListener(v -> sendHireInquiryCard());

        showConversationList();
    }

    private void seedConversationsIfEmpty() {
        if (!conversations.isEmpty()) {
            return;
        }
        Conversation c1 = new Conversation("Meera Sundar", "DOP · Chennai", "Available for night schedule next week!", 2);
        c1.messages.add(new ThreadMessage("Hey! Loved your Metro Platform shot-list.", false, false));
        c1.messages.add(new ThreadMessage("Available for night schedule next week!", false, false));
        conversations.add(c1);

        Conversation c2 = new Conversation("Arjun Krishnan", "Director · Chennai", "Can we lock camera tests for Sunday?", 1);
        c2.messages.add(new ThreadMessage("Can we lock camera tests for Sunday?", false, false));
        conversations.add(c2);

        Conversation c3 = new Conversation("Priya Studios", "Recruiter · Bengaluru", "Shortlisted for 1st AD call.", 0);
        c3.messages.add(new ThreadMessage("Shortlisted for 1st AD call. Please share dates.", false, false));
        conversations.add(c3);
    }

    private void showConversationList() {
        layoutChatThread.setVisibility(View.GONE);
        layoutConversationList.setVisibility(View.VISIBLE);
        containerConversations.removeAllViews();

        for (Conversation conv : conversations) {
            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackgroundResource(R.drawable.bg_onboarding_neon_card);
            card.setPadding(dp(14), dp(14), dp(14), dp(14));
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(12);
            card.setLayoutParams(lp);

            TextView avatar = new TextView(requireContext());
            avatar.setText(extractInitials(conv.name));
            avatar.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
            avatar.setGravity(Gravity.CENTER);
            avatar.setBackgroundResource(R.drawable.bg_purple_glow_badge);
            avatar.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams avParams = new LinearLayout.LayoutParams(dp(48), dp(48));
            avatar.setLayoutParams(avParams);

            LinearLayout textCol = new LinearLayout(requireContext());
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams tcParams = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tcParams.leftMargin = dp(12);
            textCol.setLayoutParams(tcParams);

            TextView tvName = new TextView(requireContext());
            tvName.setText(conv.name);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
            tvName.setTextSize(15f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvRole = new TextView(requireContext());
            tvRole.setText(conv.role);
            tvRole.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_cyan_link));
            tvRole.setTextSize(11.5f);

            TextView tvPreview = new TextView(requireContext());
            tvPreview.setText(conv.lastMessage);
            tvPreview.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_gray));
            tvPreview.setTextSize(12.5f);
            tvPreview.setSingleLine(true);
            tvPreview.setEllipsize(TextUtils.TruncateAt.END);
            tvPreview.setPadding(0, dp(3), 0, 0);

            textCol.addView(tvName);
            textCol.addView(tvRole);
            textCol.addView(tvPreview);

            card.addView(avatar);
            card.addView(textCol);

            if (conv.unreadCount > 0) {
                TextView badge = new TextView(requireContext());
                badge.setText(String.valueOf(conv.unreadCount));
                badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
                badge.setTextSize(11f);
                badge.setTypeface(null, android.graphics.Typeface.BOLD);
                badge.setGravity(Gravity.CENTER);
                badge.setBackgroundResource(R.drawable.bg_preference_chip);
                badge.setSelected(true);
                LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(26), dp(26));
                bp.leftMargin = dp(8);
                badge.setLayoutParams(bp);
                card.addView(badge);
            }

            card.setOnClickListener(v -> openThread(conv));
            containerConversations.addView(card);
        }
    }

    private void openThread(Conversation conv) {
        activeConversation = conv;
        conv.unreadCount = 0;

        tvThreadName.setText(conv.name);
        tvThreadRole.setText(conv.role);
        layoutConversationList.setVisibility(View.GONE);
        layoutChatThread.setVisibility(View.VISIBLE);

        renderThreadMessages();
    }

    private void renderThreadMessages() {
        containerThreadMessages.removeAllViews();
        if (activeConversation == null) {
            return;
        }

        for (ThreadMessage msg : activeConversation.messages) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.VERTICAL);
            row.setGravity(msg.sentByMe ? Gravity.END : Gravity.START);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.bottomMargin = dp(10);
            row.setLayoutParams(rp);

            if (msg.hireCard) {
                LinearLayout card = new LinearLayout(requireContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_onboarding_neon_card);
                card.setPadding(dp(14), dp(12), dp(14), dp(12));

                TextView label = new TextView(requireContext());
                label.setText("HIRE INQUIRY ATTACHED");
                label.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_gold_light));
                label.setTextSize(10.5f);
                label.setTypeface(null, android.graphics.Typeface.BOLD);

                TextView body = new TextView(requireContext());
                body.setText(msg.text);
                body.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
                body.setTextSize(13f);
                body.setPadding(0, dp(4), 0, 0);

                card.addView(label);
                card.addView(body);
                row.addView(card);
            } else {
                TextView bubble = new TextView(requireContext());
                bubble.setText(msg.text);
                bubble.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_white));
                bubble.setTextSize(14f);
                bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
                bubble.setBackgroundResource(
                        msg.sentByMe ? R.drawable.bg_button_royal_blue : R.drawable.bg_login_input
                );
                bubble.setMaxWidth(dp(260));
                row.addView(bubble);
            }

            containerThreadMessages.addView(row);
        }

        scrollThreadMessages.post(() -> scrollThreadMessages.fullScroll(View.FOCUS_DOWN));
    }

    private void sendTextMessage() {
        if (activeConversation == null) {
            return;
        }
        String text = etChatInput.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            return;
        }

        // TODO: Send message via WebSocket / Firebase Realtime DB / backend API
        activeConversation.messages.add(new ThreadMessage(text, true, false));
        activeConversation.lastMessage = text;
        etChatInput.setText("");
        renderThreadMessages();
    }

    private void sendHireInquiryCard() {
        if (activeConversation == null) {
            return;
        }
        String city = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PreferencesFragment.KEY_USER_CITY, "Chennai");
        String cardText = "Role: " + activeConversation.role
                + "\nCity: " + city
                + "\nSchedule: Next Weekend (2-Day Shoot)"
                + "\nVerified Credits & Portfolio linked.";

        activeConversation.messages.add(new ThreadMessage(cardText, true, true));
        activeConversation.lastMessage = "Sent a Hire Inquiry card";
        renderThreadMessages();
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
