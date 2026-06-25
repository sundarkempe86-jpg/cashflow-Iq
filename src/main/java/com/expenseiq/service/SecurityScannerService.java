package com.expenseiq.service;

import com.expenseiq.model.Transaction;
import java.util.regex.Pattern;

public class SecurityScannerService {

    // XSS — script tags and javascript: protocol
    private static final Pattern XSS = Pattern.compile(
        "<script[^>]*>.*?</script>|javascript:|on\\w+\\s*=",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    // SQL Injection — UNION, OR 1=1, DROP, comment sequences
    private static final Pattern SQLI = Pattern.compile(
        "(?i)(\\bUNION\\b.*\\bSELECT\\b|\\bOR\\b\\s+['\"]?1['\"]?\\s*=\\s*['\"]?1|--\\s|;\\s*DROP|;\\s*DELETE|;\\s*INSERT|xp_)",
        Pattern.CASE_INSENSITIVE
    );

    // Phishing — suspicious keywords in URLs + malicious TLDs
    private static final Pattern PHISHING = Pattern.compile(
        "https?://\\S*(login|verify|secure|update|account|bank|paypal|amazon)\\S*|" +
        "https?://\\S+\\.(xyz|top|click|gq|tk|ml|cf|ga|pw)(/|\\s|$)",
        Pattern.CASE_INSENSITIVE
    );

    // Typosquatting — common brand misspellings
    private static final Pattern TYPOSQUAT = Pattern.compile(
        "(?i)(paypa[^l]|amazo[^n]|goog[^l]e|facebo+k|micros[^o]ft|netfl[^i]x)",
        Pattern.CASE_INSENSITIVE
    );

    public void scanTransactionText(Transaction transaction) {
        String text = transaction.getDescription();
        if (text == null || text.isBlank()) {
            transaction.setSecurityStatus("CLEAN");
            transaction.setThreatDetails(null);
            return;
        }
        if (XSS.matcher(text).find()) {
            flag(transaction, "XSS Script Injection Attempt Detected");
        } else if (SQLI.matcher(text).find()) {
            flag(transaction, "SQL Injection Pattern Detected");
        } else if (TYPOSQUAT.matcher(text).find()) {
            flag(transaction, "Typosquatting / Brand Impersonation Detected");
        } else if (PHISHING.matcher(text).find()) {
            flag(transaction, "Malicious Phishing URL Detected");
        } else {
            transaction.setSecurityStatus("CLEAN");
            transaction.setThreatDetails(null);
        }
    }

    private void flag(Transaction t, String detail) {
        t.setSecurityStatus("FLAGGED");
        t.setThreatDetails(detail);
    }
}
