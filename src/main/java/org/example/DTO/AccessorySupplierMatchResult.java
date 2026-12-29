package org.example.DTO;

import java.util.Collections;
import java.util.List;

public class AccessorySupplierMatchResult {
    public static final String NONE = "NONE";
    public static final String UNIQUE = "UNIQUE";
    public static final String MULTIPLE = "MULTIPLE";

    private String status;
    private int candidateCount;
    private String flCode;
    private String message;
    private List<AccessorySupplierCandidate> candidates;

    public static AccessorySupplierMatchResult of(String status, List<AccessorySupplierCandidate> candidates,
                                                  String message) {
        AccessorySupplierMatchResult result = new AccessorySupplierMatchResult();
        result.status = status;
        result.candidates = candidates == null ? Collections.emptyList() : candidates;
        result.candidateCount = result.candidates.size();
        if (UNIQUE.equals(status) && result.candidateCount == 1) {
            result.flCode = result.candidates.get(0).getFlCode();
        }
        result.message = message;
        return result;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getFlCode() { return flCode; }
    public void setFlCode(String flCode) { this.flCode = flCode; }
    public int getCandidateCount() { return candidateCount; }
    public void setCandidateCount(int candidateCount) { this.candidateCount = candidateCount; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public List<AccessorySupplierCandidate> getCandidates() { return candidates; }
    public void setCandidates(List<AccessorySupplierCandidate> candidates) { this.candidates = candidates; }
}
