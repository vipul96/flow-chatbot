package com.chatbot.flow.action;

import com.chatbot.flow.service.policy.PolicyService;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class FetchPoliciesByMobileHandler implements FlowActionHandler {

    private final PolicyService policyService;

    public FetchPoliciesByMobileHandler(PolicyService policyService) {
        this.policyService = policyService;
    }

    @Override
    public String getActionKey() {
        return "FETCH_POLICIES_BY_MOBILE";
    }

    @Override
    public void execute(Map<String, Object> context) {
        String mobile = policyService.resolveMobileFromContext(context);
        var policies = policyService.findPoliciesByMobile(mobile);
        policyService.populatePolicyContext(context, policies);
        context.put("lastActionSuccess", !policies.isEmpty());
        if (policies.isEmpty()) {
            context.put("actionError", "No policies found for mobile: " + mobile);
        }
    }
}
