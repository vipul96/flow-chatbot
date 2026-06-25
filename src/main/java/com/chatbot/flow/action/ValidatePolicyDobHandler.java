package com.chatbot.flow.action;

import com.chatbot.flow.service.policy.PolicyService;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ValidatePolicyDobHandler implements FlowActionHandler {

    private final PolicyService policyService;

    public ValidatePolicyDobHandler(PolicyService policyService) {
        this.policyService = policyService;
    }

    @Override
    public String getActionKey() {
        return "VALIDATE_POLICY_DOB";
    }

    @Override
    public void execute(Map<String, Object> context) {
        String policyNumber = (String) context.get("policyNumber");
        String dob = (String) context.get("insuredDob");
        boolean valid = policyService.validatePolicyAndDob(policyNumber, dob);

        context.put("policyValid", valid);
        context.put("lastActionSuccess", valid);

        if (valid) {
            policyService.findPolicyByNumber(policyNumber).ifPresent(policy -> {
                context.put("selectedPolicy", policy.getPolicyNumber());
                context.put("insuredName", policy.getInsuredName());
                context.put("policyMobile", policy.getMobileNumber());
            });
        }
    }
}
