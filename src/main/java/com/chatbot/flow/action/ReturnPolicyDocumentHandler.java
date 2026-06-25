package com.chatbot.flow.action;

import com.chatbot.flow.service.policy.PolicyService;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ReturnPolicyDocumentHandler implements FlowActionHandler {

    private final PolicyService policyService;

    public ReturnPolicyDocumentHandler(PolicyService policyService) {
        this.policyService = policyService;
    }

    @Override
    public String getActionKey() {
        return "RETURN_POLICY_DOCUMENT";
    }

    @Override
    public void execute(Map<String, Object> context) {
        String policyNumber = policyService.resolveSelectedPolicy(context)
                .map(policy -> policy.getPolicyNumber())
                .orElse((String) context.getOrDefault("selectedPolicy", context.get("policyNumber")));

        if (policyNumber == null || policyNumber.isBlank()) {
            context.put("lastActionSuccess", false);
            return;
        }

        context.put("selectedPolicy", policyNumber);
        context.put("documentUrl", policyService.getDocumentUrl(policyNumber));
        context.put("lastActionSuccess", true);
    }
}
