package org.example.model;

public class PudaBagDeleteRequest {
    private Integer pdBagId;
    private String stock;
    private String password;

    public Integer getPdBagId() {
        return pdBagId;
    }

    public void setPdBagId(Integer pdBagId) {
        this.pdBagId = pdBagId;
    }

    public String getStock() {
        return stock;
    }

    public void setStock(String stock) {
        this.stock = stock;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
