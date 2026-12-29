package org.example.DTO;

import java.util.List;

public class AccessorySupplierMatchRequest {
    private String flName;
    private String flColor;
    private String flType;
    /** 批量导入匹配入参；前端按生产单明细顺序传入。 */
    private List<AccessorySupplierMatchItem> accessoriesList;

    public String getFlName() { return flName; }
    public void setFlName(String flName) { this.flName = flName; }
    public String getFlColor() { return flColor; }
    public void setFlColor(String flColor) { this.flColor = flColor; }
    public String getFlType() { return flType; }
    public void setFlType(String flType) { this.flType = flType; }
    public List<AccessorySupplierMatchItem> getAccessoriesList() { return accessoriesList; }
    public void setAccessoriesList(List<AccessorySupplierMatchItem> accessoriesList) { this.accessoriesList = accessoriesList; }
}
