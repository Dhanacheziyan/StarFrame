package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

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
 * Screen 9B: Practical assignment submission screen.
 * - Direction: Interactive Shot-List Builder for a 5-line sample script.
 * - Cinematography & Editing: Device video picker (GetContent) for original clips + tags.
 * Submitting generates CineAI instant feedback/score, updates progress, and auto-saves
 * the work into the user's Portfolio in SharedPreferences.
 */
public class PracticeSubmissionFragment extends Fragment {

    public static final String ARG_TRACK = "arg_track";
    public static final String KEY_PORTFOLIO_ITEMS = "portfolio_items_json";
    public static final String KEY_WEEKLY_HISTORY = "weekly_practice_history_json";
    private static final long ONE_WEEK_MS = 7L * 24L * 60L * 60L * 1000L;

    private String track = PreferencesFragment.TRACK_DIRECTION;
    private final List<String> shotEntries = new ArrayList<>();
    private final List<String> cinemaClips = new ArrayList<>();
    private final String[] fallbackScripts = {
            "INT. METRO PLATFORM — NIGHT\n1. RAVI checks his cracked watch. Trains roar past.\n2. He spots an envelope tucked under the bench.\n3. Footsteps echo behind him in the tunnel haze.\n4. Ravi pockets the envelope and vanishes up the stairs.",
            "INT. RAINY CAFÉ — EVENING\n1. Rain streaks the window. MAYA stirs cold coffee.\n2. A stranger slides a vintage key across the table.\n3. Maya freezes, glancing toward the empty doorway.\n4. She closes her fist around the key and walks out.",
            "INT. HOSPITAL CORRIDOR — DAWN\n1. Fluorescent lights hum above a silent hallway.\n2. ARJUN pauses outside Room 304, holding a letter.\n3. The door swings slightly ajar from a soft breeze.\n4. He exhales, steps inside, and whispers a name.",
            "EXT. MIDNIGHT ROOFTOP — NIGHT\n1. City neon glows beneath drifting monsoon clouds.\n2. KAVYA aims her binoculars across the dark street.\n3. A single red taillight blinks twice from the alley.\n4. She nods into her earpiece: 'Rolling now.'"
    };
    private int currentScriptIndex = 0;
    private TextView tvSampleScriptBody;
    private TextView btnGenerateNewScript;
    @Nullable
    private Uri selectedVideoUri;

    private TextView tvShotListPreview;
    private TextView tvSelectedVideoStatus;
    private EditText etGearTags;
    private LinearLayout cardFeedback;
    private TextView tvFeedbackScore;
    private TextView tvFeedbackBody;
    private View viewHistoryBackdrop;
    private LinearLayout panelSideHistory;
    private LinearLayout containerSideHistoryItems;

