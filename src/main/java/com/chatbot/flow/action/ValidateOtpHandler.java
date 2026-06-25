package com.chatbot.flow.action;

import com.chatbot.flow.service.notification.NotificationService;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class ValidateOtpHandler implements FlowActionHandler {

    private final NotificationService notificationService;

    public ValidateOtpHandler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public String getActionKey() {
        return "VALIDATE_OTP";
    }

    @Override
    public void execute(Map<String, Object> context) {
        String enteredOtp = (String) context.get("enteredOtp");
        String mobile = (String) context.get("mobileNumber");
        if (mobile == null) {
            mobile = (String) context.get("policyMobile");
        }

        boolean valid = notificationService.validateOtp(mobile, null, enteredOtp);
        context.put("otpValid", valid);
        context.put("lastActionSuccess", valid);
    }
}
