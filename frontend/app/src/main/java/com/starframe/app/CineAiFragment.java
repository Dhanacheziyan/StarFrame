package com.starframe.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.JsonObject;
import com.starframe.app.network.ApiClient;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Unified CineAI screen matching the StarFrame Royal Blue + White theme.
 * Supports:
 * - Dynamic live answers via Django RAG + Google Gemini (/api/cineai/)
 * - Attaching images & videos along with queries
 * - Persistent chat history saved in SharedPreferences
 */
public class CineAiFragment extends Fragment {

    public static final String KEY_CHAT_HISTORY = "cineai_chat_history_json";
    public static final String KEY_CHAT_SESSIONS = "cineai_chat_sessions_json";
    private static final String WELCOME_MSG =
            "Ask me anything about filmmaking, scenes, framing, crew, or auditions.";

    private final List<ChatMessage> messages = new ArrayList<>();
    private CineAiMessageAdapter adapter;
    private RecyclerView rvMessages;
    private EditText etPrompt;
    private ImageButton btnSend;
    private LinearLayout layoutAttachmentPreview;
    private TextView tvAttachmentName;
    private View viewBackdrop;
    private LinearLayout panelHistory;
    private LinearLayout containerSessions;
    private String activeSessionId = "";

    @Nullable
    private Uri attachedUri;
    @Nullable
    private String attachedType; // "image" | "video"

