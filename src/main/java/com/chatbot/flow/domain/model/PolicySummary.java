package com.chatbot.flow.domain.model;

public class PolicySummary {

    private String policyNumber;
    private String insuredName;
    private String mobileNumber;
    private String dateOfBirth;
    private String productType;
    private String relationship;

    public PolicySummary() {
    }

    public PolicySummary(
            String policyNumber,
            String insuredName,
            String mobileNumber,
            String dateOfBirth,
            String productType,
            String relationship) {
        this.policyNumber = policyNumber;
        this.insuredName = insuredName;
        this.mobileNumber = mobileNumber;
        this.dateOfBirth = dateOfBirth;
        this.productType = productType;
        this.relationship = relationship;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
    }

    public String getInsuredName() {
        return insuredName;
    }

    public void setInsuredName(String insuredName) {
        this.insuredName = insuredName;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public void setDateOfBirth(String dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
    }

    public String getProductType() {
        return productType;
    }

    public void setProductType(String productType) {
        this.productType = productType;
    }

    public String getRelationship() {
        return relationship;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }

    public String displayLabel() {
        return policyNumber + " - " + insuredName + " (" + productType + ")";
    }
}
