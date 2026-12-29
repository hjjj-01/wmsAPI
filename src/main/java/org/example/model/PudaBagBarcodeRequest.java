package org.example.model;

public class PudaBagBarcodeRequest {
    private String person;
    private String spec;
    private String warehouse;
    private Long printNums;

    public String getPerson() {
        return person;
    }

    public void setPerson(String person) {
        this.person = person;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public String getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(String warehouse) {
        this.warehouse = warehouse;
    }

    public Long getPrintNums() {
        return printNums;
    }

    public void setPrintNums(Long printNums) {
        this.printNums = printNums;
    }
}
