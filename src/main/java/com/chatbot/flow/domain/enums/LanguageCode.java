package com.chatbot.flow.domain.enums;

public enum LanguageCode {
    EN("en"),
    HI("hi"),
    TA("ta");

    private final String code;

    LanguageCode(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static LanguageCode fromCode(String code) {
        if (code == null) {
            return EN;
        }
        for (LanguageCode value : values()) {
            if (value.code.equalsIgnoreCase(code)) {
                return value;
            }
        }
        return EN;
    }
}
