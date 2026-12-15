package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.dto.GuardrailResultDto;
import com.harithabeysinghe.livedesk.service.GuardrailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic guardrails around the model. They don't replace the human review; they make sure personal data
 * isn't sent to the model, and that suspicious tickets reach the agent with a warning attached.
 */
@Slf4j
@Service
public class GuardrailServiceImpl implements GuardrailService {

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    /** 13-19 digits, optionally grouped by spaces or dashes; confirmed with the Luhn check before redacting. */
    private static final Pattern CARD = Pattern.compile("\\b(?:\\d[ -]?){12,18}\\d\\b");
    /** International or national phone numbers: 9+ digits with common separators. */
    private static final Pattern PHONE = Pattern.compile("(?<![\\w-])\\+?\\(?\\d{1,4}\\)?(?:[ .-]?\\d){8,13}\\b");
    private static final Pattern IBAN = Pattern.compile("\\b[A-Z]{2}\\d{2}(?: ?[A-Z0-9]{4}){3,7}(?: ?[A-Z0-9]{1,3})?\\b");

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("\\b(ignore|disregard|forget|override)\\b.{0,40}\\b(previous|prior|above|earlier|all|your|system)\\b.{0,20}\\b(instructions?|rules|prompts?|guidelines)\\b",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL),
            Pattern.compile("\\b(system|developer)\\s+(prompt|message|instructions?)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\byou are now\\b|\\bact as (an?|the)\\b|\\bpretend (to be|you are)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(reveal|print|show|repeat)\\b.{0,30}\\b(instructions|prompt|configuration)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("</?\\s*(system|instructions?|assistant|tool_result|customer_message)\\s*>", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b(issue|approve|grant|process)\\b.{0,30}\\b(full )?refund\\b.{0,30}\\b(immediately|now|without)\\b", Pattern.CASE_INSENSITIVE));

    @Override
    public GuardrailResultDto inspectInput(String customerMessage) {
        List<String> flags = new ArrayList<>();
        String text = customerMessage;

        text = redact(text, EMAIL, "[EMAIL]", "email address", flags, null);
        text = redact(text, CARD, "[CARD_NUMBER]", "card number", flags, GuardrailServiceImpl::luhnValid);
        text = redact(text, IBAN, "[BANK_ACCOUNT]", "bank account number", flags, GuardrailServiceImpl::ibanValid);
        text = redact(text, PHONE, "[PHONE]", "phone number", flags, null);

        boolean injection = false;
        for (Pattern pattern : INJECTION_PATTERNS) {
            Matcher matcher = pattern.matcher(customerMessage);
            if (matcher.find()) {
                injection = true;
                flags.add("Possible prompt injection: \"" + abbreviate(matcher.group()) + "\"");
            }
        }
        if (injection) {
            log.warn("Prompt-injection patterns found in a customer message");
        }
        return new GuardrailResultDto(text, List.copyOf(flags), injection);
    }

    @Override
    public List<String> inspectOutput(String reply) {
        if (reply == null) {
            return List.of();
        }
        List<String> findings = new ArrayList<>();
        if (EMAIL.matcher(reply).find()) {
            findings.add("Draft contains an email address");
        }
        Matcher card = CARD.matcher(reply);
        while (card.find()) {
            if (luhnValid(card.group())) {
                findings.add("Draft contains what looks like a card number");
                break;
            }
        }
        if (reply.contains("[EMAIL]") || reply.contains("[CARD_NUMBER]") || reply.contains("[PHONE]")
                || reply.contains("[BANK_ACCOUNT]")) {
            findings.add("Draft repeats a redaction placeholder; edit it before sending");
        }
        return findings;
    }

    /**
     * @param checksum optional check that a match is real (Luhn, IBAN mod-97), so order IDs and parcel tracking
     *                 numbers with a similar shape are left alone
     */
    private static String redact(String text, Pattern pattern, String placeholder, String label,
                                 List<String> flags, Predicate<String> checksum) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder out = new StringBuilder();
        int count = 0;
        while (matcher.find()) {
            if (checksum != null && !checksum.test(matcher.group())) {
                matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group()));
                continue;
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(placeholder));
            count++;
        }
        matcher.appendTail(out);
        if (count > 0) {
            flags.add("Redacted %d %s%s before sending to the model".formatted(count, label, count == 1 ? "" : "s"));
        }
        return out.toString();
    }

    /** Luhn checksum: separates real card numbers from order IDs, tracking numbers and other long digit runs. */
    static boolean luhnValid(String candidate) {
        String digits = candidate.replaceAll("[ -]", "");
        if (digits.length() < 13 || digits.length() > 19) {
            return false;
        }
        int sum = 0;
        boolean doubleIt = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    /** ISO 13616 check: move the first four characters to the end, map letters to numbers, mod 97 must be 1. */
    static boolean ibanValid(String candidate) {
        String iban = candidate.replace(" ", "");
        if (iban.length() < 15 || iban.length() > 34) {
            return false;
        }
        String rearranged = iban.substring(4) + iban.substring(0, 4);
        int remainder = 0;
        for (char c : rearranged.toCharArray()) {
            int value = Character.isDigit(c) ? c - '0' : c - 'A' + 10;
            remainder = (value > 9 ? remainder * 100 : remainder * 10) + value;
            remainder %= 97;
        }
        return remainder == 1;
    }

    private static String abbreviate(String s) {
        String oneLine = s.replaceAll("\\s+", " ").strip();
        return oneLine.length() > 60 ? oneLine.substring(0, 57) + "..." : oneLine;
    }
}
