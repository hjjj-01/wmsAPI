package org.example.model;

/** Keeps the legacy bagGetName request and response fields for existing print clients. */
public class PudaBagName {
    private Integer pdBagId;
    private Long printNums;
    private String person;
    private String warehouse;
    private String spec;
    private String personName;

    public Integer getPdBagId() {
        return pdBagId;
    }

    public void setPdBagId(Integer pdBagId) {
        this.pdBagId = pdBagId;
    }

    public Long getPrintNums() {
        return printNums;
    }

    public void setPrintNums(Long printNums) {
        this.printNums = printNums;
    }

    public String getPerson() {
        return person;
    }

    public void setPerson(String person) {
        this.person = person;
    }

    public String getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(String warehouse) {
        this.warehouse = warehouse;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public String getPersonName() {
        return personName;
    }

    public void setPersonName(String personName) {
        this.personName = personName;
    }
}
