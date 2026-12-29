package org.example.DTO;

import java.util.List;

public class FabricInfoChangeRequest {
    public Long id;
    public Integer fabricId;
    public String fabricCode;
    public Details original;
    public Details proposed;
    public String status;
    public Integer pageNum;
    public Integer pageSize;

    public static class Details {
        public String fabricName;
        public String fabricColor;
        public String fabricWidth;
    }

    public static class BatchEdit {
        public List<SelectedFabric> materials;
        public Details proposed;
    }

    public static class SelectedFabric {
        public Integer fabricId;
        public Details original;
    }
}
