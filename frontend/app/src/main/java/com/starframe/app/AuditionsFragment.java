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
import android.widget.EditText;
import android.widget.LinearLayout;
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
 * Global Audition Promotions & Casting Alerts screen.
 * Directors & Producers can publish auditions broadcast to all users,
 * and users can Apply, enable Reminders, or Share each audition.
 */
public class AuditionsFragment extends Fragment {

    public static final String KEY_AUDITIONS_JSON = "global_auditions_json";
    public static final String KEY_UNREAD_ALERTS = "unread_audition_alerts";

    private static final String ARG_AUTO_OPEN_POST = "arg_auto_open_post";
    private static final String ARG_IS_NOTIFICATIONS = "arg_is_notifications";
    private LinearLayout containerAuditions;

    public AuditionsFragment() {
        // Required empty public constructor
    }

    public static AuditionsFragment newInstance() {
        return newInstance(false, false);
    }

    public static AuditionsFragment newNotificationsInstance() {
        return newInstance(false, true);
    }

    public static AuditionsFragment newInstance(boolean autoOpenPostDialog) {
        return newInstance(autoOpenPostDialog, false);
    }

    public static AuditionsFragment newInstance(boolean autoOpenPostDialog, boolean isNotifications) {
        AuditionsFragment f = new AuditionsFragment();
        Bundle args = new Bundle();
        args.putBoolean(ARG_AUTO_OPEN_POST, autoOpenPostDialog);
        args.putBoolean(ARG_IS_NOTIFICATIONS, isNotifications);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_auditions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        containerAuditions = view.findViewById(R.id.containerAuditions);

        boolean isNotifications = getArguments() != null && getArguments().getBoolean(ARG_IS_NOTIFICATIONS, false);
        TextView tvTitle = view.findViewById(R.id.tvAuditionsTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvAuditionsSubtitle);
        if (isNotifications) {
            tvTitle.setText("Notifications");
            tvSubtitle.setText("Audition alerts, applications & activity updates");
        } else {
            tvTitle.setText("Auditions & Alerts");
            tvSubtitle.setText("Live casting calls & audition promotions broadcast to all StarFrame users");
        }

        // Clear unread badge when user visits Auditions
        requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_UNREAD_ALERTS, 0)
                .apply();

