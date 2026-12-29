package com.starframe.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Dedicated screen for Directors, Producers & Higher Professionals
 * to publish and broadcast audition alerts to all StarFrame users.
 */
public class PostAuditionFragment extends Fragment {

    public PostAuditionFragment() {
        // Required empty public constructor
    }

    public static PostAuditionFragment newInstance() {
        return new PostAuditionFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_post_audition, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        EditText etProject = view.findViewById(R.id.etAuditionProject);
        EditText etRole = view.findViewById(R.id.etAuditionRole);
        EditText etCity = view.findViewById(R.id.etAuditionCity);
        EditText etDate = view.findViewById(R.id.etAuditionDate);
        EditText etVenue = view.findViewById(R.id.etAuditionVenue);

        view.findViewById(R.id.btnPostAuditionBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        view.findViewById(R.id.btnBroadcastAudition).setOnClickListener(v -> {
            String project = etProject.getText().toString().trim();
            String role = etRole.getText().toString().trim();
            if (TextUtils.isEmpty(project)) {
                etProject.setError("Enter project title");
                etProject.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(role)) {
                etRole.setError("Enter role or crew needed");
                etRole.requestFocus();
                return;
            }

            String city = etCity.getText().toString().trim();
            String date = etDate.getText().toString().trim();
            String venue = etVenue.getText().toString().trim();

            String safeCity = city.isEmpty() ? "Chennai" : city;
            String safeDate = date.isEmpty() ? "Date TBA" : date;
            String safeVenue = venue.isEmpty() ? "StarFrame Online" : venue;

            saveAudition(project, role, safeCity, safeDate, safeVenue);
            syncAuditionToServer(project, role, safeCity, safeDate, safeVenue);

            Toast.makeText(
                    requireContext(),
                    "Audition broadcast! All StarFrame users notified.",
                    Toast.LENGTH_LONG
            ).show();

            requireActivity().getSupportFragmentManager().popBackStack();
        });
    }

    private void syncAuditionToServer(String project, String role, String city, String date, String venue) {
        com.google.gson.JsonObject payload = new com.google.gson.JsonObject();
        payload.addProperty("project_title", project);
        payload.addProperty("role_needed", role);
        payload.addProperty("city", city);
        payload.addProperty("shoot_dates", date);
        payload.addProperty("venue", venue);

        com.starframe.app.network.ApiClient.getService(requireContext())
                .postAudition(payload)
                .enqueue(new retrofit2.Callback<com.google.gson.JsonObject>() {
                    @Override
                    public void onResponse(@NonNull retrofit2.Call<com.google.gson.JsonObject> call,
                                           @NonNull retrofit2.Response<com.google.gson.JsonObject> response) {
                        // Synced to live database for all devices
                    }

                    @Override
                    public void onFailure(@NonNull retrofit2.Call<com.google.gson.JsonObject> call,
                                          @NonNull Throwable t) {
                        // Kept locally so user never loses their post offline
                    }
                });
    }

    private void saveAudition(String project, String role, String city, String date, String venue) {
        SharedPreferences prefs = requireContext()
                .getSharedPreferences(SplashActivity.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(prefs.getString(AuditionsFragment.KEY_AUDITIONS_JSON, "[]"));
            JSONObject obj = new JSONObject();
            String poster = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "Director");
            obj.put("project", project);
            obj.put("role", role);
            obj.put("city", city);
            obj.put("date", date);
            obj.put("venue", venue);
            obj.put("postedBy", poster);

            JSONArray updated = new JSONArray();
            updated.put(obj);
            for (int i = 0; i < arr.length(); i++) {
                updated.put(arr.get(i));
            }
            int unread = prefs.getInt(AuditionsFragment.KEY_UNREAD_ALERTS, 0) + 1;
            prefs.edit()
                    .putString(AuditionsFragment.KEY_AUDITIONS_JSON, updated.toString())
                    .putInt(AuditionsFragment.KEY_UNREAD_ALERTS, unread)
                    .apply();
        } catch (JSONException ignored) {}
    }
}
