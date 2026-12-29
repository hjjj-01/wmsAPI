package org.example.DTO;

import java.math.BigDecimal;
import java.util.List;

public class FabricLocationStocktakeRequest {
    public Long taskId;
    public Integer revision;
    public List<String> boxCodes;
    public Integer userId;
    public String fabricCode;
    public BigDecimal weight;
    public boolean confirmMissing;
    public boolean mine;
    public int pageNum = 1;
    public int pageSize = 20;
    public String boxCode;
    public String status;
    public String exception;
}
