package com.starframe.app;

import android.text.TextUtils;
import android.util.Patterns;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Validates that users enter genuine, non-disposable email addresses on Login & Sign Up.
 * Note: Client-side checks block fake/temp/placeholder IDs immediately.
 * Full real-inbox ownership verification happens via the backend email verification link / OTP.
 */
public final class EmailValidator {

    private static final Set<String> BLOCKED_DOMAINS = new HashSet<>(Arrays.asList(
            "mailinator.com", "tempmail.com", "temp-mail.org", "temp-mail.io",
            "yopmail.com", "10minutemail.com", "guerrillamail.com", "sharklasers.com",
            "trashmail.com", "dispostable.com", "getnada.com", "fakeinbox.com",
            "throwawaymail.com", "maildrop.cc", "mintemail.com", "mytemp.email",
            "example.com", "example.org", "test.com", "fake.com", "abc.com",
            "mail.com.fake", "email.com", "none.com", "invalid.com"
    ));

    private static final Set<String> BLOCKED_PREFIXES = new HashSet<>(Arrays.asList(
            "fake", "test", "dummy", "asdf", "qwerty", "abc", "xyz", "123", "1234",
            "12345", "123456", "temp", "spam", "noreply", "no-reply"
    ));

    private static final Set<String> BLOCKED_KEYWORDS_IN_DOMAIN = new HashSet<>(Arrays.asList(
            "tempmail", "temp-mail", "throwaway", "disposable", "mailinator",
            "guerrillamail", "yopmail", "10minute", "fakeinbox", "trashmail"
    ));

    private EmailValidator() {}

    /**
     * Returns null if valid, or a clear user-facing error message if rejected.
     */
    public static String validate(String rawEmail) {
        if (TextUtils.isEmpty(rawEmail)) {
            return "Enter your original email address";
        }
        String email = rawEmail.trim().toLowerCase(Locale.US);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            return "Enter a valid email address";
        }

        int atIdx = email.indexOf('@');
        if (atIdx <= 0 || atIdx == email.length() - 1) {
            return "Enter a valid email address";
        }
        String local = email.substring(0, atIdx);
        String domain = email.substring(atIdx + 1);

        if (local.length() < 3) {
            return "Use your real email address";
        }
        if (BLOCKED_PREFIXES.contains(local)) {
            return "Placeholder / fake email IDs are not allowed";
        }
        if (BLOCKED_DOMAINS.contains(domain)) {
            return "Temporary or fake email domains are not allowed. Use Gmail / Outlook / real email.";
        }
        for (String bad : BLOCKED_KEYWORDS_IN_DOMAIN) {
            if (domain.contains(bad)) {
                return "Temporary or disposable email IDs are not allowed";
            }
        }
        // Reject repeated garbage like aaa@gmail.com or 111@gmail.com
        if (local.matches("(.)\\1{2,}")) {
            return "Use your original email address";
        }
        return null;
    }
}