    private final ActivityResultLauncher<String> mediaPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isAdded()) {
                    attachedUri = uri;
                    String mime = requireContext().getContentResolver().getType(uri);
                    attachedType = (mime != null && mime.startsWith("video")) ? "video" : "image";
                    String name = uri.getLastPathSegment();
                    tvAttachmentName.setText(
                            (attachedType.equals("video") ? "Video: " : "Image: ")
                                    + (name != null ? name : "Selected file")
                    );
                    layoutAttachmentPreview.setVisibility(View.VISIBLE);
                }
            });

    public CineAiFragment() {
        // Required empty public constructor
    }

    public static CineAiFragment newInstance() {
        return new CineAiFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_cine_ai, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageButton btnBack = view.findViewById(R.id.btnCineAiBack);
        ImageButton btnMenu = view.findViewById(R.id.btnCineAiMenu);
        rvMessages = view.findViewById(R.id.rvCineAiMessages);
        etPrompt = view.findViewById(R.id.etCineAiPrompt);
        btnSend = view.findViewById(R.id.btnCineAiSend);
        ImageButton btnAttach = view.findViewById(R.id.btnAttachMedia);
        layoutAttachmentPreview = view.findViewById(R.id.layoutAttachmentPreview);
        tvAttachmentName = view.findViewById(R.id.tvAttachmentName);
        TextView btnRemoveAttachment = view.findViewById(R.id.btnRemoveAttachment);
        viewBackdrop = view.findViewById(R.id.viewCineAiBackdrop);
        panelHistory = view.findViewById(R.id.panelCineAiHistory);
        containerSessions = view.findViewById(R.id.containerCineAiSessions);

        LinearLayoutManager lm = new LinearLayoutManager(requireContext());
        lm.setStackFromEnd(true);
        rvMessages.setLayoutManager(lm);

        adapter = new CineAiMessageAdapter(messages);
        rvMessages.setAdapter(adapter);

        loadInitialSession();

        btnBack.setOnClickListener(v -> {
            if (isAdded()) {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });
        btnMenu.setOnClickListener(v -> openHistoryDrawer());
        view.findViewById(R.id.btnCloseCineAiHistory).setOnClickListener(v -> closeHistoryDrawer());
        viewBackdrop.setOnClickListener(v -> closeHistoryDrawer());
        view.findViewById(R.id.btnNewChat).setOnClickListener(v -> startNewChat());
        btnAttach.setOnClickListener(v -> showAttachChooser());
        btnRemoveAttachment.setOnClickListener(v -> clearAttachment());
        btnSend.setOnClickListener(v -> sendPrompt());

        // Keep input bar safely above the software keyboard & bottom navigation bar on all phones
        View inputBar = view.findViewById(R.id.layoutCineAiInput);
        final int baseBottomPad = inputBar.getPaddingBottom();
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(inputBar, (v, insets) -> {
            int imeBottom = insets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.ime()
                            | androidx.core.view.WindowInsetsCompat.Type.navigationBars()
            ).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottomPad + imeBottom);
            if (rvMessages != null && !messages.isEmpty()) {
                rvMessages.post(() -> {
                    if (isAdded() && !messages.isEmpty()) {
                        rvMessages.scrollToPosition(messages.size() - 1);
                    }
                });
            }
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(inputBar);
    }

    private void showAttachChooser() {
        String[] options = {"Pick Image", "Pick Video"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Attach Media")
                .setItems(options, (dialog, which) ->
                        mediaPicker.launch(which == 0 ? "image/*" : "video/*")
                )
                .show();
    }

    private void clearAttachment() {
        attachedUri = null;
        attachedType = null;
        layoutAttachmentPreview.setVisibility(View.GONE);
    }

    private void openHistoryDrawer() {
        renderSessionsList();
        viewBackdrop.setAlpha(0f);
        viewBackdrop.setVisibility(View.VISIBLE);
        viewBackdrop.animate().alpha(1f).setDuration(180L).start();

        panelHistory.setVisibility(View.VISIBLE);
        panelHistory.setTranslationX(panelHistory.getWidth() > 0 ? panelHistory.getWidth() : 800f);
        panelHistory.animate().translationX(0f).setDuration(240L).start();
    }

    private void closeHistoryDrawer() {
        viewBackdrop.animate().alpha(0f).setDuration(180L)
                .withEndAction(() -> viewBackdrop.setVisibility(View.GONE)).start();
        panelHistory.animate().translationX(panelHistory.getWidth() > 0 ? panelHistory.getWidth() : 800f)
                .setDuration(220L)
                .withEndAction(() -> panelHistory.setVisibility(View.GONE)).start();
    }

    private void startNewChat() {
        saveChatHistory();
        activeSessionId = "chat_" + System.currentTimeMillis();
        messages.clear();
        messages.add(new ChatMessage(WELCOME_MSG, false, false));
        adapter.notifyDataSetChanged();
        closeHistoryDrawer();
    }

    private void renderSessionsList() {
        containerSessions.removeAllViews();
        JSONArray sessions = loadSessionsArray();
        if (sessions.length() == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText("No saved chats yet.\nStart a conversation to save it here.");
            empty.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            empty.setTextSize(13f);
            empty.setPadding(dp(4), dp(20), dp(4), dp(12));
            containerSessions.addView(empty);
            return;
        }

        for (int i = 0; i < sessions.length(); i++) {
            JSONObject s = sessions.optJSONObject(i);
            if (s == null) continue;
            final String sessionId = s.optString("id");
            final String title = s.optString("title", "CineAI Chat");
            JSONArray msgs = s.optJSONArray("messages");
            int count = msgs != null ? msgs.length() : 0;
            boolean isActive = sessionId.equals(activeSessionId);

            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(isActive ? R.drawable.bg_chip_blush_active : R.drawable.bg_white_card);
            card.setElevation(dp(2));
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            card.setClickable(true);
            card.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(10);
            card.setLayoutParams(lp);

            TextView tvTitle = new TextView(requireContext());
            tvTitle.setText(title);
            tvTitle.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
            tvTitle.setTextSize(13.5f);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
            tvTitle.setSingleLine(true);
            tvTitle.setEllipsize(TextUtils.TruncateAt.END);

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText((isActive ? "Active · " : "") + count + " message(s) · Hold to delete");
            tvMeta.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            tvMeta.setTextSize(11f);
            tvMeta.setPadding(0, dp(3), 0, 0);

            card.addView(tvTitle);
            card.addView(tvMeta);

            card.setOnClickListener(v -> {
                activeSessionId = sessionId;
                loadMessagesFromJson(msgs);
                closeHistoryDrawer();
            });
            card.setOnLongClickListener(v -> {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Delete Chat?")
                        .setMessage("Delete \"" + title + "\" from your history?")
                        .setPositiveButton("Delete", (d, w) -> {
                            deleteSession(sessionId);
                            renderSessionsList();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });

            containerSessions.addView(card);
        }
    }

    private void deleteSession(String sessionId) {
        JSONArray sessions = loadSessionsArray();
        JSONArray updated = new JSONArray();
        for (int i = 0; i < sessions.length(); i++) {
            JSONObject s = sessions.optJSONObject(i);
            if (s != null && !sessionId.equals(s.optString("id"))) {
                updated.put(s);
            }
        }
        requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CHAT_SESSIONS, updated.toString())
                .apply();
        if (sessionId.equals(activeSessionId)) {
            startNewChat();
        }
    }

    private JSONArray loadSessionsArray() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            return new JSONArray(prefs.getString(KEY_CHAT_SESSIONS, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void loadMessagesFromJson(@Nullable JSONArray msgs) {
        messages.clear();
        if (msgs != null) {
            for (int i = 0; i < msgs.length(); i++) {
                JSONObject o = msgs.optJSONObject(i);
                if (o != null) {
                    messages.add(new ChatMessage(o.optString("text", ""), o.optBoolean("fromUser", false), false));
                }
            }
        }
        if (messages.isEmpty()) {
            messages.add(new ChatMessage(WELCOME_MSG, false, false));
        }
        adapter.notifyDataSetChanged();
        rvMessages.scrollToPosition(messages.size() - 1);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void sendPrompt() {
        String rawPrompt = etPrompt.getText().toString().trim();
        boolean hasMedia = (attachedUri != null);
        if (TextUtils.isEmpty(rawPrompt) && !hasMedia) {
            return;
        }

        String displayPrompt = rawPrompt;
        String apiPrompt = rawPrompt;
        if (hasMedia) {
            String mediaLabel = "[" + (attachedType != null ? attachedType.toUpperCase() : "MEDIA")
                    + " attached: " + attachedUri.getLastPathSegment() + "]";
            displayPrompt = rawPrompt.isEmpty() ? mediaLabel : mediaLabel + "\n" + rawPrompt;
            apiPrompt = rawPrompt.isEmpty()
                    ? "The user shared a " + attachedType + " file. Give filmmaking critique and actionable suggestions."
                    : mediaLabel + " " + rawPrompt;
        }

        addMessage(new ChatMessage(displayPrompt, true, false), true);
        etPrompt.setText("");
        clearAttachment();
        btnSend.setEnabled(false);

        int thinkingIndex = messages.size();
        addMessage(new ChatMessage("Thinking…", false, false), false);

        JsonObject payload = new JsonObject();
        payload.addProperty("prompt", apiPrompt);
        payload.addProperty("mode", "chat");

        ApiClient.getService(requireContext())
                .askCineAi(payload)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) {
                            return;
                        }
                        btnSend.setEnabled(true);

                        String reply;
                        if (response.isSuccessful() && response.body() != null && response.body().has("reply")) {
                            reply = response.body().get("reply").getAsString();
                        } else if (response.code() == 401) {
                            reply = "Please log in with your StarFrame account to get live AI answers.";
                        } else if (response.code() == 503) {
                            reply = "CineAI API key not set yet. Add CINEAI_API_KEY in backend/.env and restart Django.";
                        } else {
                            reply = "Server error (HTTP " + response.code() + "). Please try again.";
                        }

                        replaceMessage(thinkingIndex, new ChatMessage(reply, false, false), true);
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }
                        btnSend.setEnabled(true);
                        String err = "Unable to connect right now. Please check your internet connection and try again.";
                        replaceMessage(thinkingIndex, new ChatMessage(err, false, false), true);
                    }
                });
    }

    private void addMessage(ChatMessage msg, boolean persist) {
        messages.add(msg);
        int lastIndex = messages.size() - 1;
        adapter.notifyItemInserted(lastIndex);
        rvMessages.scrollToPosition(lastIndex);
        if (persist) {
            saveChatHistory();
        }
    }

    private void replaceMessage(int index, ChatMessage newMsg, boolean persist) {
        if (index >= 0 && index < messages.size()) {
            messages.set(index, newMsg);
            adapter.notifyItemChanged(index);
            rvMessages.scrollToPosition(index);
        } else {
            addMessage(newMsg, false);
        }
        if (persist) {
            saveChatHistory();
        }
    }

    private void saveChatHistory() {
        if (!isAdded()) {
            return;
        }
        JSONArray array = new JSONArray();
        String derivedTitle = "";
        boolean hasUserMsg = false;
        for (ChatMessage m : messages) {
            if ("Thinking…".equals(m.getText())) {
                continue;
            }
            if (m.isFromUser()) {
                hasUserMsg = true;
                if (derivedTitle.isEmpty()) {
                    derivedTitle = m.getText().replace('\n', ' ').trim();
                    if (derivedTitle.length() > 38) {
                        derivedTitle = derivedTitle.substring(0, 38) + "…";
                    }
                }
            }
            try {
                JSONObject o = new JSONObject();
                o.put("text", m.getText());
                o.put("fromUser", m.isFromUser());
                array.put(o);
            } catch (JSONException ignored) {}
        }

        if (!hasUserMsg) {
            return;
        }
        if (TextUtils.isEmpty(activeSessionId)) {
            activeSessionId = "chat_" + System.currentTimeMillis();
        }

        JSONArray sessions = loadSessionsArray();
        JSONArray updated = new JSONArray();
        try {
            JSONObject current = new JSONObject();
            current.put("id", activeSessionId);
            current.put("title", derivedTitle.isEmpty() ? "CineAI Chat" : derivedTitle);
            current.put("updatedAt", System.currentTimeMillis());
            current.put("messages", array);
            updated.put(current);
            for (int i = 0; i < sessions.length(); i++) {
                JSONObject s = sessions.optJSONObject(i);
                if (s != null && !activeSessionId.equals(s.optString("id"))) {
                    updated.put(s);
                }
            }
        } catch (JSONException ignored) {}

        requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CHAT_HISTORY, array.toString())
                .putString(KEY_CHAT_SESSIONS, updated.toString())
                .apply();
    }

    private void loadInitialSession() {
        JSONArray sessions = loadSessionsArray();
        if (sessions.length() > 0) {
            JSONObject latest = sessions.optJSONObject(0);
            if (latest != null) {
                activeSessionId = latest.optString("id", "chat_" + System.currentTimeMillis());
                loadMessagesFromJson(latest.optJSONArray("messages"));
                return;
            }
        }

        // Auto-migrate legacy single-chat history if present
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_CHAT_HISTORY, "");
        if (!TextUtils.isEmpty(raw)) {
            try {
                activeSessionId = "chat_" + System.currentTimeMillis();
                loadMessagesFromJson(new JSONArray(raw));
                saveChatHistory();
                return;
            } catch (JSONException ignored) {}
        }

        activeSessionId = "chat_" + System.currentTimeMillis();
        loadMessagesFromJson(null);
    }
}
