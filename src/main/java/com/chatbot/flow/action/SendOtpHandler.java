package com.chatbot.flow.action;

import com.chatbot.flow.service.notification.NotificationService;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class SendOtpHandler implements FlowActionHandler {

    private final NotificationService notificationService;

    public SendOtpHandler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public String getActionKey() {
        return "SEND_OTP";
    }

    @Override
    public void execute(Map<String, Object> context) {
        String mobile = resolveMobile(context);
        var result = notificationService.sendOtp(mobile, null);

        context.put("otpSent", result.isSuccess());
        context.put("mockOtp", notificationService.getDemoOtp());
        context.put("otpReferenceId", result.getReferenceId());
        context.put("lastActionSuccess", result.isSuccess());
    }

    private String resolveMobile(Map<String, Object> context) {
        String mobile = (String) context.get("mobileNumber");
        if (mobile != null && !mobile.isBlank()) {
            return mobile;
        }
        return (String) context.get("policyMobile");
    }
}
