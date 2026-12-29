package org.example.DTO;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

@JsonPropertyOrder({"sourceNo", "targetStyle", "count", "flNames"})
public class OutboundAccessoryWebhookItem {
    private String sourceNo;
    private String targetStyle;
    private String count;
    private List<String> flNames;

    public String getSourceNo() {
        return sourceNo;
    }

    public void setSourceNo(String sourceNo) {
        this.sourceNo = sourceNo;
    }

    public String getTargetStyle() {
        return targetStyle;
    }

    public void setTargetStyle(String targetStyle) {
        this.targetStyle = targetStyle;
    }

    public String getCount() {
        return count;
    }

    public void setCount(String count) {
        this.count = count;
    }

    public List<String> getFlNames() {
        return flNames;
    }

    public void setFlNames(List<String> flNames) {
        this.flNames = flNames;
    }
}
