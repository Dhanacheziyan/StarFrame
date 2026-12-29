package com.starframe.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * Dedicated About StarFrame screen featuring mission, core features,
 * inline expandable Privacy Policy & Terms & Conditions sections,
 * and Contact Support.
 */
public class AboutStarFrameFragment extends Fragment {

    public AboutStarFrameFragment() {
        // Required empty public constructor
    }

    public static AboutStarFrameFragment newInstance() {
        return new AboutStarFrameFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_about_starframe, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        view.findViewById(R.id.btnAboutBack).setOnClickListener(v ->
                requireActivity().getSupportFragmentManager().popBackStack()
        );

        TextView rowPrivacy = view.findViewById(R.id.rowPrivacyPolicy);
        TextView bodyPrivacy = view.findViewById(R.id.tvPrivacyPolicyBody);
        TextView rowTerms = view.findViewById(R.id.rowTermsOfService);
        TextView bodyTerms = view.findViewById(R.id.tvTermsBody);

        rowPrivacy.setOnClickListener(v -> {
            boolean show = bodyPrivacy.getVisibility() != View.VISIBLE;
            bodyPrivacy.setVisibility(show ? View.VISIBLE : View.GONE);
            rowPrivacy.setText(show ? "Privacy Policy  ▴" : "Privacy Policy  ▾");
        });

        rowTerms.setOnClickListener(v -> {
            boolean show = bodyTerms.getVisibility() != View.VISIBLE;
            bodyTerms.setVisibility(show ? View.VISIBLE : View.GONE);
            rowTerms.setText(show ? "Terms & Conditions  ▴" : "Terms & Conditions  ▾");
        });

        view.findViewById(R.id.rowContactSupport).setOnClickListener(v -> {
            android.content.SharedPreferences prefs = requireContext()
                    .getSharedPreferences(SplashActivity.PREFS_NAME, android.content.Context.MODE_PRIVATE);
            String userName = prefs.getString(CreateAccountFragment.KEY_USER_NAME, "StarFrame User");
            String userEmail = prefs.getString(LoginFragment.KEY_USER_EMAIL, "");
            String supportEmail = "supportstarframe@gmail.com";

            String body = "Hello StarFrame Support Team,\n\n"
                    + "[Write your issue or feedback here]\n\n"
                    + "---\n"
                    + "User: " + userName
                    + (userEmail.isEmpty() ? "" : "\nEmail: " + userEmail)
                    + "\nApp Version: 1.0.0";

            Intent email = new Intent(Intent.ACTION_SENDTO);
            email.setData(Uri.parse("mailto:" + supportEmail));
            email.putExtra(Intent.EXTRA_EMAIL, new String[]{supportEmail});
            email.putExtra(Intent.EXTRA_SUBJECT, "StarFrame Support Request — " + userName);
            email.putExtra(Intent.EXTRA_TEXT, body);
            try {
                startActivity(Intent.createChooser(email, "Send email via…"));
            } catch (Exception e) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Contact Support")
                        .setMessage("No email app found.\n\nSend mail to:\n" + supportEmail)
                        .setPositiveButton("Copy Email", (d, w) -> {
                            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                    requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("Support Email", supportEmail));
                                android.widget.Toast.makeText(requireContext(), "Email copied!", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        })
                        .setNegativeButton("Close", null)
                        .show();
            }
        });
    }
}
