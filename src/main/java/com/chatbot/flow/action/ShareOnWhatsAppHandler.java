package com.chatbot.flow.action;

import com.chatbot.flow.service.notification.NotificationService;
import com.chatbot.flow.service.policy.PolicyService;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ShareOnWhatsAppHandler implements FlowActionHandler {

    private final NotificationService notificationService;
    private final PolicyService policyService;

    public ShareOnWhatsAppHandler(NotificationService notificationService, PolicyService policyService) {
        this.notificationService = notificationService;
        this.policyService = policyService;
    }

    @Override
    public String getActionKey() {
        return "SHARE_ON_WHATSAPP";
    }

    @Override
    public void execute(Map<String, Object> context) {
        String mobile = (String) context.get("policyMobile");
        if (mobile == null) {
            mobile = (String) context.get("mobileNumber");
        }

        String policyNumber = policyService.resolveSelectedPolicy(context)
                .map(policy -> policy.getPolicyNumber())
                .orElse((String) context.get("selectedPolicy"));
        String documentUrl = (String) context.get("documentUrl");

        var result = notificationService.sharePolicyOnWhatsApp(mobile, policyNumber, documentUrl);
        context.put("whatsappShared", result.isSuccess());
        context.put("whatsappReferenceId", result.getReferenceId());
        context.put("lastActionSuccess", result.isSuccess());
    }
}
