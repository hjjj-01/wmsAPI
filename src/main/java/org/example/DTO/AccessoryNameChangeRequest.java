package org.example.DTO;

public class AccessoryNameChangeRequest {
    public Long id;
    public String flCode;
    public Names original;
    public Names proposed;
    public String status;
    public Integer pageNum;
    public Integer pageSize;

    public static class Names {
        public String flName;
        public String flColor;
        public String flType;
    }
}
