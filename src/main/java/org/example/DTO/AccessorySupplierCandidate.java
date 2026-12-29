package org.example.DTO;

public class AccessorySupplierCandidate {
    private String flCode;
    private String flAllName;
    private String supplier;

    public AccessorySupplierCandidate() {
    }

    public AccessorySupplierCandidate(String flCode, String flAllName, String supplier) {
        this.flCode = flCode;
        this.flAllName = flAllName;
        this.supplier = supplier;
    }

    public String getFlCode() { return flCode; }
    public void setFlCode(String flCode) { this.flCode = flCode; }
    public String getFlAllName() { return flAllName; }
    public void setFlAllName(String flAllName) { this.flAllName = flAllName; }
    public String getSupplier() { return supplier; }
    public void setSupplier(String supplier) { this.supplier = supplier; }
}
