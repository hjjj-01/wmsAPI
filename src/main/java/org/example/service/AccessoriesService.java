package org.example.service;

import com.sun.org.apache.xpath.internal.operations.Or;
import org.example.DTO.PickingListDTO;
import org.example.model.*;
import org.example.repository.AccessoriesRepository;
import org.example.tools.JwtTool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AccessoriesService {
    @Autowired
    private AccessoriesRepository accessoriesRepository;
    public List<Accessories> searchName(String flName) {
        return accessoriesRepository.searchName(flName);
    }
    @Autowired
    private BatchNoService batchNoService;
    @Autowired
    private FeiShuPushService feiShuPushService;

    public String searchCode(String flName) {
        return accessoriesRepository.searchCode(flName);
    }
    //码换名称
    public String codetoName(Accessories accessories){
        if(accessories.getMaterialType() == 1){
            return accessoriesRepository.codetoName(accessories);
        }else{
            return accessoriesRepository.codetoNameML(accessories);
        }
    }
    //打印获取面料信息
    public List<Fabric> searchFabricInfo(Fabric fabric){
        return accessoriesRepository.searchFabricInfo(fabric);
    }
    public String commitBox(List<Accessories> flList,String createTime,Integer materialType){
        if(materialType == 1){
            return accessoriesRepository.commitBox(flList,createTime);
        }else {
            return accessoriesRepository.commitBoxML(flList,createTime);
        }
    }
    public List<Object> searchBox(Accessories accessories){
        if(accessories.getMaterialType() == 1){
            return accessoriesRepository.searchBox(accessories);
        }else{
            return accessoriesRepository.searchBoxML(accessories);
        }
    }
    public Map<String,Object> searchBoxData(Accessories accessories){
        int offset = (accessories.getPageNum()-1) * accessories.getPageSize();
        if(accessories.getMaterialType() == 1){
            return accessoriesRepository.searchFlBoxData(accessories,offset);
        }else{
            return accessoriesRepository.searchMlBoxData(accessories,offset);
        }
    }
    public Map<String,Object> selectFlDetailList(Accessories accessories){
        Integer offset = (accessories.getPageNum()-1) * accessories.getPageSize();
        return accessoriesRepository.selectFlDetailList(offset,accessories);
    }
    public Map<String,Object> selectFlDetailListStockTask(Accessories accessories){
        return accessoriesRepository.selectFlDetailListStockTask(accessories);
    }
    public boolean addFlDetail(Accessories accessories){
        accessories.setFlCode("FL"+batchNoService.flBatchNo());
        return accessoriesRepository.addFlDetail(accessories) > 0;
    }
    public boolean Register(String userName,String userPwd,String nickName,String createTime){
        int count = accessoriesRepository.selectUser(userName);
        if(count > 0){
            throw new RuntimeException("用户已存在");
        }else {
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            String encodedPassword = encoder.encode(userPwd);
            return accessoriesRepository.Register(userName,encodedPassword,nickName,createTime) > 0;
        }
    }
    public Map<String,Object> login(String userName,String userPwd){
        Map<String,Object> response = new HashMap<>();
        int count = accessoriesRepository.selectUser(userName);
        if(count > 0){
            List<User> user = accessoriesRepository.selectPwd(userName);
            BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
            if(encoder.matches(userPwd,user.get(0).getUserPwd())){
                response.put("nickName",user.get(0).getNickName());
                response.put("userId",user.get(0).getId());
                // 权限控制：Token 绑定用户身份，权限由 JwtFilter 实时加载。
                response.put("token", JwtTool.generateToken(userName, user.get(0).getId()));
                return response;
            }else{
                throw new RuntimeException("密码错误");
            }
        }else{
            throw new RuntimeException("用户不存在");
        }
    }
    public Map<String, Object> selectUserList(User user){
        int offset = (user.getPageNum() - 1 ) * user.getPageSize();
        return accessoriesRepository.selectUserList(user,offset);
    }
    public Map<String, Object> checkBoxList(Accessories accessories){
        int offset = (accessories.getPageNum() - 1 ) * accessories.getPageSize();
        return accessoriesRepository.checkBoxList(accessories,offset);
    }
    public List<Accessories> checkBoxDetail(Accessories accessories){
        return accessoriesRepository.checkBoxDetail(accessories);
    }
    public boolean tuningWave(TuningWave tuningWave){
        return accessoriesRepository.tuningWave(tuningWave) > 0;
    }
    public Map<String, Object> tuningWaveList(TuningWave tuningWave){
        int offset = (tuningWave.getPageNum() - 1 ) * tuningWave.getPageSize();
        return accessoriesRepository.tuningWaveList(tuningWave,offset);
    }
    public List<Accessories> tuningWaveDetail( Accessories accessories){
        return accessoriesRepository.tuningWaveDetail(accessories);
    }

    public Map<String,Object> selectPositionList(Storage storage){
        int offset = (storage.getPageNum() - 1) * storage.getPageSize();
        return accessoriesRepository.selectPositionList(storage,offset);
    }

    /// ///////////////////////////////////////////////////////////////////
    public List<Fabric> searchFabricName(String fabricName) {
        return accessoriesRepository.searchFabricName(fabricName);
    }
    public String searchFabricCode(Fabric fabric) {
        return accessoriesRepository.searchFabricCode(fabric);
    }
    public boolean deleteBoxDetail(Accessories accessories){
        return accessoriesRepository.deleteBoxDetail(accessories) > 0;
    }
    //辅料上架
    @Transactional
    public boolean accessoriesShelving(Accessories accessories){
        List<Accessories> storageList = accessoriesRepository.getStorageList(accessories);
        if(!storageList.isEmpty()){
            //判断库存表是否存在对应记录，存在更新，不存在新增
            int accessoriesList = accessoriesRepository.selectAccessoriesStorageData(accessories);
            int storage_id = storageList.get(0).getId();
            List<Accessories> accessories1 = accessoriesRepository.selectAwaitCode(accessories);
            if(accessories1.isEmpty()){
                System.out.println("这款辅料没有等料的");
            }else {
                String flName = accessories1.get(0).getFlName();
                String flColor = accessories1.get(0).getFlColor();
                String flType = accessories1.get(0).getFlType();
                BigDecimal storageNumber = accessories.getStorageNumber();
                feiShuPushService.sendAccessoriesAwaitCode(flName,flColor,flType,accessories1,storageNumber);
            }
            if(accessoriesList > 0){
                accessoriesRepository.updateAccessoriesStorage(accessories);
                return accessoriesRepository.insertAccessoriesFlow(accessories,storage_id) > 0;
            }else{
                accessoriesRepository.insertAccessoriesStorage(accessories,storage_id);
                return accessoriesRepository.insertAccessoriesFlow(accessories,storage_id) > 0;
            }
        }else{
            throw new RuntimeException("该库位不存在");
        }

    }

    //辅料下架
    @Transactional
    public boolean accessoriesDelist(Accessories accessories){
        //库存下架
        int result = accessoriesRepository.accessoriesDelist(accessories);
        //验证库存是否存在
        List<Accessories> storageList = accessoriesRepository.getStorageList(accessories);
        Integer storage_id = storageList.get(0).getId();
        if(result > 0){
            accessories.setStorageNumber(accessories.getStorageNumber().negate());
            return accessoriesRepository.insertAccessoriesFlow(accessories,storage_id) > 0;
        }else{
            throw new RuntimeException("该库位没有该辅料或下架数量超出实际库存");
        }
    }
    //面料上架
    @Transactional
    public boolean fabricShelving(Fabric fabric){
        List<Fabric> fabricList = accessoriesRepository.selectFabricStorageData(fabric);
        //如果不存在插入，如果存在，判断是否已下架
        if(!fabricList.isEmpty()){
            int complete = fabricList.get(0).getComplete();
            String fabricBoxCode = fabricList.get(0).getFabricBoxCode();
            //0为已下架，则再次上架。未下架不能上架
            if(complete == 0){
                return accessoriesRepository.updateFabricStorage(fabric) > 0;
            }else{
                throw new RuntimeException("该面料已上架，在"+fabricBoxCode+"铁架");
            }
        }else{
            return accessoriesRepository.insertFabricStorage(fabric) > 0;
        }
    }
    //跺脚架上架
    @Transactional
    public boolean fabricBoxShelving(Fabric fabric){
        List<Fabric> fabricList = accessoriesRepository.selectBoxInStorage(fabric);
        if(!fabricList.isEmpty()){
            System.out.println(2);
            return accessoriesRepository.updateFabricBoxStorage(fabric) > 0;
        }else{
            System.out.println(3);
            return accessoriesRepository.insertFabricBoxStorage(fabric) > 0;
        }
    }
    //面料下架
    public boolean fabricDelist(Fabric fabric){
        int result = accessoriesRepository.fabricDelist(fabric);
        if(result > 0){
            return true;
        }else{
            throw new RuntimeException("该面料没有上架记录！");
        }
    }
    //面料重量更新
    @Transactional
    public boolean fabricUpdate(Fabric fabric){
        int result =  accessoriesRepository.fabricUpdate(fabric);
        if(result > 0){
            return accessoriesRepository.insertFabricFlow(fabric) > 0;
        }else{
            throw new RuntimeException("该面料不存在！");
        }
    }
    //辅料库存查询
    @Transactional
    public Map<String,Object> searchInventoryData(Accessories accessories){
        int pageNum = accessories != null ? accessories.getPageNum() : 1;
        int pageSize = accessories != null ? accessories.getPageSize() : 200;
        int offset = (pageNum - 1) * pageSize;

        if (accessories.getMaterialType() != null && accessories.getMaterialType() == 1) {
            return accessoriesRepository.searchFlInventoryData(accessories, offset, pageSize);
        } else {
            return accessoriesRepository.searchMlInventoryData(accessories, offset,pageSize);
        }
    }
    //新增拣货单
    @Transactional
    public boolean addPickingList(PickingListDTO pickingListDTO){
        String pickingNo = batchNoService.JhCodeBatchNo();
        accessoriesRepository.insertPickingList(pickingListDTO,pickingNo);
        List<Accessories> accessoriesList = pickingListDTO.getAccessoriesList();
        return accessoriesRepository.insertPickingListDetail(accessoriesList,pickingNo).length > 0;
    }

    public Map<String,Object> getPickingList(Accessories accessories){
        int pageNum = accessories != null ? accessories.getPageNum() : 1;
        int pageSize = accessories != null ? accessories.getPageSize() : 20;
        int offset = (pageNum - 1) * pageSize;
        return accessoriesRepository.getPickingList(accessories,offset,pageSize);
    }
    public List<Accessories> getPickingDetail(Accessories accessories){
        return accessoriesRepository.getPickingDetail(accessories);
    }
    public String pickOrder(Accessories accessories) {
        Map<String,Object> map = accessoriesRepository.getPickingListPda(accessories);
        if((Integer) map.get("total") == 0){
            throw  new RuntimeException("未查询到该拣货单！");
        }
        List<Accessories> dataList = (List<Accessories>)map.get("data");
        int currentStatus = dataList.get(0).getComplete();
        if(currentStatus+1 != accessories.getComplete()){
            throw new RuntimeException("该拣货单状态不正确！");
        }
        if(accessories.getComplete() == 2){
            accessoriesRepository.updatePickingListGet(accessories);
            return "拣货开始";
        }else if(accessories.getComplete() == 3){
            accessoriesRepository.updatePickingListBack(accessories);
            return "拣货完成";
        }else{
            return "拣货单状态上传不正确！";
        }
    }
    public boolean deleteFlBase(Accessories accessories){
        return accessoriesRepository.deleteFlBase(accessories) > 0;
    }
    public boolean updateFlBase(Accessories accessories){
        return accessoriesRepository.updateFlBase(accessories) > 0;
    }
    //获取入库单信息
    public Map<String,Object> getStorageOrderList(Accessories accessories){
        int pageNum = accessories != null ? accessories.getPageNum() : 1;
        int pageSize = accessories != null ? accessories.getPageSize() : 20;
        int offset = (pageNum - 1) * pageSize;
        return accessoriesRepository.getStorageOrderList(accessories,offset,pageSize);
    }
    //上架完成拍照
    public boolean inStorageCodeComplete(Accessories accessories){
        return accessoriesRepository.inStorageCodeComplete(accessories) > 0;
    }
    public List<Accessories> getStorageOrderDetail(Accessories accessories){
        return accessoriesRepository.getStorageOrderDetail(accessories);
    }
    public boolean completeToZT(Accessories accessories){
        return accessoriesRepository.completeToZT(accessories,3) > 0;
    }
    public List<Accessories> getNoToZT(){
        return accessoriesRepository.getNoToZT();
    }
    public boolean addInStorageCode(Accessories accessories){
        return accessoriesRepository.insertInStorageCode(accessories) > 0;
    }
    public boolean reportException(Accessories accessories){
        return accessoriesRepository.reportException(accessories) > 0;
    }
    public Map<String,Object> selectExceptionList(Accessories accessories){
        int offset = (accessories.getPageNum() - 1) * accessories.getPageSize();
        return accessoriesRepository.selectExceptionList(accessories,offset);
    }
    public boolean updateException(Accessories accessories){
        return accessoriesRepository.updateException(accessories) > 0;
    }
    public boolean deleteException(Accessories accessories){
        return accessoriesRepository.deleteException(accessories) > 0;
    }
    @Transactional
    public boolean addSourceOrder(OriginOrder originOrder){
        int result = accessoriesRepository.selectSourceOrder(originOrder);
        if(result > 0){
            throw new RuntimeException("该订单已存在！");
        }else {
            int source_id = accessoriesRepository.insertSourceOrder(originOrder);
            return accessoriesRepository.insertSourceOrderDetail(originOrder,source_id) > 0;
        }
    }
    public Map<String,Object> getSourceOrderList(OriginOrder originOrder){
        int offset = (originOrder.getPageNum() - 1) * originOrder.getPageSize();
        return accessoriesRepository.getSourceOrderList(originOrder,offset);
    }
    public List<Accessories> getSourceOrderDetail(OriginOrder originOrder){
        return accessoriesRepository.getSourceOrderDetail(originOrder);
    }
    //生成出库单
    public boolean generateOutOrder(OriginOrder originOrder){
        //判断是否已经生成出库单
        int is_out = accessoriesRepository.getSourceOrderStatus(originOrder.getMainId());
        if(is_out == 1){
            throw new RuntimeException("该订单已生成出库单！");
        }
        String code = batchNoService.AccessoriesOutBatchNo();
        int id = accessoriesRepository.insertOutOrder(originOrder,code);
        System.out.println(id);
        accessoriesRepository.insertOutOrderDetail(originOrder,id);
        return accessoriesRepository.updateSourceOrderStatus(originOrder.getMainId()) > 0;
    }
    public Map<String,Object> getOutStorageOrderList(OriginOrder originOrder){
        int offset = (originOrder.getPageNum() - 1) * originOrder.getPageSize();
        return accessoriesRepository.getOutStorageOrderList(originOrder,offset);
    }
    public List<Accessories> getOutStorageOrderDetail(OriginOrder order){
        return accessoriesRepository.getOutStorageOrderDetail(order);
    }
    //验证可用库存（按库位维度返回，保留 storage_code 信息）
    @Transactional
    public List<Accessories> validateStock(List<Accessories> accessoriesList) {
        if (accessoriesList == null || accessoriesList.isEmpty()) {
            return new ArrayList<>();
        }
        // 1. 提取所有 flCode 并去重
        List<String> flCodes = accessoriesList.stream()
                .map(Accessories::getFlCode)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (flCodes.isEmpty()) {
            return accessoriesList;
        }

        // 2. 批量查询库存（已按库位维度返回，含 storage_code）
        List<Accessories> inventoryList = accessoriesRepository.selectEnableStorageBatch(flCodes);

        // 3. 按 flCode 分组，保留库位维度，不丢失 storage_code
        Map<String, List<Accessories>> inventoryByCode = inventoryList.stream()
                .filter(inv -> inv.getFlCode() != null)
                .collect(Collectors.groupingBy(Accessories::getFlCode));

        // 4. 为每条出库单明细计算可用数量，并绑定库位级库存列表
        for (Accessories accessories : accessoriesList) {
            String code = accessories.getFlCode();
            if (code == null) {
                // flCode 为空时，可用库存置零，避免后续 NPE
                accessories.setAvailableNumber(BigDecimal.ZERO);
                continue;
            }

            List<Accessories> locations = inventoryByCode.get(code);
            if (locations == null || locations.isEmpty()) {
                // 无库存记录时，可用库存置零，避免后续 NPE
                accessories.setAvailableNumber(BigDecimal.ZERO);
                continue;
            }

            // 汇总该物料所有库位的可用库存
            BigDecimal totalAvailable = locations.stream()
                    .map(loc -> {
                        BigDecimal storage = loc.getStorageNumber() != null ? loc.getStorageNumber() : BigDecimal.ZERO;
                        BigDecimal occupy = loc.getOccupyNumber() != null ? loc.getOccupyNumber() : BigDecimal.ZERO;
                        return storage.subtract(occupy);
                    })
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            accessories.setAvailableNumber(totalAvailable);
            // 保留库位级库存列表，供后续按库位分配和生成拣货明细使用
            accessories.setLocationInventory(locations);
        }

        return accessoriesList;
    }
    //生成拣货单
    @Transactional
    public boolean createPickingOrder(List<Accessories> accessoriesList){
        // 空列表校验，防止 addPackingOrder 中 get(0) 越界
        if(accessoriesList == null || accessoriesList.isEmpty()){
            throw new RuntimeException("拣货明细不能为空");
        }

        // 1. 生成拣货单号
        String JhCode = batchNoService.AccessoriesPackingBatchNo();
        // 2. 插入拣货单主表，获取自增主键
        Long fl_packing_order_id = accessoriesRepository.addPackingOrder(JhCode, accessoriesList);
        // 3. 验证可用库存并使用，按库位维度计算
        List<Accessories> accessoriesListSure = validateStock(accessoriesList);

        // 记录需要更新状态的原出库单明细 ID（排除差值新增的明细）
        List<Accessories> originalDetailIds = new ArrayList<>();

        for(Accessories accessories : accessoriesListSure){
            // 可用库存为 null 时置零，防止 空指针异常 npe
            BigDecimal availableNumber = accessories.getAvailableNumber() != null
                    ? accessories.getAvailableNumber() : BigDecimal.ZERO;
            accessories.setAvailableNumber(availableNumber);

            // 记录原出库单明细 ID，用于后续精确更新状态
            if(accessories.getId() != null){
                originalDetailIds.add(accessories);
            }

            //占用库存
            if(availableNumber.compareTo(accessories.getStockNumber()) < 0){
                // 可用 < 发货：短配（部分拣货）
                // 4a. 占用可用库存（按库位逐个占用，含乐观锁），返回各库位占用量（库存，使用量）
                List<Accessories> occupiedLocations = accessoriesRepository.availableOccupyStorage(accessories);
                // 4b. 按各库位分别生成拣货明细
                accessoriesRepository.addPackingOrderDetail_available(occupiedLocations, fl_packing_order_id);
                // 4c. 短配：将原出库单明细的 stock_number 修改为实际可用量（例如原50→改为30）
                accessoriesRepository.updateOutStorageDetailStockNumber(accessories.getId(), availableNumber);
                // 4d. 新增一条差值出库单明细（例如差值20，is_assign=0，等待后续补货拣货）
                accessoriesRepository.addOutStorageOrderDetail(accessories);
            }else{
                // 可用 >= 发货：全部拣货
                // 5a. 占用发货数量库存（按库位逐个占用，含乐观锁），返回各库位占用量
                List<Accessories> occupiedLocations = accessoriesRepository.stockOccupyStorage(accessories);
                // 5b. 按各库位分别生成拣货明细
                accessoriesRepository.addPackingOrderDetail_stock(occupiedLocations, fl_packing_order_id);
            }
        }

        // 6. 精确更新原出库单明细状态为已分配（仅更新原明细，不影响差值新增的明细）
        if(!originalDetailIds.isEmpty()){
            return accessoriesRepository.updateOutStorageOrderDetailStatus(originalDetailIds) > 0;
        }
        return true;
    }
    //查看拣货单列表
    public Map<String,Object> getPickingOrderList(OriginOrder originOrder){
        int offset = (originOrder.getPageNum() - 1) * originOrder.getPageSize();
        return accessoriesRepository.getPickingOrderList(originOrder,offset);
    }
    //查看拣货单明细
    public List<Accessories> getPickingOrderDetailList(OriginOrder originOrder){
        return accessoriesRepository.getPickingOrderDetailList(originOrder);
    }
    //分配拣货单
    public boolean assignPickingOrder(OriginOrder originOrder){
        return accessoriesRepository.assignPickingOrder(originOrder) > 0;
    }
    //pda拣货单查询
    public List<OriginOrder> getPickingOrderByUserId(OriginOrder originOrder){
        return accessoriesRepository.getPickingOrderByUserId(originOrder);
    }
    //拣货完成上传
    @Transactional
    public boolean submitPickingItem(Accessories accessories){
        Integer complete = accessoriesRepository.selectDetailCompleteForUpdate(accessories.getId());
        if (complete != null && complete == 1) {
            throw new RuntimeException("此记录已下架，请刷新看看"); // 已经下架过，不再扣库存/写流水/覆盖记录
        }
        //获取库位id
        List<Accessories> storageList = accessoriesRepository.getStorageList(accessories);
        int storage_id = storageList.get(0).getId();
        // 不再使用 getVersion + version CAS（非原子，易导致二次操作失败）
        // delistStorageNumberInPicking 内部改用金额条件乐观锁 + GREATEST 防负值
        accessoriesRepository.delistStorageNumberInPicking(accessories,storage_id);//更新下架数量
        accessoriesRepository.updatePickingDetailStatus(accessories);//更新拣货详细状态
        if(accessories.getFlNumber() == 1){
            accessoriesRepository.updatePickingOrderStatus(accessories,3,2);//更新拣货单状态
            List<Accessories> accessoriesList = accessoriesRepository.selectSourceAndOutId(accessories);//查询来源单和出库单id
            accessoriesRepository.updateOutStorageOrderStatusToPicking(accessoriesList.get(0),2,1);//更新出库单状态
        }else{
            System.out.println("该拣货单已经作业过");
        }
        return true;
    }
    @Transactional
    public boolean completePickingOrder(Accessories accessories){
        accessoriesRepository.updatePickingOrderStatusEnd(accessories,4,3);//更新拣货单状态
        List<Accessories> accessoriesList = accessoriesRepository.selectSourceAndOutId(accessories);//查询来源单和出库单id
        accessoriesRepository.updateOutStorageOrderStatusToPicking(accessoriesList.get(0),3,2);//更新出库单状态
        return true;
    }
    public Map<String,Object> getCollectOrderList(OriginOrder originOrder){
        int offset = (originOrder.getPageNum() - 1) * originOrder.getPageSize();
        return accessoriesRepository.getCollectOrderList(originOrder,offset);
    }
    //拣货单绑定暂存区
    public boolean PickingbindStorage(Accessories accessories){
        int picking_id = accessoriesRepository.getPickingId(accessories);
        return accessoriesRepository.PickingbindStorage(accessories,picking_id) > 0;
    }
    //生成发货单
    @Transactional
    public boolean createShipOrder(List<Accessories> accessories){
        String shipCode = batchNoService.AccessoriesShipNoBatchNo();
        int ship_id =  accessoriesRepository.createShipOrder(accessories.get(0),shipCode);
        accessoriesRepository.updatePickingStatus(accessories);
        return accessoriesRepository.insertShipDetail(accessories,ship_id).length > 0;
    }
    public Map<String,Object> getDeliveryOrderList(OriginOrder originOrder){
        int offset = (originOrder.getPageNum() - 1) * originOrder.getPageSize();
        return accessoriesRepository.getDeliveryOrderList(originOrder,offset);
    }
    public List<OriginOrder> pdaGetCollectOrderList(OriginOrder originOrder){
        return accessoriesRepository.pdaGetCollectOrderList(originOrder);
    }
    public boolean bindStorageForDelivery(Accessories accessories){
        List<Accessories> storageList = accessoriesRepository.getStorageList(accessories);
        Integer storage_id = storageList.get(0).getId();
        if(storage_id != null){
            return accessoriesRepository.bindStorageForDelivery(accessories) > 0;
        }else{
            throw new RuntimeException("该库位不存在");
        }
    }
    //验证发货单
    public boolean verifyShipOrder(OriginOrder originOrder){
        return accessoriesRepository.verifyShipOrder(originOrder) > 0;
    }
    //发货
    @Transactional
    public boolean delivery(OriginOrder originOrder){
        accessoriesRepository.delivery(originOrder);
        List<Accessories> accessoriesList = accessoriesRepository.selectSourceAndOutIdInShip(originOrder);
        accessoriesRepository.updateOutStorageOrderStatusToPicking(accessoriesList.get(0),4,3);//更新出库单状态
        return true;
    }
    /**
     * 拣货提交短拣（报缺）
     *
     * 前端传入字段：
     *   id           - 拣货详细 id（fl_picking_order_detail_id）
     *   mainId       - 拣货单 id（fl_picking_order_id）
     *   flCode       - 辅料编码
     *   storageCode  - 当前库位
     *   stockNumber  - 本库位的拣货需求数（原需求数，非库存数量）
     *   realNumber   - 实际下架数量
     *   imageUrl     - 操作凭证图片
     *   createOperator/createTime/remark - 操作人/时间/备注
     *
     * 处理逻辑：
     *   1. 更新原拣货明细：stock_number 改为 realNumber，complete=1 标记完成
     *   2. 新增差值拣货明细（差值 = stockNumber - realNumber），去其他库位查库存并填入库位
     *   3. 下架库存：storage_number -= realNumber，occupy_number -= stockNumber（清空本库位占用）
     *      写实物库存流水（负数），占用库存变动不写流水
     *   4. 新增报缺记录
     */
    @Transactional
    public boolean submitShortage(Accessories accessories){
        // 前端直接传入本库位的拣货需求数，无需查库
        BigDecimal originalStockNumber = accessories.getStockNumber();
        // 实际下架数量
        BigDecimal realNumber = accessories.getRealNumber();
        // 差值 = 拣货需求数 - 实际下架
        BigDecimal shortageQty = originalStockNumber.subtract(realNumber);

        if(shortageQty.compareTo(BigDecimal.ZERO) <= 0){
            throw new RuntimeException("实际下架数量不小于原需求数，无需短拣");
        }

        // 2. 更新原拣货明细：stock_number 改为实际下架数，complete=1
        accessoriesRepository.updatePickingDetailForShortage(
                accessories.getId(),
                realNumber,
                accessories.getImageUrl()
        );

        // 3. 去其他库位查该辅料是否有可用库存
        // 排除条件：当前库位 + 该拣货单中所有已分配过的库位（防止二次短拣重新分配到已拣过的库位）
        List<Accessories> otherLocations = accessoriesRepository.queryOtherStorageForShortage(
                accessories.getFlCode(),
                accessories.getMainId(),
                accessories.getStorageCode()
        );

        // 4. 尝试在新库位占用差值数量的库存（含乐观锁）
        // 按可用量降序逐个尝试，哪个库位能成功占用就用哪个
        // remainingShortage：当前尚未被新库位满足的差值数量，初始 = shortageQty
        BigDecimal remainingShortage = shortageQty;
        if(otherLocations != null && !otherLocations.isEmpty()){
            for(Accessories loc : otherLocations){
                boolean occupySuccess = accessoriesRepository.occupyStorageForShortage(
                        accessories.getFlCode(),
                        loc.getStorageCode(),
                        remainingShortage
                );
                if(occupySuccess){
                    // 占用成功：为该库位生成一条差值拣货明细
                    accessoriesRepository.addPickingDetailForShortage(
                            accessories.getMainId(),
                            accessories.getFlCode(),
                            remainingShortage,
                            loc.getStorageCode()
                    );
                    remainingShortage = BigDecimal.ZERO;  // 差值已全部分配
                    break;  // 成功即退出，不再继续找其他库位
                }
            }
        }

        //获取出库id
        Integer out_id = accessoriesRepository.getOutOrderId(accessories);
        System.out.println(out_id);
        // 4b. 若差值仍有剩余（没有可用新库位，或所有库位都因并发冲突占用失败），
        // 新增一条 storage_code=null 的空库位拣货明细（complete=0 待补货后再更新库位）
        // 确保报缺数量不丢失，等到补货入库后再手动/自动分配库位
        if(remainingShortage.compareTo(BigDecimal.ZERO) > 0){
            accessoriesRepository.addOutDetailForShortage(
                    out_id,
                    accessories.getFlCode(),
                    remainingShortage
            );
        }

        // 5. 获取库位 id（用于写流水）
        List<Accessories> storageList = accessoriesRepository.getStorageList(accessories);
        int storageId = storageList.get(0).getId();

        // 6. 下架库存：实物库存扣减 realNumber，占用库存扣减 originalStockNumber（将本库位占用彻底清空）
        // 乐观锁使用库存量条件 CAS（不再依赖 getVersion，避免二次短拣 version 不匹配）
        accessoriesRepository.delistForShortage(
                accessories.getFlCode(),
                accessories.getStorageCode(),
                realNumber,
                originalStockNumber
        );

        // 6b. 冻结当前报缺库位：is_frozen=1，该库位不再参与后续任何库存分配
        accessoriesRepository.freezeStorageForShortage(
                accessories.getFlCode(),
                accessories.getStorageCode()
        );

        // 7. 写实物库存流水（下架，负数）；占用库存变动不写流水
        accessoriesRepository.insertInventoryFlowForShortage(
                storageId,
                accessories.getFlCode(),
                accessories.getStorageCode(),
                realNumber,
                accessories.getCreateTime(),
                accessories.getCreateOperator()
        );

        // 8. 新增报缺记录（TODO: insertShortageRecord 方法中请补全 fl_shortage_table 字段）
        accessoriesRepository.insertShortageRecord(accessories, shortageQty);

        // 9. 验证是否为该拣货单第一次提交（flNumber == 1 表示当前是最后一条明细/首次作业）
        // 若是，则同步更新拣货单、来源单、出库单状态，参考正常下架 submitPickingItem
        if(accessories.getFlNumber() == 1){
            accessoriesRepository.updatePickingOrderStatus(accessories, 3, 2);   // 拣货单：2→3（报缺完成）
            List<Accessories> accessoriesList = accessoriesRepository.selectSourceAndOutId(accessories); // 查来源单和出库单id
            accessoriesRepository.updateOutStorageOrderStatusToPicking(accessoriesList.get(0), 2, 1);    // 出库单+来源单：1→2
        }else{
            System.out.println("该拣货单已经作业过，仅处理短拣明细，不更新单据状态");
        }

        return true;
    }

    //提交发货单号
    public boolean confirmLogisticsCode(OriginOrder originOrder){
        return accessoriesRepository.confirmLogisticsCode(originOrder) > 0;
    }

    public List<Object> getPickingStatus(List<Accessories> accessories){
        return accessoriesRepository.getPickingStatus(accessories);
    }
    //改单
    // stockDiff > 0：来源单明细更新后，出库单明细新增一条差值记录
    // stockDiff < 0：需先检查是否已开始拣货（拣货明细有 complete=1 则不允许改单），未开始则减少来源单和出库单明细的 stock_number
    @Transactional
    public boolean editSourceOrderItem(Accessories accessories) {
        BigDecimal stockDiff = accessories.getStockDiff();
        Integer sourceDetailId = accessories.getId();          // fl_source_detail_id
        Integer sourceNoId = accessories.getFatherId();           // fl_source_no_id
        String flCode = accessories.getFlCode();

        if (stockDiff == null) {
            throw new RuntimeException("stockDiff 不能为空");
        }

        if (stockDiff.compareTo(BigDecimal.ZERO) > 0) {
            // 差值 > 0：只更新来源单明细 + 新增出库单明细，不更新拣货单
            accessoriesRepository.editSourceOrderItem(accessories);
            
            Integer outStorageId = accessoriesRepository.selectOutStorageIdBySourceDetailId(sourceDetailId);
            if (outStorageId == null) {
                throw new RuntimeException("未找到对应的出库单，无法新增出库明细");
            }
            accessoriesRepository.addOutStorageDetailForEdit(outStorageId, flCode, stockDiff);
            return true;

        } else if (stockDiff.compareTo(BigDecimal.ZERO) < 0) {
            // 差值 < 0：必须同步更新拣货单
            if (sourceNoId == null) {
                throw new RuntimeException("来源单id 不能为空，无法检查拣货状态");
            }

//            // 检查是否存在多条同 flCode 记录（已作业过）
//            boolean hasMultiple = accessoriesRepository.hasMultiplePickingRecords(sourceNoId, flCode);
//            if (hasMultiple) {
//                throw new RuntimeException("该辅料已作业，不允许改单减少数量。");
//            }

            // 检查是否已开始拣货
            boolean pickingStarted = accessoriesRepository.checkPickingStarted(sourceNoId, flCode);
            if (pickingStarted) {
                throw new RuntimeException("该辅料已开始拣货（存在已下架记录），不允许改单减少数量。");
            }

            // 未开始拣货：同步更新来源单、出库单、拣货单
            accessoriesRepository.editSourceOrderItem(accessories);  // 更新来源单

            Integer outStorageId = accessoriesRepository.selectOutStorageIdBySourceDetailId(sourceDetailId);
            if (outStorageId == null) {
                throw new RuntimeException("未找到对应的出库单，无法更新出库明细");
            }
            accessoriesRepository.reduceOutStorageDetailStock(outStorageId, flCode, stockDiff);  // 更新出库单
            
            // 查询拣货单详细 ID，然后更新
            Integer pickingDetailId = accessoriesRepository.selectPickingDetailId(sourceNoId, flCode);
            if (pickingDetailId == null) {
                System.out.println("未找到对应的拣货单详细,不更新拣货单");
            }else{
                accessoriesRepository.updatePickingDetailStockNumberById(pickingDetailId, stockDiff);
            }

            return true;

        } else {
            // stockDiff == 0：只更新来源单明细
            accessoriesRepository.editSourceOrderItem(accessories);
            return true;
        }
    }

    //新增库位
    public boolean addStorage(Storage storage){
        return accessoriesRepository.addStorage(storage);
    }

    //作废来源单
    public boolean deleteSourceOrder(OriginOrder originOrder){
        originOrder.setFatherId(originOrder.getId());
        originOrder.setPageSize(10);
        Map<String,Object> list = accessoriesRepository.getOutStorageOrderList(originOrder,1);
        if(list.get("total") != null && (Integer)list.get("total") > 0){
            accessoriesRepository.deleteOutStorageOrder(originOrder);
        }else{
            System.out.println("该来源单没有出库单，直接删除");
        }
        return accessoriesRepository.deleteSourceOrder(originOrder);

    }

    public Map<String,Object> getInventoryFlow(Accessories accessories){
        int offset = (accessories.getPageNum()-1) * accessories.getPageSize();
        return accessoriesRepository.getInventoryFlow(accessories,offset);
    }

    //解冻
    @Transactional
    public boolean unfreezeInventory(Accessories accessories){
        accessoriesRepository.unfreezeInventory(accessories);
        return accessoriesRepository.unfreezeDetail(accessories);
    }

    //拣货单作废
    @Transactional
    public boolean voidPickingOrder(OriginOrder originOrder){
        accessoriesRepository.deletePickingOrder(originOrder);//禁用拣货单
        List<Accessories> detailList = accessoriesRepository.getPickingOrderDetailList(originOrder);
        accessoriesRepository.updateOutOrderDetail(originOrder,detailList);//回退来源单详细是否生成拣货单状态
        return accessoriesRepository.shelvingPickingOrderDetail(detailList);//释放占用库存
    }
    /**
     * 重新分配库位：为 storage_code=null 的拣货明细重新分配库位并占用库存
     * 场景：短拣时无可用库位，生成了一条空库位拣货明细；补货上架后重新分配
     * 前端传来拣货明细集合（id=拣货明细ID, flCode=辅料编码, stockNumber=需求数量）
     * 逐个查询可用库位 → CAS占用库存 → 更新拣货明细的 storage_code
     */
    @Transactional
    public boolean reassignPickingItemStorage(List<Accessories> items){
        if(items == null || items.isEmpty()){
            throw new RuntimeException("重新分配库位列表不能为空");
        }

        for(Accessories item : items){
            Integer detailId = item.getId();
            String flCode = item.getFlCode();
            BigDecimal stockNumber = item.getStockNumber();

            if(detailId == null || flCode == null || stockNumber == null){
                throw new RuntimeException("拣货明细ID、辅料编码、需求数量不能为空");
            }

            // 1. 查询该辅料所有可用库位（未冻结、已启用、有可用库存），按可用量降序
            List<Accessories> availableLocations = accessoriesRepository.queryAvailableStorageForReassign(flCode);

            if(availableLocations == null || availableLocations.isEmpty()){
                throw new RuntimeException("辅料[" + flCode + "]无可用库位库存，无法重新分配");
            }

            // 2. 逐个尝试占用库存（CAS乐观锁），成功则更新拣货明细库位
            boolean assigned = false;
            for(Accessories loc : availableLocations){
                boolean occupySuccess = accessoriesRepository.occupyStorageForShortage(
                        flCode,
                        loc.getStorageCode(),
                        stockNumber
                );
                if(occupySuccess){
                    // 占用成功：更新拣货明细的 storage_code
                    accessoriesRepository.updatePickingDetailStorageCode(detailId, loc.getStorageCode());
                    assigned = true;
                    break;
                }
            }

            if(!assigned){
                throw new RuntimeException("辅料[" + flCode + "]可用库位库存不足或并发冲突，未能分配库位");
            }
        }

        return true;
    }

    public Map<String,Object> getDeliveryOrderDetail(Accessories accessories){
        List<Integer> pick_ids = accessoriesRepository.getPickingOrderDetailId(accessories);
        List<Accessories> pickingDetailList = new ArrayList<>();
        for(Integer pick_id : pick_ids){
            OriginOrder originOrder = new OriginOrder();
            originOrder.setId(pick_id);
            List<Accessories> list = accessoriesRepository.getPickingOrderDetailList(originOrder);
            pickingDetailList.addAll(list);
        }
        String sourceNo = accessoriesRepository.getSourceOrderInShip(accessories);
        Map<String,Object> map = new HashMap<>();
        map.put("sourceNo",sourceNo);
        map.put("pickingDetailList",pickingDetailList);
        return map;

    }

    public boolean validateSourceOrder(Accessories accessories){
        String flCode = accessoriesRepository.getFlCode(accessories);
        if(flCode == null){
            throw new RuntimeException("未匹配到辅料编码");
        }else{
            return accessoriesRepository.updateOriginDetail(accessories,flCode) > 0;
        }
    }

    public boolean editSourceOrderDetail(Accessories accessories){
        return accessoriesRepository.editSourceOrderDetail(accessories) > 0;
    }

    @Transactional
    public boolean deleteOutbound(Accessories accessories){
        accessoriesRepository.updateOriginIsOut(accessories);
        return accessoriesRepository.deleteOutbound(accessories) > 0;
    }

    @Transactional
    public boolean partialComplete(List<Accessories> accessories){
        accessoriesRepository.updatePartialComplete(accessories);
        return accessoriesRepository.completeToZT(accessories.get(0),4) > 0;
    }

    public Map<String,Object> getStockTakeList(Accessories accessories){
        int offset = (accessories.getPageNum() - 1) * accessories.getPageSize();
        return accessoriesRepository.getStockTakeList(accessories,offset);
    }

    public boolean assignStockTake(List<Accessories> accessories){
        return accessoriesRepository.assignStockTake(accessories).length > 0;
    }

    public List<Accessories> searchCheckByUserId(Accessories accessories){
        return accessoriesRepository.searchCheckByUserId(accessories);
    }
    @Transactional
    public boolean submitCheck(Accessories accessories){
        accessoriesRepository.insertAccessoriesFlowStockTake(accessories);
        System.out.println("ok");
        return accessoriesRepository.submitCheck(accessories) > 0;
    }
    public boolean completeCheckTask(Accessories accessories){
        feiShuPushService.sendToBitable(accessories.getFlAllName(),accessories.getRealNumber(),accessories.getRemark());
        return accessoriesRepository.completeCheckTask(accessories) > 0;
    }

    public boolean updateUserStatus(Accessories accessorise){
        return accessoriesRepository.updateUserStatus(accessorise) > 0;
    }



}
