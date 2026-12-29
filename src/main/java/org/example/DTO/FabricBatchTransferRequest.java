package org.example.DTO;

import org.example.model.Fabric;
import java.util.List;

/** 将选中的在架面料统一移至目标跺脚架。 */
public class FabricBatchTransferRequest {
    public String targetRackCode;
    public List<Fabric> selections;
}
