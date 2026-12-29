package org.example.model;

public class PudaCompany {
    private final String companyId;
    private final String companyName;
    private final String companyShortEn;

    public PudaCompany(String companyId, String companyName, String companyShortEn) {
        this.companyId = companyId;
        this.companyName = companyName;
        this.companyShortEn = companyShortEn;
    }

    public String getCompanyId() {
        return companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getCompanyShortEn() {
        return companyShortEn;
    }
}
