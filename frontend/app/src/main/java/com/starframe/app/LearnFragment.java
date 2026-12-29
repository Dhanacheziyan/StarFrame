package com.starframe.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Screen 9A: Interactive visual learning modules for Direction, Cinematography,
 * and Editing (strictly NO third-party videos). Clicking a module displays an
 * interactive visual lesson diagram and launches PracticeSubmissionFragment.
 */
public class LearnFragment extends Fragment {

    public static final String KEY_PROGRESS_DIRECTION = "progress_direction";
    public static final String KEY_PROGRESS_CINEMA = "progress_cinematography";
    public static final String KEY_PROGRESS_EDITING = "progress_editing";
    public static final String KEY_PEER_LESSONS_JSON = "peer_lessons_json";

    private TextView tvLessonBadge;
    private TextView tvLessonTitle;
    private TextView tvLessonDiagram;
    private LinearLayout containerPeerLessons;
    private String selectedTrack = PreferencesFragment.TRACK_DIRECTION;

    public LearnFragment() {
        // Required empty public constructor
    }

    public static LearnFragment newInstance() {
        return new LearnFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_learn, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        loadProgress(view);

        view.findViewById(R.id.btnLearnBack).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(HomeFragment.newInstance());
            }
        });

        // Navigate strictly when the Start / Open button is clicked (not the card background)
        view.findViewById(R.id.btnStartDirection)
                .setOnClickListener(v -> openPracticeSubmission(PreferencesFragment.TRACK_DIRECTION));
        view.findViewById(R.id.btnStartCinema)
                .setOnClickListener(v -> openPracticeSubmission(PreferencesFragment.TRACK_CINEMATOGRAPHY));
        view.findViewById(R.id.btnStartEditing)
                .setOnClickListener(v -> openPracticeSubmission(PreferencesFragment.TRACK_EDITING));

        containerPeerLessons = view.findViewById(R.id.containerPeerLessons);
        // View-only preview until the full Peer Teach & Share feature update launches.
        seedPeerLessonsIfEmpty();
        renderPeerLessons();
    }

    private void seedPeerLessonsIfEmpty() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.contains(KEY_PEER_LESSONS_JSON)) {
            return;
        }
        JSONArray defaults = new JSONArray();
        try {
            defaults.put(makePeerLesson("Arjun K.", "Direction", "Staging Tension with Silence", "Hold 2 seconds on the listener's reaction before cutting back to dialogue."));
            defaults.put(makePeerLesson("Meera S.", "Cinematography", "Negative Fill on Daylight Interiors", "Use black floppy flags opposite the window to instantly create cinematic contrast."));
        } catch (JSONException ignored) {}
        prefs.edit().putString(KEY_PEER_LESSONS_JSON, defaults.toString()).apply();
    }

    private JSONObject makePeerLesson(String author, String track, String title, String notes) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("author", author);
        o.put("track", track);
        o.put("title", title);
        o.put("notes", notes);
        return o;
    }

    private void showTeachDialog() {
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(4));

        EditText etTitle = new EditText(requireContext());
        etTitle.setHint("Lesson / Tip Title");
        EditText etTrack = new EditText(requireContext());
        etTrack.setHint("Track (Direction / Cinematography / Editing)");
        EditText etNotes = new EditText(requireContext());
        etNotes.setHint("What do you want to teach fellow filmmakers?");
        etNotes.setMinLines(3);

        form.addView(etTitle);
        form.addView(etTrack);
        form.addView(etNotes);

        new AlertDialog.Builder(requireContext())
                .setTitle("Teach & Share a Lesson")
                .setView(form)
                .setPositiveButton("Share Lesson", (d, w) -> {
                    String title = etTitle.getText().toString().trim();
                    String notes = etNotes.getText().toString().trim();
                    if (TextUtils.isEmpty(title) || TextUtils.isEmpty(notes)) {
                        Toast.makeText(requireContext(), "Enter title & lesson notes", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String track = etTrack.getText().toString().trim();
                    SharedPreferences prefs = requireContext()
                            .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
                    String author = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "StarFrame Creator");
                    try {
                        JSONArray arr = new JSONArray(prefs.getString(KEY_PEER_LESSONS_JSON, "[]"));
                        JSONArray updated = new JSONArray();
                        updated.put(makePeerLesson(author, track.isEmpty() ? selectedTrack : track, title, notes));
                        for (int i = 0; i < arr.length(); i++) {
                            updated.put(arr.get(i));
                        }
                        prefs.edit().putString(KEY_PEER_LESSONS_JSON, updated.toString()).apply();
                    } catch (JSONException ignored) {}
                    Toast.makeText(requireContext(), "Lesson shared with the community!", Toast.LENGTH_SHORT).show();
                    renderPeerLessons();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void renderPeerLessons() {
        containerPeerLessons.removeAllViews();
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_PEER_LESSONS_JSON, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String author = o.optString("author");
                String track = o.optString("track");
                String title = o.optString("title");
                String notes = o.optString("notes");

                LinearLayout card = new LinearLayout(requireContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_white_card);
                card.setElevation(dp(2));
                card.setPadding(dp(14), dp(14), dp(14), dp(14));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(12);
                card.setLayoutParams(lp);

                TextView tvMeta = new TextView(requireContext());
                tvMeta.setText(track.toUpperCase() + "  ·  Shared by " + author);
                tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
                tvMeta.setTextSize(10.5f);
                tvMeta.setTypeface(null, Typeface.BOLD);

                TextView tvTitle = new TextView(requireContext());
                tvTitle.setText(title);
                tvTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
                tvTitle.setTextSize(14.5f);
                tvTitle.setTypeface(null, Typeface.BOLD);
                tvTitle.setPadding(0, dp(4), 0, 0);

                TextView tvNotes = new TextView(requireContext());
                tvNotes.setText(notes);
                tvNotes.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_secondary));
                tvNotes.setTextSize(12.5f);
                tvNotes.setPadding(0, dp(6), 0, 0);

                card.addView(tvMeta);
                card.addView(tvTitle);
                card.addView(tvNotes);
                containerPeerLessons.addView(card);
            }
        } catch (JSONException ignored) {}
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            loadProgress(getView());
        }
    }

    private void loadProgress(View root) {
        // Percentage progress bars intentionally removed for continuous open practice.
    }

    private void showLesson(String track) {
        selectedTrack = track;
        if (PreferencesFragment.TRACK_CINEMATOGRAPHY.equals(track)) {
            tvLessonBadge.setText("VISUAL LESSON · CINEMATOGRAPHY");
            tvLessonTitle.setText("3-Point Lighting Setup Diagram");
            tvLessonDiagram.setText(
                    "      [RIM / BACK LIGHT 5600K]\n"
                            + "               \\\n"
                            + "  [FILL] ──► (SUBJECT) ◄── [KEY 45° 3200K]\n"
                            + "                ▲\n"
                            + "         [CAMERA · 35mm T1.5]"
            );
        } else if (PreferencesFragment.TRACK_EDITING.equals(track)) {
            tvLessonBadge.setText("VISUAL LESSON · EDITING");
            tvLessonTitle.setText("J-Cut & L-Cut Sequence Timeline");
            tvLessonDiagram.setText(
                    "V1: [== SHOT A (Wide) ==][== SHOT B (CU) ==]\n"
                            + "A1: [==== AMBIENT BED ====]  [=== LINE ===]\n"
                            + "A2:             [── J-CUT AUDIO PRE-LAP ──►]"
            );
        } else {
            tvLessonBadge.setText("VISUAL LESSON · DIRECTION");
            tvLessonTitle.setText("Script Blocking & 180° Axis Diagram");
            tvLessonDiagram.setText(
                    "  [CAM A: 24mm WS]       [CAM B: 50mm OTS]\n"
                            + "         \\                       /\n"
                            + "      (ACTOR 1) ── 180° AXIS ── (ACTOR 2)\n"
                            + "   Keep cameras on one side for continuity."
            );
        }
    }

    private void openPracticeSubmission(String track) {
        if (!isAdded()) {
            return;
        }

        Fragment target = PreferencesFragment.TRACK_EDITING.equals(track)
                ? StarFrameEditorFragment.newInstance()
                : PracticeSubmissionFragment.newInstance(track);

        requireActivity()
                .getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(
                        android.R.anim.fade_in,
                        android.R.anim.fade_out,
                        android.R.anim.fade_in,
                        android.R.anim.fade_out
                )
                .replace(R.id.fragmentContainer, target)
                .addToBackStack("learn")
                .commit();
    }
}