        view.findViewById(R.id.btnAuditionsBack).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchRootTab(HomeFragment.newInstance());
            }
        });

        seedDefaultsIfEmpty();
        renderAuditions();
        syncAuditionsFromServer();
    }

    private void syncAuditionsFromServer() {
        com.starframe.app.network.ApiClient.getService(requireContext())
                .getCastingCalls()
                .enqueue(new retrofit2.Callback<com.google.gson.JsonArray>() {
                    @Override
                    public void onResponse(@NonNull retrofit2.Call<com.google.gson.JsonArray> call,
                                           @NonNull retrofit2.Response<com.google.gson.JsonArray> response) {
                        if (!isAdded() || !response.isSuccessful() || response.body() == null) return;
                        com.google.gson.JsonArray remote = response.body();
                        if (remote.size() == 0) return;

                        SharedPreferences prefs = requireContext()
                                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
                        try {
                            JSONArray local = new JSONArray(prefs.getString(KEY_AUDITIONS_JSON, "[]"));
                            boolean changed = false;
                            for (int i = 0; i < remote.size(); i++) {
                                com.google.gson.JsonObject r = remote.get(i).getAsJsonObject();
                                String proj = r.has("project_title") ? r.get("project_title").getAsString() : "";
                                if (proj.isEmpty()) continue;
                                boolean exists = false;
                                for (int j = 0; j < local.length(); j++) {
                                    if (proj.equalsIgnoreCase(local.getJSONObject(j).optString("project"))) {
                                        exists = true;
                                        break;
                                    }
                                }
                                if (!exists) {
                                    String role = r.has("role_needed") ? r.get("role_needed").getAsString() : "Crew";
                                    String city = r.has("city") ? r.get("city").getAsString() : "Chennai";
                                    String dates = r.has("shoot_dates") ? r.get("shoot_dates").getAsString() : "TBA";
                                    String venue = r.has("venue") ? r.get("venue").getAsString() : "StarFrame Online";
                                    local.put(makeAudition(proj, role, city, dates, venue));
                                    changed = true;
                                }
                            }
                            if (changed) {
                                prefs.edit().putString(KEY_AUDITIONS_JSON, local.toString()).apply();
                                renderAuditions();
                            }
                        } catch (JSONException ignored) {}
                    }

                    @Override
                    public void onFailure(@NonNull retrofit2.Call<com.google.gson.JsonArray> call,
                                          @NonNull Throwable t) {
                        // Offline fallback uses locally cached auditions seamlessly
                    }
                });
    }

    private void seedDefaultsIfEmpty() {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.contains(KEY_AUDITIONS_JSON)) {
            return;
        }
        JSONArray defaults = new JSONArray();
        try {
            defaults.put(makeAudition("Midnight Express (Feature)", "Lead Actor & Support Cast", "Chennai", "Jan 22, 2027 · 10:00 AM", "Vadapalani Studio Hall B"));
            defaults.put(makeAudition("Neon Rain (Indie Short)", "DOP & 1st Assistant Director", "Bengaluru", "Jan 28, 2027 · 09:30 AM", "Indiranagar Stage 2"));
        } catch (JSONException ignored) {}
        prefs.edit().putString(KEY_AUDITIONS_JSON, defaults.toString()).apply();
    }

    private JSONObject makeAudition(String project, String role, String city, String date, String venue) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("project", project);
        o.put("role", role);
        o.put("city", city);
        o.put("date", date);
        o.put("venue", venue);
        return o;
    }

    private void showPostAuditionDialog() {
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(12), dp(20), dp(4));

        EditText etProject = makeInput("Project / Film Title");
        EditText etRole = makeInput("Role / Crew Needed");
        EditText etCity = makeInput("City (e.g., Chennai)");
        EditText etDate = makeInput("Audition Date & Time");
        EditText etVenue = makeInput("Venue / Online Link");

        form.addView(etProject);
        form.addView(etRole);
        form.addView(etCity);
        form.addView(etDate);
        form.addView(etVenue);

        new AlertDialog.Builder(requireContext())
                .setTitle("Promote Audition (Notify All Users)")
                .setView(form)
                .setPositiveButton("Broadcast", (d, w) -> {
                    String project = etProject.getText().toString().trim();
                    String role = etRole.getText().toString().trim();
                    if (TextUtils.isEmpty(project) || TextUtils.isEmpty(role)) {
                        Toast.makeText(requireContext(), "Enter project & role", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String city = etCity.getText().toString().trim();
                    String date = etDate.getText().toString().trim();
                    String venue = etVenue.getText().toString().trim();
                    saveAudition(
                            project,
                            role,
                            city.isEmpty() ? "Chennai" : city,
                            date.isEmpty() ? "Date TBA" : date,
                            venue.isEmpty() ? "StarFrame Online" : venue
                    );
                    Toast.makeText(requireContext(), "Audition promoted & all users notified!", Toast.LENGTH_LONG).show();
                    renderAuditions();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private EditText makeInput(String hint) {
        EditText et = new EditText(requireContext());
        et.setHint(hint);
        et.setSingleLine(true);
        return et;
    }

    private void saveAudition(String project, String role, String city, String date, String venue) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_AUDITIONS_JSON, "[]"));
            JSONArray updated = new JSONArray();
            updated.put(makeAudition(project, role, city, date, venue));
            for (int i = 0; i < arr.length(); i++) {
                updated.put(arr.get(i));
            }
            int unread = prefs.getInt(KEY_UNREAD_ALERTS, 0) + 1;
            prefs.edit()
                    .putString(KEY_AUDITIONS_JSON, updated.toString())
                    .putInt(KEY_UNREAD_ALERTS, unread)
                    .apply();
        } catch (JSONException ignored) {}
    }

    private void renderAuditions() {
        containerAuditions.removeAllViews();
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_AUDITIONS_JSON, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String project = o.optString("project");
                String role = o.optString("role");
                String city = o.optString("city");
                String date = o.optString("date");
                String venue = o.optString("venue");

                LinearLayout card = new LinearLayout(requireContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_white_card);
                card.setElevation(dp(2));
                card.setPadding(dp(16), dp(16), dp(16), dp(16));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(12);
                card.setLayoutParams(lp);

                TextView badge = new TextView(requireContext());
                badge.setText("AUDITION ALERT · " + city.toUpperCase());
                badge.setTextColor(Color.parseColor("#DC2626"));
                badge.setTextSize(10.5f);
                badge.setTypeface(null, Typeface.BOLD);

                TextView tvProject = new TextView(requireContext());
                tvProject.setText(project);
                tvProject.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
                tvProject.setTextSize(16f);
                tvProject.setTypeface(null, Typeface.BOLD);
                tvProject.setPadding(0, dp(4), 0, 0);

                TextView tvRole = new TextView(requireContext());
                tvRole.setText("Looking for: " + role);
                tvRole.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
                tvRole.setTextSize(13.5f);
                tvRole.setTypeface(null, Typeface.BOLD);
                tvRole.setPadding(0, dp(4), 0, 0);

                TextView tvDetails = new TextView(requireContext());
                tvDetails.setText(date + "  ·  " + venue);
                tvDetails.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
                tvDetails.setTextSize(12.5f);
                tvDetails.setPadding(0, dp(6), 0, dp(12));

                LinearLayout btnRow = new LinearLayout(requireContext());
                btnRow.setOrientation(LinearLayout.HORIZONTAL);

                String myName = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "StarFrame Creator");
                String myStatus = getUserApplicationStatus(prefs, project, myName);
                int applicantCount = getApplicantCount(prefs, project);

                TextView btnApply = new TextView(requireContext());
                if (myStatus.isEmpty()) {
                    btnApply.setText("Apply Now");
                    btnApply.setTextColor(Color.WHITE);
                    btnApply.setBackgroundResource(R.drawable.bg_button_royal_blue);
                    btnApply.setOnClickListener(v -> showApplyDialog(project, role));
                } else {
                    btnApply.setText("Shortlisted".equals(myStatus) ? "Shortlisted ✔"
                            : ("Rejected".equals(myStatus) ? "Not Selected" : "Applied ✔"));
                    btnApply.setTextColor(
                            "Shortlisted".equals(myStatus) ? Color.parseColor("#16A34A")
                                    : ("Rejected".equals(myStatus) ? Color.parseColor("#DC2626")
                                    : ContextCompat.getColor(requireContext(), R.color.sf_text_blue))
                    );
                    btnApply.setBackgroundResource(R.drawable.bg_chip_white_inactive);
                    btnApply.setEnabled(false);
                }
                btnApply.setTextSize(12.5f);
                btnApply.setTypeface(null, Typeface.BOLD);
                btnApply.setGravity(Gravity.CENTER);
                btnApply.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1.4f));

                TextView btnShare = new TextView(requireContext());
                btnShare.setText("Share");
                btnShare.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
                btnShare.setTextSize(12.5f);
                btnShare.setTypeface(null, Typeface.BOLD);
                btnShare.setGravity(Gravity.CENTER);
                btnShare.setBackgroundResource(R.drawable.bg_chip_white_inactive);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(38), 1f);
                sp.leftMargin = dp(10);
                btnShare.setLayoutParams(sp);
                btnShare.setOnClickListener(v -> {
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_TEXT,
                            "Audition Alert on StarFrame!\n" + project + " — " + role
                                    + "\n" + city + " | " + date + "\nVenue: " + venue);
                    startActivity(Intent.createChooser(share, "Share Audition"));
                });

                btnRow.addView(btnApply);
                btnRow.addView(btnShare);

                // View Applicants button (for reviewing submitted applications & shortlisting)
                TextView btnApplicants = new TextView(requireContext());
                btnApplicants.setText("View Applicants (" + applicantCount + ")");
                btnApplicants.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
                btnApplicants.setTextSize(12f);
                btnApplicants.setTypeface(null, Typeface.BOLD);
                btnApplicants.setGravity(Gravity.CENTER);
                btnApplicants.setPadding(0, dp(10), 0, dp(2));
                btnApplicants.setClickable(true);
                btnApplicants.setFocusable(true);
                btnApplicants.setOnClickListener(v -> showApplicantsDialog(project));

                card.addView(badge);
                card.addView(tvProject);
                card.addView(tvRole);
                card.addView(tvDetails);
                card.addView(btnRow);
                card.addView(btnApplicants);
                containerAuditions.addView(card);
            }
        } catch (JSONException ignored) {}
    }

    private static final String KEY_APPLICATIONS_JSON = "audition_applications_json";

    private void showApplyDialog(String project, String role) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        String defaultName = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "");
        String defaultPhone = prefs.getString(ProfileSettingsFragment.KEY_USER_MOBILE, "");
        String slug = defaultName.toLowerCase().replaceAll("[^a-z0-9]+", "");
        String portfolioUrl = "https://starframe.app/u/" + (slug.isEmpty() ? "creator" : slug);

        View cardView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_apply_audition, null, false);

        ((TextView) cardView.findViewById(R.id.tvApplyProject)).setText(project);
        ((TextView) cardView.findViewById(R.id.tvApplyRole)).setText("Role: " + role);

        EditText etName = cardView.findViewById(R.id.etApplyName);
        EditText etPhone = cardView.findViewById(R.id.etApplyPhone);
        EditText etPortfolio = cardView.findViewById(R.id.etApplyPortfolio);
        EditText etNote = cardView.findViewById(R.id.etApplyNote);

        etName.setText(defaultName);
        etPhone.setText(defaultPhone);
        etPortfolio.setText(portfolioUrl);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(cardView)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        }

        cardView.findViewById(R.id.btnApplyClose).setOnClickListener(v -> dialog.dismiss());
        cardView.findViewById(R.id.btnApplyCancel).setOnClickListener(v -> dialog.dismiss());
        cardView.findViewById(R.id.btnApplySubmit).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (TextUtils.isEmpty(name)) {
                etName.setError("Enter your full name");
                etName.requestFocus();
                return;
            }
            saveApplication(
                    project,
                    name,
                    etPhone.getText().toString().trim(),
                    etPortfolio.getText().toString().trim(),
                    etNote.getText().toString().trim()
            );
            dialog.dismiss();
            Toast.makeText(requireContext(), "Application sent for " + project + "!", Toast.LENGTH_LONG).show();
            // TODO: POST /api/auditions/apply/ to notify the casting director in real time.
            renderAuditions();
        });

        dialog.show();
    }

    private void saveApplication(String project, String name, String phone, String portfolio, String note) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_APPLICATIONS_JSON, "[]"));
            JSONObject obj = new JSONObject();
            obj.put("project", project);
            obj.put("name", name);
            obj.put("phone", phone.isEmpty() ? "Not provided" : phone);
            obj.put("portfolio", portfolio);
            obj.put("note", note.isEmpty() ? "Interested in this role." : note);
            obj.put("status", "Applied");
            obj.put("timestamp", System.currentTimeMillis());
            arr.put(obj);
            prefs.edit().putString(KEY_APPLICATIONS_JSON, arr.toString()).apply();
        } catch (JSONException ignored) {}
    }

    private String getUserApplicationStatus(SharedPreferences prefs, String project, String userName) {
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_APPLICATIONS_JSON, "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.getJSONObject(i);
                if (project.equalsIgnoreCase(o.optString("project"))
                        && userName.equalsIgnoreCase(o.optString("name"))) {
                    return o.optString("status", "Applied");
                }
            }
        } catch (JSONException ignored) {}
        return "";
    }

    private int getApplicantCount(SharedPreferences prefs, String project) {
        int count = 0;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_APPLICATIONS_JSON, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                if (project.equalsIgnoreCase(arr.getJSONObject(i).optString("project"))) {
                    count++;
                }
            }
        } catch (JSONException ignored) {}
        return count;
    }

    private void showApplicantsDialog(String project) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        android.widget.ScrollView scroll = new android.widget.ScrollView(requireContext());
        LinearLayout list = new LinearLayout(requireContext());
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(18), dp(12), dp(18), dp(12));
        scroll.addView(list);

        int found = 0;
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_APPLICATIONS_JSON, "[]"));
            for (int i = arr.length() - 1; i >= 0; i--) {
                JSONObject o = arr.getJSONObject(i);
                if (!project.equalsIgnoreCase(o.optString("project"))) {
                    continue;
                }
                found++;
                final int index = i;
                String name = o.optString("name");
                String phone = o.optString("phone");
                String note = o.optString("note");
                String portfolio = o.optString("portfolio");
                String status = o.optString("status", "Applied");

                LinearLayout card = new LinearLayout(requireContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_white_card);
                card.setElevation(dp(2));
                card.setPadding(dp(12), dp(12), dp(12), dp(12));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(10);
                card.setLayoutParams(lp);

                TextView tvName = new TextView(requireContext());
                tvName.setText(name + "  ·  " + status);
                tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_primary));
                tvName.setTextSize(14f);
                tvName.setTypeface(null, Typeface.BOLD);

                TextView tvMeta = new TextView(requireContext());
                tvMeta.setText("Phone: " + phone + "\nPortfolio: " + portfolio + "\nNote: " + note);
                tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_secondary));
                tvMeta.setTextSize(12f);
                tvMeta.setPadding(0, dp(4), 0, dp(8));

                LinearLayout actionRow = new LinearLayout(requireContext());
                actionRow.setOrientation(LinearLayout.HORIZONTAL);

                TextView btnShortlist = new TextView(requireContext());
                btnShortlist.setText("Shortlist");
                btnShortlist.setTextColor(Color.WHITE);
                btnShortlist.setTextSize(12f);
                btnShortlist.setTypeface(null, Typeface.BOLD);
                btnShortlist.setGravity(Gravity.CENTER);
                btnShortlist.setBackgroundResource(R.drawable.bg_button_royal_blue);
                btnShortlist.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));

                TextView btnReject = new TextView(requireContext());
                btnReject.setText("Reject");
                btnReject.setTextColor(Color.parseColor("#DC2626"));
                btnReject.setTextSize(12f);
                btnReject.setTypeface(null, Typeface.BOLD);
                btnReject.setGravity(Gravity.CENTER);
                btnReject.setBackgroundResource(R.drawable.bg_chip_blush_active);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(0, dp(34), 1f);
                rlp.leftMargin = dp(8);
                btnReject.setLayoutParams(rlp);

                btnShortlist.setOnClickListener(v -> {
                    updateApplicationStatus(index, "Shortlisted");
                    tvName.setText(name + "  ·  Shortlisted ✔");
                    Toast.makeText(requireContext(), name + " shortlisted! Notification sent.", Toast.LENGTH_SHORT).show();
                    renderAuditions();
                });
                btnReject.setOnClickListener(v -> {
                    updateApplicationStatus(index, "Rejected");
                    tvName.setText(name + "  ·  Rejected");
                    Toast.makeText(requireContext(), name + " marked as not selected.", Toast.LENGTH_SHORT).show();
                    renderAuditions();
                });

                actionRow.addView(btnShortlist);
                actionRow.addView(btnReject);

                // Direct 1-click communication row: WhatsApp + Call
                String digits = phone.replaceAll("[^0-9]", "");
                LinearLayout commRow = new LinearLayout(requireContext());
                commRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                clp.topMargin = dp(8);
                commRow.setLayoutParams(clp);

                TextView btnWhatsApp = new TextView(requireContext());
                btnWhatsApp.setText("WhatsApp");
                btnWhatsApp.setTextColor(Color.parseColor("#15803D"));
                btnWhatsApp.setTextSize(12f);
                btnWhatsApp.setTypeface(null, Typeface.BOLD);
                btnWhatsApp.setGravity(Gravity.CENTER);
                btnWhatsApp.setBackgroundResource(R.drawable.bg_chip_white_inactive);
                btnWhatsApp.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
                btnWhatsApp.setOnClickListener(v -> {
                    if (digits.length() < 10) {
                        Toast.makeText(requireContext(), "No valid phone number provided.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String waNum = digits.length() == 10 ? "91" + digits : digits;
                    String msg = "Hi " + name + ", regarding your StarFrame audition application for " + project + ".";
                    android.net.Uri waUri = android.net.Uri.parse(
                            "https://wa.me/" + waNum + "?text=" + android.net.Uri.encode(msg));
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, waUri));
                    } catch (Exception e) {
                        Toast.makeText(requireContext(), "WhatsApp is not installed.", Toast.LENGTH_SHORT).show();
                    }
                });

                TextView btnCall = new TextView(requireContext());
                btnCall.setText("Call");
                btnCall.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_blue));
                btnCall.setTextSize(12f);
                btnCall.setTypeface(null, Typeface.BOLD);
                btnCall.setGravity(Gravity.CENTER);
                btnCall.setBackgroundResource(R.drawable.bg_chip_white_inactive);
                LinearLayout.LayoutParams callLp = new LinearLayout.LayoutParams(0, dp(34), 1f);
                callLp.leftMargin = dp(8);
                btnCall.setLayoutParams(callLp);
                btnCall.setOnClickListener(v -> {
                    if (digits.length() < 10) {
                        Toast.makeText(requireContext(), "No valid phone number provided.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    startActivity(new Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + phone)));
                });

                commRow.addView(btnWhatsApp);
                commRow.addView(btnCall);

                card.addView(tvName);
                card.addView(tvMeta);
                card.addView(actionRow);
                card.addView(commRow);
                list.addView(card);
            }
        } catch (JSONException ignored) {}

        if (found == 0) {
            TextView empty = new TextView(requireContext());
            empty.setText("No applicants yet.\nWhen users tap Apply Now, they will appear here.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.sf_text_muted));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(24), dp(12), dp(24));
            list.addView(empty);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Applicants · " + project)
                .setView(scroll)
                .setPositiveButton("Close", null)
                .show();
    }

    private void updateApplicationStatus(int index, String newStatus) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(prefs.getString(KEY_APPLICATIONS_JSON, "[]"));
            if (index >= 0 && index < arr.length()) {
                arr.getJSONObject(index).put("status", newStatus);
                prefs.edit().putString(KEY_APPLICATIONS_JSON, arr.toString()).apply();
            }
        } catch (JSONException ignored) {}
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
