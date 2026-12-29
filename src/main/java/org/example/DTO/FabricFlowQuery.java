package org.example.DTO;

/** 面料流水只读查询条件。 */
public class FabricFlowQuery {
    public String fabricCode;
    public String fabricName;
    public String storageCode;
    public String operator;
    public String type;
    public String startDate;
    public String endDate;
    public int pageNum = 1;
    public int pageSize = 50;
    public Long snapshotId;
}