    private final ActivityResultLauncher<String> videoPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isAdded()) {
                    selectedVideoUri = uri;
                    String lastSeg = uri.getLastPathSegment();
                    String clipName = (lastSeg != null && !lastSeg.isEmpty()) ? lastSeg : "Shot Clip";
                    cinemaClips.add("Clip " + (cinemaClips.size() + 1) + ": " + clipName);

                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < cinemaClips.size(); i++) {
                        if (i > 0) sb.append('\n');
                        sb.append(cinemaClips.get(i));
                    }
                    tvSelectedVideoStatus.setText(sb.toString());
                    tvSelectedVideoStatus.setTextColor(android.graphics.Color.parseColor("#2B4FD8"));
                }
            });

    public PracticeSubmissionFragment() {
        // Required empty public constructor
    }

    public static PracticeSubmissionFragment newInstance(String track) {
        PracticeSubmissionFragment fragment = new PracticeSubmissionFragment();
        Bundle args = new Bundle();
        args.putString(ARG_TRACK, track);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_practice_submission, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            track = getArguments().getString(ARG_TRACK, PreferencesFragment.TRACK_DIRECTION);
        }

        ImageButton btnBack = view.findViewById(R.id.btnPracticeBack);
        TextView tvTitle = view.findViewById(R.id.tvPracticeTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvPracticeSubtitle);
        LinearLayout layoutDirection = view.findViewById(R.id.layoutDirectionBuilder);
        LinearLayout layoutVideo = view.findViewById(R.id.layoutVideoUpload);
        TextView btnPickVideo = view.findViewById(R.id.btnPickVideo);
        tvShotListPreview = view.findViewById(R.id.tvShotListPreview);
        tvSampleScriptBody = view.findViewById(R.id.tvSampleScriptBody);
        btnGenerateNewScript = view.findViewById(R.id.btnGenerateNewScript);
        tvSelectedVideoStatus = view.findViewById(R.id.tvSelectedVideoStatus);
        etGearTags = view.findViewById(R.id.etGearTags);
        Button btnSubmit = view.findViewById(R.id.btnSubmitAssignment);
        cardFeedback = view.findViewById(R.id.cardCineAiFeedback);
        tvFeedbackScore = view.findViewById(R.id.tvFeedbackScore);
        tvFeedbackBody = view.findViewById(R.id.tvFeedbackBody);
        viewHistoryBackdrop = view.findViewById(R.id.viewHistoryBackdrop);
        panelSideHistory = view.findViewById(R.id.panelSideHistory);
        containerSideHistoryItems = view.findViewById(R.id.containerSideHistoryItems);

        view.findViewById(R.id.btnPracticeHistory).setOnClickListener(v -> openSideHistoryDrawer());
        view.findViewById(R.id.btnCloseSideHistory).setOnClickListener(v -> closeSideHistoryDrawer());
        viewHistoryBackdrop.setOnClickListener(v -> closeSideHistoryDrawer());

        btnBack.setOnClickListener(v -> {
            if (isAdded()) {
                requireActivity().getSupportFragmentManager().popBackStack();
            }
        });

        boolean isDirection = PreferencesFragment.TRACK_DIRECTION.equals(track);
        tvTitle.setText(track + " Assignment");
        if (isDirection) {
            tvSubtitle.setText("Interactive Shot-List Builder");
            layoutDirection.setVisibility(View.VISIBLE);
            layoutVideo.setVisibility(View.GONE);
            btnGenerateNewScript.setOnClickListener(v -> generateNextScript());
            setupShotListBuilder(view);
        } else {
            boolean isEditing = PreferencesFragment.TRACK_EDITING.equals(track);
            tvSubtitle.setText(isEditing ? "Upload 15-sec Original Cut" : "Upload 10–15s Shots + Gear Setup");
            btnPickVideo.setText(isEditing ? getString(R.string.practice_pick_video_editing) : "+ Add 10–15s Shot Clip");
            layoutDirection.setVisibility(View.GONE);
            layoutVideo.setVisibility(View.VISIBLE);
            btnPickVideo.setOnClickListener(v -> videoPickerLauncher.launch("video/*"));
        }

        btnSubmit.setOnClickListener(v -> submitWork(isDirection));
    }

    private void generateNextScript() {
        btnGenerateNewScript.setEnabled(false);
        btnGenerateNewScript.setText("Generating…");

        JsonObject payload = new JsonObject();
        payload.addProperty("mode", "chat");
        payload.addProperty(
                "prompt",
                "Write ONE original 5-line filmmaking practice script for a director's shot-list exercise. "
                        + "Format: line 1 is INT./EXT. slugline, lines 2-5 are numbered concise visual action lines. "
                        + "Return ONLY the 5-line script with no intro or extra commentary."
        );

        ApiClient.getService(requireContext())
                .askCineAi(payload)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) {
                            return;
                        }
                        btnGenerateNewScript.setEnabled(true);
                        btnGenerateNewScript.setText("New Script ↻");

                        if (response.isSuccessful() && response.body() != null && response.body().has("reply")) {
                            String freshScript = response.body().get("reply").getAsString().trim();
                            applyNewScript(freshScript, "Fresh script generated by CineAI!");
                        } else {
                            useFallbackScript();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) {
                            return;
                        }
                        btnGenerateNewScript.setEnabled(true);
                        btnGenerateNewScript.setText("New Script ↻");
                        useFallbackScript();
                    }
                });
    }

    private void useFallbackScript() {
        currentScriptIndex = (currentScriptIndex + 1) % fallbackScripts.length;
        applyNewScript(fallbackScripts[currentScriptIndex], "Loaded next practice script");
    }

    private void applyNewScript(String scriptText, String toastMsg) {
        tvSampleScriptBody.setText(scriptText);
        shotEntries.clear();
        tvShotListPreview.setText("");
        tvShotListPreview.setVisibility(View.GONE);
        cardFeedback.setVisibility(View.GONE);
        Toast.makeText(requireContext(), toastMsg, Toast.LENGTH_SHORT).show();
    }

    private void setupShotListBuilder(View root) {
        EditText etShotNum = root.findViewById(R.id.etShotNum);
        EditText etShotType = root.findViewById(R.id.etShotType);
        EditText etShotAngle = root.findViewById(R.id.etShotAngle);
        EditText etShotMovement = root.findViewById(R.id.etShotMovement);
        TextView btnAddShot = root.findViewById(R.id.btnAddShot);

        btnAddShot.setOnClickListener(v -> {
            String num = etShotNum.getText().toString().trim();
            String type = etShotType.getText().toString().trim();
            String angle = etShotAngle.getText().toString().trim();
            String move = etShotMovement.getText().toString().trim();

            if (TextUtils.isEmpty(num)) {
                num = String.valueOf(shotEntries.size() + 1);
            }
            if (TextUtils.isEmpty(type)) {
                type = "MS";
            }
            if (TextUtils.isEmpty(angle)) {
                angle = "Eye-level";
            }
            if (TextUtils.isEmpty(move)) {
                move = "Static";
            }

            String entry = "Shot " + num + " | " + type + " | " + angle + " | " + move;
            shotEntries.add(entry);

            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < shotEntries.size(); i++) {
                if (i > 0) {
                    builder.append('\n');
                }
                builder.append(shotEntries.get(i));
            }
            tvShotListPreview.setText(builder.toString());
            tvShotListPreview.setVisibility(View.VISIBLE);

            etShotNum.setText("");
            etShotType.setText("");
            etShotAngle.setText("");
            etShotMovement.setText("");
        });
    }

    private void submitWork(boolean isDirection) {
        if (isDirection) {
            if (shotEntries.isEmpty()) {
                Toast.makeText(requireContext(), R.string.practice_error_shot, Toast.LENGTH_SHORT).show();
                return;
            }
            String scriptText = tvSampleScriptBody.getText().toString().trim();
            StringBuilder shotsText = new StringBuilder();
            for (String s : shotEntries) {
                shotsText.append(s).append('\n');
            }
            String workDone = shotsText.toString().trim();
            String title = scriptText.split("\\n")[0].trim();

            requestDynamicCineAiReview(
                    title,
                    workDone,
                    "You are an expert film director reviewing a student's EXACT shot-list. "
                            + "Do NOT give generic advice. Analyze their specific shots line-by-line, "
                            + "describe how this exact sequence will feel visually on screen, point out 1 strength, "
                            + "and suggest 1 concrete change. Start with 'SCORE: <0-100>/100' on the first line.\n\n"
                            + "SCRIPT:\n" + scriptText + "\n\nSTUDENT SHOTS:\n" + workDone
            );
        } else {
            if (cinemaClips.isEmpty()) {
                Toast.makeText(requireContext(), "Add at least one 10–15s shot clip first", Toast.LENGTH_SHORT).show();
                return;
            }
            String gearNotes = etGearTags.getText().toString().trim();
            StringBuilder workBuilder = new StringBuilder();
            workBuilder.append(cinemaClips.size()).append(" shot clip(s) uploaded:\n");
            for (String c : cinemaClips) {
                workBuilder.append("• ").append(c).append('\n');
            }
            if (!gearNotes.isEmpty()) {
                workBuilder.append("\nGear & Lighting Used:\n").append(gearNotes);
            }
            String workDone = workBuilder.toString().trim();

            requestDynamicCineAiReview(
                    "Cinematography · " + cinemaClips.size() + " Shot Clip(s)",
                    workDone,
                    "You are an experienced Director of Photography (DOP) reviewing a student's EXACT cinematography setup. "
                            + "Do NOT give generic advice. Critique the specific camera, lens, lighting, settings & mood they listed, "
                            + "and give 1 tailored upgrade for their next shoot. Start with 'SCORE: <0-100>/100' on the first line.\n\n"
                            + workDone
            );
        }
    }

    private void requestDynamicCineAiReview(String historyTitle, String workDone, String aiPrompt) {
        updateModuleProgress();
        tvFeedbackScore.setText("Analyzing Your Work with CineAI…");
        tvFeedbackBody.setText("Generating tailored feedback based on your exact submission.");
        showFeedbackCard();

        saveToWeeklyHistory(historyTitle, workDone, 0, "Waiting for live CineAI feedback…");

        JsonObject payload = new JsonObject();
        payload.addProperty("mode", "chat");
        payload.addProperty("prompt", aiPrompt);

        ApiClient.getService(requireContext())
                .askCineAi(payload)
                .enqueue(new Callback<JsonObject>() {
                    @Override
                    public void onResponse(@NonNull Call<JsonObject> call,
                                           @NonNull Response<JsonObject> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && response.body() != null && response.body().has("reply")) {
                            String rawReply = response.body().get("reply").getAsString().trim();
                            int parsedScore = extractScore(rawReply);
                            tvFeedbackScore.setText(parsedScore > 0 ? "CineAI Score: " + parsedScore + " / 100" : "CineAI Review");
                            tvFeedbackBody.setText(rawReply);
                            updateLatestHistoryFeedbackAndScore(rawReply, parsedScore);
                        } else {
                            String msg = response.code() == 503
                                    ? "Add CINEAI_API_KEY in backend/.env to get live tailored AI feedback."
                                    : "CineAI server error (HTTP " + response.code() + "). Please try again.";
                            tvFeedbackScore.setText("Live AI Unavailable");
                            tvFeedbackBody.setText(msg);
                            updateLatestHistoryFeedbackAndScore(msg, 0);
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<JsonObject> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        String msg = "Connect your Django backend server (python manage.py runserver 0.0.0.0:8000) to receive real dynamic AI feedback for your submission.";
                        tvFeedbackScore.setText("Backend Offline");
                        tvFeedbackBody.setText(msg);
                        updateLatestHistoryFeedbackAndScore(msg, 0);
                    }
                });
    }

    private int extractScore(String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{1,3})\\s*/\\s*100").matcher(text);
        if (m.find()) {
            try {
                int val = Integer.parseInt(m.group(1));
                if (val >= 0 && val <= 100) return val;
            } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    private void updateLatestHistoryFeedbackAndScore(String review, int score) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray raw = new JSONArray(prefs.getString(KEY_WEEKLY_HISTORY, "[]"));
            if (raw.length() > 0) {
                raw.getJSONObject(0).put("feedback", review);
                if (score > 0) {
                    raw.getJSONObject(0).put("score", score);
                }
                prefs.edit().putString(KEY_WEEKLY_HISTORY, raw.toString()).apply();
            }
        } catch (JSONException ignored) {}
    }

    private void showFeedbackCard() {
        cardFeedback.setAlpha(0f);
        cardFeedback.setVisibility(View.VISIBLE);
        cardFeedback.animate().alpha(1f).setDuration(250L).start();
    }

    /**
     * Saves completed practice work strictly to the private 7-day Weekly History
     * (NOT the public Portfolio) and automatically prunes entries older than 7 days.
     */
    private void saveToWeeklyHistory(String scriptOrTitle, String workDone, int score, String feedback) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        JSONArray cleaned = getPrunedWeeklyHistory(prefs, now);

        String firstLine = scriptOrTitle.split("\\n")[0].trim();
        try {
            JSONObject obj = new JSONObject();
            obj.put("track", track);
            obj.put("title", firstLine);
            obj.put("work", workDone);
            obj.put("score", score);
            obj.put("feedback", feedback);
            obj.put("timestamp", now);

            JSONArray updated = new JSONArray();
            updated.put(obj);
            for (int i = 0; i < cleaned.length(); i++) {
                updated.put(cleaned.get(i));
            }
            prefs.edit().putString(KEY_WEEKLY_HISTORY, updated.toString()).apply();
        } catch (JSONException ignored) {}
    }

    private JSONArray getPrunedWeeklyHistory(SharedPreferences prefs, long now) {
        JSONArray fresh = new JSONArray();
        try {
            JSONArray raw = new JSONArray(prefs.getString(KEY_WEEKLY_HISTORY, "[]"));
            boolean changed = false;
            for (int i = 0; i < raw.length(); i++) {
                JSONObject item = raw.getJSONObject(i);
                long ts = item.optLong("timestamp", 0L);
                if (now - ts <= ONE_WEEK_MS) {
                    fresh.put(item);
                } else {
                    changed = true;
                }
            }
            if (changed) {
                prefs.edit().putString(KEY_WEEKLY_HISTORY, fresh.toString()).apply();
            }
        } catch (JSONException ignored) {}
        return fresh;
    }

    private void openSideHistoryDrawer() {
        renderSideHistoryList();
        viewHistoryBackdrop.setAlpha(0f);
        viewHistoryBackdrop.setVisibility(View.VISIBLE);
        viewHistoryBackdrop.animate().alpha(1f).setDuration(180L).start();

        panelSideHistory.setVisibility(View.VISIBLE);
        panelSideHistory.setTranslationX(panelSideHistory.getWidth() > 0 ? panelSideHistory.getWidth() : 800f);
        panelSideHistory.animate().translationX(0f).setDuration(240L).start();
    }

    private void closeSideHistoryDrawer() {
        viewHistoryBackdrop.animate().alpha(0f).setDuration(180L)
                .withEndAction(() -> viewHistoryBackdrop.setVisibility(View.GONE)).start();
        panelSideHistory.animate().translationX(panelSideHistory.getWidth() > 0 ? panelSideHistory.getWidth() : 800f)
                .setDuration(220L)
                .withEndAction(() -> panelSideHistory.setVisibility(View.GONE)).start();
    }

    private void renderSideHistoryList() {
        containerSideHistoryItems.removeAllViews();
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        JSONArray history = getPrunedWeeklyHistory(prefs, now);

        int pad = dp(12);
        int mb = dp(10);

        boolean hasInProgress = (PreferencesFragment.TRACK_DIRECTION.equals(track) && !shotEntries.isEmpty())
                || (!PreferencesFragment.TRACK_DIRECTION.equals(track) && !cinemaClips.isEmpty());

        if (hasInProgress) {
            String title = PreferencesFragment.TRACK_DIRECTION.equals(track) && tvSampleScriptBody != null
                    ? tvSampleScriptBody.getText().toString().split("\\n")[0].trim()
                    : "Current Cinematography Setup";
            StringBuilder work = new StringBuilder();
            List<String> src = PreferencesFragment.TRACK_DIRECTION.equals(track) ? shotEntries : cinemaClips;
            for (String s : src) {
                work.append("• ").append(s).append('\n');
            }
            addSideHistoryCard(
                    "IN PROGRESS",
                    title,
                    src.size() + " item(s) added · Tap to inspect",
                    "#DC2626",
                    pad, mb,
                    () -> renderSideHistoryDetail(title, "IN PROGRESS", work.toString().trim(), "Not submitted yet.")
            );
        }

        if (!hasInProgress && history.length() == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText("No practice history yet.\nEntries stay for 7 days then auto-delete.");
            empty.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            empty.setTextSize(13f);
            empty.setPadding(dp(4), dp(24), dp(4), dp(12));
            containerSideHistoryItems.addView(empty);
            return;
        }

        for (int i = 0; i < history.length(); i++) {
            try {
                JSONObject o = history.getJSONObject(i);
                long ageMs = now - o.optLong("timestamp", now);
                int daysLeft = Math.max(1, (int) Math.ceil((ONE_WEEK_MS - ageMs) / (24.0 * 60.0 * 60.0 * 1000.0)));
                int score = o.optInt("score", 0);
                String badge = (i + 1) + ". " + o.optString("track")
                        + (score > 0 ? " · " + score + "/100" : "")
                        + " · " + daysLeft + "d left";
                String title = o.optString("title", "Practice");
                String work = o.optString("work", "");
                String feedback = o.optString("feedback", "");
                addSideHistoryCard(
                        badge,
                        title,
                        "Tap to view shots & AI review",
                        "#2B4FD8",
                        pad, mb,
                        () -> renderSideHistoryDetail(title, badge, work, feedback)
                );
            } catch (JSONException ignored) {}
        }
    }

    private void addSideHistoryCard(String badge, String title, String subtitle, String badgeColor,
                                    int pad, int mb, Runnable onClick) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_card);
        card.setElevation(dp(2));
        card.setPadding(pad, pad, pad, pad);
        card.setClickable(true);
        card.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = mb;
        card.setLayoutParams(lp);

        TextView tvBadge = new TextView(requireContext());
        tvBadge.setText(badge);
        tvBadge.setTextColor(android.graphics.Color.parseColor(badgeColor));
        tvBadge.setTextSize(10.5f);
        tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(title);
        tvTitle.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        tvTitle.setTextSize(13.5f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setPadding(0, dp(4), 0, 0);

        TextView tvSub = new TextView(requireContext());
        tvSub.setText(subtitle);
        tvSub.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
        tvSub.setTextSize(11.5f);
        tvSub.setPadding(0, dp(3), 0, 0);

        card.addView(tvBadge);
        card.addView(tvTitle);
        card.addView(tvSub);
        card.setOnClickListener(v -> onClick.run());
        containerSideHistoryItems.addView(card);
    }

    private void renderSideHistoryDetail(String title, String badge, String work, String feedback) {
        containerSideHistoryItems.removeAllViews();

        TextView btnBack = new TextView(requireContext());
        btnBack.setText("‹ Back to History List");
        btnBack.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
        btnBack.setTextSize(13f);
        btnBack.setTypeface(null, android.graphics.Typeface.BOLD);
        btnBack.setPadding(0, 0, 0, dp(12));
        btnBack.setOnClickListener(v -> renderSideHistoryList());
        containerSideHistoryItems.addView(btnBack);

        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_card);
        card.setElevation(dp(2));
        card.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView tvBadge = new TextView(requireContext());
        tvBadge.setText(badge);
        tvBadge.setTextColor(android.graphics.Color.parseColor("#DC2626"));
        tvBadge.setTextSize(11f);
        tvBadge.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(title);
        tvTitle.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setPadding(0, dp(6), 0, dp(10));

        TextView tvWorkLabel = new TextView(requireContext());
        tvWorkLabel.setText("WHAT YOU DID");
        tvWorkLabel.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
        tvWorkLabel.setTextSize(10.5f);
        tvWorkLabel.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvWork = new TextView(requireContext());
        tvWork.setText(work);
        tvWork.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_secondary));
        tvWork.setTextSize(12.5f);
        tvWork.setPadding(0, dp(4), 0, dp(12));

        TextView tvReviewLabel = new TextView(requireContext());
        tvReviewLabel.setText("CINEAI FEEDBACK");
        tvReviewLabel.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
        tvReviewLabel.setTextSize(10.5f);
        tvReviewLabel.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvReview = new TextView(requireContext());
        tvReview.setText(feedback);
        tvReview.setTextColor(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.sf_text_secondary));
        tvReview.setTextSize(12.5f);
        tvReview.setPadding(0, dp(4), 0, 0);

        card.addView(tvBadge);
        card.addView(tvTitle);
        card.addView(tvWorkLabel);
        card.addView(tvWork);
        card.addView(tvReviewLabel);
        card.addView(tvReview);
        containerSideHistoryItems.addView(card);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void updateModuleProgress() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String key;
        if (PreferencesFragment.TRACK_CINEMATOGRAPHY.equals(track)) {
            key = LearnFragment.KEY_PROGRESS_CINEMA;
        } else if (PreferencesFragment.TRACK_EDITING.equals(track)) {
            key = LearnFragment.KEY_PROGRESS_EDITING;
        } else {
            key = LearnFragment.KEY_PROGRESS_DIRECTION;
        }
        prefs.edit().putInt(key, 100).apply();
    }
}
