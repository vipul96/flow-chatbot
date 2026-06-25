package com.chatbot.flow.service.policy;

import com.chatbot.flow.domain.model.PolicySummary;
import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class PolicyService {

    /**
     * Demo registered mobile — use this when testing "same number chatting" flow.
     * Enter 9876543210 and confirm "Yes" for registered mobile.
     */
    public static final String DEMO_CHAT_MOBILE = "9876543210";

    /**
     * Demo alternate registered mobile — use when customer says number is NOT their registered mobile,
     * then enters this number and completes OTP to fetch another insured's policies.
     */
    public static final String DEMO_OTHER_INSURED_MOBILE = "9123456780";

    private final Map<String, List<PolicySummary>> policiesByMobile = new LinkedHashMap<>();
    private final Map<String, PolicySummary> policiesByNumber = new LinkedHashMap<>();

    @PostConstruct
    void seedDummyPolicies() {
        // Scenario 1: Same mobile chatting (self policies)
        policiesByMobile.put(DEMO_CHAT_MOBILE, List.of(
                new PolicySummary(
                        "12345671287",
                        "Rajesh Kumar",
                        DEMO_CHAT_MOBILE,
                        "15-06-1985",
                        "Super Star",
                        "Self"),
                new PolicySummary(
                        "124125612512",
                        "Rajesh Kumar",
                        DEMO_CHAT_MOBILE,
                        "15-06-1985",
                        "Health Assure",
                        "Self")));

        // Scenario 2: Different registered mobile (other insured — spouse)
        policiesByMobile.put(DEMO_OTHER_INSURED_MOBILE, List.of(
                new PolicySummary(
                        "12345671288",
                        "Priya Sharma",
                        DEMO_OTHER_INSURED_MOBILE,
                        "22-03-1990",
                        "Super Star",
                        "Spouse"),
                new PolicySummary(
                        "124125612513",
                        "Priya Sharma",
                        DEMO_OTHER_INSURED_MOBILE,
                        "22-03-1990",
                        "Health Assure",
                        "Spouse")));

        indexPolicies();
    }

    public String resolveMobileFromContext(Map<String, Object> context) {
        for (String key : List.of("confirmedMobile", "mobileNumber", "channelMobile", "policyMobile")) {
            String mobile = asString(context.get(key));
            if (mobile != null && !mobile.isBlank()) {
                return normalizeMobile(mobile);
            }
        }
        return null;
    }

    public List<PolicySummary> findPoliciesByMobile(String mobileNumber) {
        if (mobileNumber == null || mobileNumber.isBlank()) {
            return List.of();
        }
        return new ArrayList<>(policiesByMobile.getOrDefault(normalizeMobile(mobileNumber), List.of()));
    }

    public Optional<PolicySummary> findPolicyByNumber(String policyNumber) {
        if (policyNumber == null || policyNumber.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(policiesByNumber.get(normalizePolicyNumber(policyNumber)));
    }

    public boolean validatePolicyAndDob(String policyNumber, String dateOfBirth) {
        return findPolicyByNumber(policyNumber)
                .map(policy -> policy.getDateOfBirth().equals(dateOfBirth))
                .orElse(false);
    }

    public String getDocumentUrl(String policyNumber) {
        return "https://docs.example.com/policy/" + normalizePolicyNumber(policyNumber) + ".pdf";
    }

    public void populatePolicyContext(Map<String, Object> context, List<PolicySummary> policies) {
        List<String> policyNumbers = policies.stream().map(PolicySummary::getPolicyNumber).toList();
        List<String> displayOptions = policies.stream().map(PolicySummary::displayLabel).toList();

        context.put("policies", policyNumbers);
        context.put("policyDisplayOptions", displayOptions);
        context.put("policyCount", policyNumbers.size());

        if (!policies.isEmpty()) {
            context.put("insuredName", policies.get(0).getInsuredName());
            context.put("policyMobile", policies.get(0).getMobileNumber());
        }
    }

    public Optional<PolicySummary> resolveSelectedPolicy(Map<String, Object> context) {
        String selected = (String) context.get("selectedPolicy");
        if (selected != null) {
            return findPolicyByNumber(selected);
        }
        String policyNumber = (String) context.get("policyNumber");
        if (policyNumber != null) {
            return findPolicyByNumber(policyNumber);
        }
        return Optional.empty();
    }

    private void indexPolicies() {
        policiesByMobile.values().forEach(policies ->
                policies.forEach(policy -> policiesByNumber.put(normalizePolicyNumber(policy.getPolicyNumber()), policy)));
    }

    private String normalizePolicyNumber(String policyNumber) {
        return policyNumber == null ? "" : policyNumber.trim();
    }

    private String normalizeMobile(String mobile) {
        String digits = mobile.replaceAll("\\D", "");
        if (digits.length() > 10 && digits.startsWith("91")) {
            digits = digits.substring(digits.length() - 10);
        }
        return digits;
    }

    private String asString(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String text) {
            return text.trim();
        }
        if (value instanceof Number number) {
            return String.valueOf(number.longValue());
        }
        return String.valueOf(value).trim();
    }
}
