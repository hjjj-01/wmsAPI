package org.example.DTO;

import java.util.List;

public class LocationDriftRequest {
    public String storageCode;
    public String flCode;
    public String flAllName;
    public String batchId;
    public String status;
    public String operatorName;
    public String startDate;
    public String endDate;
    public Integer pageNum;
    public Integer pageSize;
    public List<Item> items;

    public static class Item {
        public String flCode;
        public String status;
    }
}
