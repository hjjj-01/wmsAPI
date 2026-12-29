package org.example.service;

import com.sun.org.apache.xpath.internal.operations.Or;
import org.example.DTO.AccessorySupplierCandidate;
import org.example.DTO.AccessoryBatchStandardWeightRequest;
import org.example.DTO.AccessoryBatchTransferRequest;
import org.example.DTO.AccessorySupplierMatchItem;
import org.example.DTO.PickingListDTO;
import org.example.DTO.AccessorySupplierMatchRequest;
import org.example.DTO.AccessorySupplierMatchResult;
import org.springframework.dao.DuplicateKeyException;
import org.example.model.*;
import org.example.repository.AccessoriesRepository;
import org.example.repository.SnapFastenerPickingRepository;
import org.example.repository.SnapFastenerPickingRepository.PickingRow;
import org.example.repository.SnapFastenerPickingRepository.ReturnItem;
import org.example.tools.JwtTool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AccessoriesService {
    private static final String STOCKTAKE_STORAGE = "STOCKTAKE-STORAGE";
    private static final Set<String> STOCKTAKE_POSITION_UNITS =
            Collections.unmodifiableSet(new HashSet<>(Arrays.asList("个", "米", "码", "斤","套","条","对","公斤")));

    @Autowired
    private AccessoriesRepository accessoriesRepository;
    @Autowired
    private SnapFastenerPickingRepository snapFastenerPickingRepository;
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
    public String codetoName(Accessories accessories, boolean activeOnly){
        if(accessories.getMaterialType() == 1){
            if (activeOnly) {
                String code = requireAccessoryCode(accessories.getFlCode());
                List<Map<String, Object>> matches = accessoriesRepository.findActiveAccessories(Collections.singletonList(code));
                if (matches.isEmpty()) throw new IllegalArgumentException("辅料编码不存在或已停用：" + code);
                return (String) matches.get(0).get("flAllName");
            }
            return accessoriesRepository.codetoName(accessories);
        }else{
            return accessoriesRepository.codetoNameML(accessories);
        }
    }

    /** 查询启用辅料及当前标准重量。 */
    public Accessories getAccessoryStandardWeight(Accessories accessories){
        if(accessories == null || accessories.getFlCode() == null
                || accessories.getFlCode().trim().isEmpty()){
            throw new IllegalArgumentException("辅料编码不能为空");
        }
        String flCode = accessories.getFlCode().trim();
        Accessories result = accessoriesRepository.findActiveAccessoryStandardWeight(flCode);
        if(result == null){
            throw new IllegalArgumentException("辅料编码不存在或已停用");
        }
        return result;
    }

    /** 根据总重量/总件数计算并覆盖标准重量，单位为克，保留4位小数。 */
    @Transactional
    public Accessories updateAccessoryStandardWeight(Accessories accessories){
        Accessories current = getAccessoryStandardWeight(accessories);
        Integer totalPieces = accessories.getTotalPieces();
        BigDecimal totalWeight = accessories.getTotalWeight();
        if(totalPieces == null || totalPieces <= 0){
            throw new IllegalArgumentException("清点总件数必须为大于0的整数");
        }
        if(totalWeight == null || totalWeight.compareTo(BigDecimal.ZERO) <= 0){
            throw new IllegalArgumentException("总重量必须大于0克");
        }
        if (accessories.getStandardUser() == null || accessories.getStandardUser().trim().isEmpty()) {
            throw new IllegalArgumentException("未获取到当前登录人员姓名，请重新登录");
        }
        String operator = accessories.getStandardUser().trim();

        BigDecimal standardWeight = totalWeight.divide(
                BigDecimal.valueOf(totalPieces.longValue()), 4, RoundingMode.HALF_UP);
        int updated = accessoriesRepository.updateActiveAccessoryStandardWeight(
                current.getFlCode(), standardWeight, totalPieces, operator);
        if(updated != 1){
            throw new IllegalStateException("标准重量更新失败，辅料编码可能已停用或存在重复数据");
        }
        current.setTotalPieces(totalPieces);
        current.setTotalWeight(totalWeight);
        current.setStandardWeight(standardWeight);
        current.setStandardNumber(totalPieces);
        current.setStandardUser(operator);
        return current;
    }
    public List<Accessories> queryWeightStocktake(Accessories request){
        String storageCode = requireWeightStocktakeStorage(request);
        return accessoriesRepository.findWeightStocktakeInventory(storageCode, null, null, false);
    }

    /** 维护参考数量及盘点时间；总重量单位为克，结果适配 DECIMAL(10,2)。 */
    @Transactional
    public Accessories submitWeightStocktake(Accessories request){
        String storageCode = requireWeightStocktakeStorage(request);
        if (request.getId() == null || request.getId() <= 0
                || request.getFlCode() == null || request.getFlCode().trim().isEmpty()) {
            throw new IllegalArgumentException("请先查询库位并选择辅料");
        }
        BigDecimal weight = request.getTotalWeight();
        if (weight == null || weight.signum() < 0) {
            throw new IllegalArgumentException("总重量必须为大于或等于0的数值，单位为克");
        }
        List<Accessories> rows = accessoriesRepository.findWeightStocktakeInventory(
                storageCode, request.getId(), request.getFlCode().trim(), true);
        if (rows.size() != 1) {
            throw new IllegalArgumentException("库位辅料记录已变更或存在重复档案，请重新查询");
        }
        Accessories current = rows.get(0);
        BigDecimal standardWeight = current.getStandardWeight();
        if (standardWeight == null || standardWeight.signum() <= 0) {
            throw new IllegalArgumentException("该辅料未维护有效标准重量，请先维护后再盘点");
        }
        if (request.getStandardWeight() == null
                || standardWeight.compareTo(request.getStandardWeight()) != 0) {
            throw new IllegalArgumentException("标准重量已变化，请重新查询库位后确认");
        }
        BigDecimal quantity = weight.divide(standardWeight, 2, RoundingMode.HALF_UP);
        if (quantity.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("换算数量超出上限99999999.99，请核对重量单位与标准重量");
        }
        // 同值盘点也刷新时间；同一秒重复提交可能返回0，当前库存行已加锁验证。
        current.setTotalWeight(weight);
        int updated = accessoriesRepository.updateWeightStocktakeReference(current, quantity);
        boolean unchanged = current.getVirtualNumber() != null && current.getVirtualNumber().compareTo(quantity) == 0;
        if (updated != 1 && !(updated == 0 && unchanged)) {
            throw new IllegalStateException("参考数量及盘点时间保存失败，请重新查询后重试");
        }
        current.setVirtualNumber(quantity);
        return current;
    }

    private String requireWeightStocktakeStorage(Accessories request){
        if (request == null || request.getStorageCode() == null || request.getStorageCode().trim().isEmpty()) {
            throw new IllegalArgumentException("请扫描或输入库位编码");
        }
        String storageCode = request.getStorageCode().trim();
        if (!accessoriesRepository.existsWeightStocktakeStorage(storageCode)) {
            throw new IllegalArgumentException("库位编码不存在");
        }
        return storageCode;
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

    public Map<String, Object> selectFabricBaseList(Fabric fabric) {
        int pageNum = fabric == null || fabric.getPageNum() == null ? 1 : fabric.getPageNum();
        int pageSize = fabric == null || fabric.getPageSize() == null ? 200 : fabric.getPageSize();
        if (pageNum < 1 || pageSize < 1 || pageSize > 1000) {
            throw new IllegalArgumentException("分页参数无效");
        }
        return accessoriesRepository.selectFabricBaseList((pageNum - 1) * pageSize, fabric);
    }
    @Transactional
    public boolean addFlDetail(Accessories accessories){
        String supplier = requireAccessorySupplier(accessories);
        requireAccessoryComponents(accessories, "新增辅料");
        normalizeAccessoryComponents(accessories);
        String fullName = accessories.getFlName() + accessories.getFlColor() + accessories.getFlType();
        List<AccessorySupplierCandidate> conflicts = accessoriesRepository.findActiveAccessorySupplierCandidates(
                accessories.getFlName(), accessories.getFlColor(), accessories.getFlType(), true);
        if(hasSameSupplier(conflicts, supplier)){
            throw new IllegalArgumentException("辅料[" + fullName + "]已存在相同供应商档案，请勿重复新增");
        }
        accessories.setFlCode("FL"+batchNoService.flBatchNo());
        accessories.setSupplier(supplier);
        try {
            return accessoriesRepository.addFlDetail(accessories) > 0;
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("辅料[" + fullName + "]已存在相同供应商档案，请勿重复新增");
        }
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
    @Transactional
    public String searchFabricCode(Fabric fabric) {
        fabric.setCreateTime(fabricFlowTime());
        String code = accessoriesRepository.searchFabricCode(fabric);
        fabric.setFabricCode(code);
        fabric.setOldStorageCode(null);
        fabric.setNewStorageCode(null);
        fabric.setFabricWeightDiff(weightDifference("0", fabric.getFabricWeight()));
        if (accessoriesRepository.insertFabricFlow(fabric, "create") != 1) {
            throw new IllegalStateException("新增面料流水写入失败，建码已回滚");
        }
        return code;
    }
    public boolean deleteBoxDetail(Accessories accessories){
        return accessoriesRepository.deleteBoxDetail(accessories) > 0;
    }
    //辅料上架
    @Transactional
    public boolean accessoriesShelving(Accessories accessories){
        String flCode = requireAccessoryCode(accessories.getFlCode());
        accessoriesRepository.requireActiveAccessories(Collections.singletonList(flCode));
        accessories.setFlCode(flCode);
        List<Accessories> storageList = accessoriesRepository.getStorageList(accessories);
        if(!storageList.isEmpty()){
            //判断库存表是否存在对应记录，存在更新，不存在新增
            int accessoriesList = accessoriesRepository.selectAccessoriesStorageData(accessories);
            int storage_id = storageList.get(0).getId();
            //查询等料单 判断是正常上架还是盘盈
            if(accessories.getTransactionType() == null || accessories.getTransactionType().isEmpty()){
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
            }else{
                System.out.println("盘盈不查询等料数据");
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
        if (STOCKTAKE_STORAGE.equals(accessories.getTransactionType())) {
            String flCode = requireAccessoryCode(accessories.getFlCode());
            accessoriesRepository.requireActiveAccessories(Collections.singletonList(flCode));
        }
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
    private String requireAccessoryCode(String code) {
        if (isBlank(code)) throw new IllegalArgumentException("辅料编码不能为空");
        return code.trim();
    }

    /** 批量移库：整批校验并锁定后，再统一扣原库位、加目标库位并写入上下架两条流水。 */
    @Transactional
    public int batchTransferInventory(AccessoryBatchTransferRequest request, String operator) {
        if (isBlank(operator)) throw new IllegalArgumentException("未获取到操作人，请重新登录");
        if (request == null || request.getSelections() == null || request.getSelections().isEmpty()
                || request.getSelections().size() > 500) {
            throw new IllegalArgumentException("请选择1至500条辅料库存记录");
        }
        if (isBlank(request.getTargetStorageCode())) throw new IllegalArgumentException("目标库位编码不能为空");
        String target = request.getTargetStorageCode().trim();
        List<Accessories> targetStorages = accessoriesRepository.getStorageList(createStorageQuery(target));
        if (targetStorages.size() != 1) {
            throw new IllegalArgumentException(targetStorages.isEmpty()
                    ? "目标库位不存在或已停用" : "目标库位编码存在重复记录，请先处理基础数据");
        }
        Integer targetStorageId = targetStorages.get(0).getId();

        Map<String, AccessoryBatchTransferRequest.Selection> normalized = new TreeMap<>();
        Set<String> flCodes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (AccessoryBatchTransferRequest.Selection selection : request.getSelections()) {
            if (selection == null || isBlank(selection.getFlCode()) || isBlank(selection.getSourceStorageCode())) {
                throw new IllegalArgumentException("辅料编码和原库位编码不能为空，请重新查询后选择");
            }
            String flCode = selection.getFlCode().trim();
            String source = selection.getSourceStorageCode().trim();
            BigDecimal transferNumber = selection.getTransferNumber();
            if (transferNumber == null || transferNumber.signum() <= 0) {
                throw new IllegalArgumentException("辅料[" + flCode + "]移库数量必须大于0");
            }
            if (target.equalsIgnoreCase(source)) {
                throw new IllegalArgumentException("辅料[" + flCode + "]已在目标库位，请取消该记录后重试");
            }
            String key = flCode.toUpperCase(Locale.ROOT) + "|" + source.toUpperCase(Locale.ROOT);
            if (normalized.putIfAbsent(key, selection) != null) {
                throw new IllegalArgumentException("辅料[" + flCode + "]在库位[" + source + "]被重复选中，请重新选择");
            }
            flCodes.add(flCode);
        }
        accessoriesRepository.requireActiveAccessories(flCodes);

        Map<String, List<Accessories>> sourceRows = new LinkedHashMap<>();
        Map<String, List<Accessories>> targetRows = new LinkedHashMap<>();
        // 全部原/目标库位按同一顺序加锁，降低互为源目标的多批次死锁概率。
        List<String[]> lockPlans = new ArrayList<>();
        for (Map.Entry<String, AccessoryBatchTransferRequest.Selection> entry : normalized.entrySet()) {
            String flCode = entry.getValue().getFlCode().trim();
            lockPlans.add(new String[]{flCode, entry.getValue().getSourceStorageCode().trim(), "SOURCE", entry.getKey()});
            lockPlans.add(new String[]{flCode, target, "TARGET", entry.getKey()});
        }
        lockPlans.sort(Comparator.comparing((String[] plan) -> plan[0])
                .thenComparing(plan -> plan[1])
                .thenComparing(plan -> plan[2]));
        for (String[] plan : lockPlans) {
            List<Accessories> rows = accessoriesRepository.lockTransferInventory(plan[0], plan[1]);
            if ("TARGET".equals(plan[2])) {
                if (rows.size() > 1) {
                    throw new IllegalArgumentException("辅料[" + plan[0] + "]在目标库位存在重复库存记录，请先处理库存数据");
                }
                targetRows.put(plan[3], rows);
                continue;
            }
            if (rows.size() != 1) {
                throw new IllegalArgumentException("辅料[" + plan[0] + "]在原库位[" + plan[1]
                        + "]不存在、已变更或存在重复库存记录，整批未移库，请刷新重选");
            }
            BigDecimal requested = normalized.get(plan[3]).getTransferNumber();
            if (rows.get(0).getStorageNumber() == null || rows.get(0).getStorageNumber().compareTo(requested) < 0) {
                throw new IllegalArgumentException("辅料[" + plan[0] + "]原库位库存不足，整批未移库，请刷新数量后重试");
            }
            sourceRows.put(plan[3], rows);
        }

        String time = inventoryFlowTime();
        for (Map.Entry<String, AccessoryBatchTransferRequest.Selection> entry : normalized.entrySet()) {
            AccessoryBatchTransferRequest.Selection selection = entry.getValue();
            String flCode = selection.getFlCode().trim();
            String source = selection.getSourceStorageCode().trim();
            BigDecimal number = selection.getTransferNumber();
            List<Accessories> sources = sourceRows.get(entry.getKey());
            List<Accessories> targets = targetRows.get(entry.getKey());

            BigDecimal sourceOccupy = sources.get(0).getOccupyNumber() == null
                    ? BigDecimal.ZERO : sources.get(0).getOccupyNumber();
            BigDecimal occupiedMove = number.min(sourceOccupy.max(BigDecimal.ZERO));
            if (accessoriesRepository.transferSourceInventory(sources.get(0).getId(), number, occupiedMove) != 1) {
                throw new IllegalStateException("辅料[" + flCode + "]原库位扣减失败，整批已回滚，请刷新重试");
            }
            if (targets.isEmpty()) {
                Accessories newTarget = new Accessories();
                newTarget.setFlCode(flCode);
                newTarget.setStorageCode(target);
                newTarget.setStorageNumber(number);
                newTarget.setOccupyNumber(occupiedMove);
                accessoriesRepository.insertAccessoriesTransferStorage(newTarget, targetStorageId);
            } else if (accessoriesRepository.transferTargetInventory(targets.get(0).getId(), number, occupiedMove) != 1) {
                throw new IllegalStateException("辅料[" + flCode + "]目标库位上架失败，整批已回滚，请刷新重试");
            }

            Accessories outFlow = createTransferFlow(flCode, source, number.negate(), operator, time);
            Accessories inFlow = createTransferFlow(flCode, target, number, operator, time);
            if (accessoriesRepository.insertAccessoriesTransferFlow(outFlow, true) != 1
                    || accessoriesRepository.insertAccessoriesTransferFlow(inFlow, false) != 1) {
                throw new IllegalStateException("辅料[" + flCode + "]移库流水写入失败，整批已回滚");
            }
        }
        return normalized.size();
    }

    private Accessories createStorageQuery(String storageCode) {
        Accessories query = new Accessories();
        query.setStorageCode(storageCode);
        return query;
    }

    private Accessories createTransferFlow(String flCode, String storageCode, BigDecimal number,
                                           String operator, String time) {
        Accessories flow = new Accessories();
        flow.setFlCode(flCode);
        flow.setStorageCode(storageCode);
        flow.setStorageNumber(number);
        flow.setCreateOperator(operator);
        flow.setCreateTime(time);
        return flow;
    }

    private String inventoryFlowTime() {
        return java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    //面料上架
    @Transactional
    public boolean fabricShelving(Fabric fabric){
        validateFabricShelvingRequest(fabric);
        List<Fabric> currentList = accessoriesRepository.selectFabricShelvingState(fabric);
        if(currentList.isEmpty()){
            throw new RuntimeException("该面料编码不存在或已停用");
        }
        if(!accessoriesRepository.existsFabricStorageCode(fabric.getFabricBoxCode())){
            throw new RuntimeException("该跺脚架/库位编码不存在");
        }

        Fabric current = currentList.get(0);
        boolean currentlyShelved = current.getComplete() != null && current.getComplete() == 1
                && current.getFabricBoxCode() != null && !current.getFabricBoxCode().trim().isEmpty();
        fabric.setOldStorageCode(currentlyShelved ? current.getFabricBoxCode() : null);
        fabric.setNewStorageCode(fabric.getFabricBoxCode());
        fabric.setFabricWeightDiff(weightDifference(current.getFabricWeight(), fabric.getFabricWeight()));

        List<Fabric> fabricList = accessoriesRepository.selectFabricStorageData(fabric);
        //如果不存在插入，如果存在，判断是否已下架
        int storageResult;
        if(!fabricList.isEmpty()){
            int complete = fabricList.get(0).getComplete();
            String fabricBoxCode = fabricList.get(0).getFabricBoxCode();
            //0为已下架，则再次上架。未下架不能上架
            if(complete == 0){
                storageResult = accessoriesRepository.updateFabricStorage(fabric);
            }else{
                //同一面料允许换跺脚架；相同跺脚架则视为数值更新。
                storageResult = accessoriesRepository.updateFabricStorage(fabric);
            }
        }else{
            storageResult = accessoriesRepository.insertFabricStorage(fabric);
        }
        if(storageResult <= 0){
            throw new RuntimeException("面料上架关系更新失败");
        }
        if(accessoriesRepository.fabricUpdate(fabric) <= 0){
            throw new RuntimeException("该面料数值更新失败");
        }
        if(accessoriesRepository.insertFabricFlow(fabric, "shelving") <= 0){
            throw new RuntimeException("面料流水记录插入失败");
        }
        return true;
    }
    //跺脚架上架
    @Transactional
    public boolean fabricBoxShelving(Fabric fabric){
        if(fabric == null || isBlank(fabric.getFabricBoxCode())){
            throw new IllegalArgumentException("跺脚架编码不能为空");
        }
        if(isBlank(fabric.getStorageCode())){
            throw new IllegalArgumentException("库位编码不能为空");
        }
        fabric.setFabricBoxCode(fabric.getFabricBoxCode().trim());
        fabric.setStorageCode(fabric.getStorageCode().trim());
        if(!accessoriesRepository.existsActiveFabricBoxCode(fabric.getFabricBoxCode())){
            throw new RuntimeException("该跺脚架编码不存在或已下架");
        }
        if(!accessoriesRepository.existsFabricStorageCode(fabric.getStorageCode())){
            throw new RuntimeException("该库位编码不存在");
        }
        List<Fabric> fabricList = accessoriesRepository.selectBoxInStorage(fabric);
        if(!fabricList.isEmpty()){
            return accessoriesRepository.updateFabricBoxStorage(fabric) > 0;
        }else{
            return accessoriesRepository.insertFabricBoxStorage(fabric) > 0;
        }
    }
    //面料下架
    @Transactional
    public boolean fabricDelist(Fabric fabric){
        if (fabric == null || isBlank(fabric.getFabricCode())) {
            throw new IllegalArgumentException("面料编码不能为空");
        }
        String code = fabric.getFabricCode().trim();
        List<String> racks = accessoriesRepository.lockActiveFabricRacks(code);
        if (racks.size() != 1 || isBlank(racks.get(0))) {
            throw new IllegalArgumentException("该面料没有有效上架记录或存在重复在架记录，请刷新核实");
        }
        delistFabricWithFlow(code, racks.get(0), fabric.getCreateOperator(), fabricFlowTime());
        return true;
    }
    /** 批量面料下架：全部位置核验通过后统一解除关联，任一失败回滚整批。 */
    @Transactional
    public int batchFabricDelist(List<Fabric> selections, String operator) {
        if (selections == null || selections.isEmpty() || selections.size() > 500) {
            throw new IllegalArgumentException("请选择1至500条面料记录");
        }
        Map<String, String> racks = new TreeMap<>();
        for (Fabric selection : selections) {
            if (selection == null || isBlank(selection.getFabricCode()) || isBlank(selection.getFabricBoxCode())) {
                throw new IllegalArgumentException("面料编码和跺脚架编码不能为空，请重新查询");
            }
            String code = selection.getFabricCode().trim();
            String rack = selection.getFabricBoxCode().trim();
            if (racks.putIfAbsent(code, rack) != null) {
                throw new IllegalArgumentException("面料 " + code + " 被重复选中，请重新查询");
            }
        }
        // 固定加锁顺序，降低多批次同时操作时死锁的概率。
        for (Map.Entry<String, String> entry : racks.entrySet()) {
            List<String> current = accessoriesRepository.lockActiveFabricRacks(entry.getKey());
            if (current.size() != 1 || !entry.getValue().equals(current.get(0))) {
                throw new IllegalArgumentException("面料 " + entry.getKey() + " 已移架、下架或存在重复在架记录，整批未下架，请刷新重选");
            }
        }
        String time = fabricFlowTime();
        for (Map.Entry<String, String> entry : racks.entrySet()) {
            delistFabricWithFlow(entry.getKey(), entry.getValue(), operator, time);
        }
        return racks.size();
    }

    @Transactional
    public int batchFabricTransfer(List<Fabric> selections, String targetRackCode, String operator) {
        if (selections == null || selections.isEmpty() || selections.size() > 500) {
            throw new IllegalArgumentException("请选择1至500条面料记录");
        }
        if (isBlank(targetRackCode)) throw new IllegalArgumentException("目标跺脚架编码不能为空");
        String target = targetRackCode.trim();
        Map<String, String> racks = new TreeMap<>();
        for (Fabric selection : selections) {
            if (selection == null || isBlank(selection.getFabricCode()) || isBlank(selection.getFabricBoxCode())) {
                throw new IllegalArgumentException("面料编码和原跺脚架编码不能为空，请重新查询");
            }
            String code = selection.getFabricCode().trim();
            String rack = selection.getFabricBoxCode().trim();
            if (target.equals(rack)) throw new IllegalArgumentException("面料 " + code + " 已在目标跺脚架，请取消勾选后重试");
            if (racks.putIfAbsent(code, rack) != null) throw new IllegalArgumentException("面料 " + code + " 被重复选中，请重新查询");
        }
        if (!accessoriesRepository.existsFabricStorageCode(target)) {
            throw new IllegalArgumentException("目标跺脚架编码不存在");
        }
        // 先按固定顺序锁定并核对全部原位置，再执行移库及流水写入。
        for (Map.Entry<String, String> entry : racks.entrySet()) {
            List<String> current = accessoriesRepository.lockActiveFabricRacks(entry.getKey());
            if (current.size() != 1 || !entry.getValue().equals(current.get(0))) {
                throw new IllegalArgumentException("面料 " + entry.getKey() + " 已移架、下架或存在重复在架记录，整批未移库，请刷新重选");
            }
        }
        String time = fabricFlowTime();
        for (Map.Entry<String, String> entry : racks.entrySet()) {
            if (accessoriesRepository.transferSelectedFabricRack(entry.getKey(), entry.getValue(), target) != 1) {
                throw new IllegalStateException("面料 " + entry.getKey() + " 移库失败，整批已回滚，请刷新重试");
            }
            Fabric flow = new Fabric();
            flow.setFabricCode(entry.getKey());
            flow.setOldStorageCode(entry.getValue());
            flow.setNewStorageCode(target);
            flow.setFabricWeightDiff("0");
            flow.setCreateOperator(operator);
            flow.setCreateTime(time);
            if (accessoriesRepository.insertFabricFlow(flow, "transfer") != 1) {
                throw new IllegalStateException("面料 " + entry.getKey() + " 移库流水写入失败，整批已回滚");
            }
        }
        return racks.size();
    }

    private void delistFabricWithFlow(String code, String rack, String operator, String time) {
        if (accessoriesRepository.delistSelectedFabricRack(code, rack) != 1) {
            throw new IllegalStateException("面料 " + code + " 下架失败，本次操作已回滚，请刷新重试");
        }
        Fabric flow = new Fabric();
        flow.setFabricCode(code);
        flow.setOldStorageCode(rack);
        flow.setNewStorageCode(null);
        flow.setFabricWeightDiff("0");
        flow.setCreateOperator(operator);
        flow.setCreateTime(time);
        if (accessoriesRepository.insertFabricFlow(flow, "delist") != 1) {
            throw new IllegalStateException("面料 " + code + " 下架流水写入失败，本次操作已回滚");
        }
    }

    private String fabricFlowTime() {
        return java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    //面料重量更新
    @Transactional
    public boolean fabricUpdate(Fabric fabric){
        validateFabricValueRequest(fabric);
        List<Fabric> currentList = accessoriesRepository.selectFabricShelvingState(fabric);
        if(currentList.isEmpty()){
            throw new RuntimeException("该面料不存在！");
        }
        Fabric current = currentList.get(0);
        String currentStorage = current.getComplete() != null && current.getComplete() == 1
                ? current.getFabricBoxCode() : null;
        fabric.setOldStorageCode(currentStorage);
        fabric.setNewStorageCode(currentStorage);
        fabric.setFabricWeightDiff(weightDifference(current.getFabricWeight(), fabric.getFabricWeight()));

        if(accessoriesRepository.fabricUpdate(fabric) <= 0){
            throw new RuntimeException("该面料不存在！");
        }
        if(accessoriesRepository.insertFabricFlow(fabric, "update") <= 0){
            throw new RuntimeException("面料流水记录插入失败");
        }
        return true;
    }

    private void validateFabricShelvingRequest(Fabric fabric){
        if(fabric == null || isBlank(fabric.getFabricCode())){
            throw new IllegalArgumentException("面料编码不能为空");
        }
        if(isBlank(fabric.getFabricBoxCode())){
            throw new IllegalArgumentException("跺脚架/库位编码不能为空");
        }
        fabric.setFabricCode(fabric.getFabricCode().trim());
        fabric.setFabricBoxCode(fabric.getFabricBoxCode().trim());
        validateFabricValueRequest(fabric);
    }

    private void validateFabricValueRequest(Fabric fabric){
        if(fabric == null || isBlank(fabric.getFabricCode())){
            throw new IllegalArgumentException("面料编码不能为空");
        }
        if(isBlank(fabric.getFabricWeight())){
            throw new IllegalArgumentException("面料数值不能为空");
        }
        if(isBlank(fabric.getFabricUnit())){
            throw new IllegalArgumentException("面料单位不能为空");
        }
        fabric.setFabricCode(fabric.getFabricCode().trim());
        fabric.setFabricWeight(fabric.getFabricWeight().trim());
        fabric.setFabricUnit(fabric.getFabricUnit().trim());
        try{
            new BigDecimal(fabric.getFabricWeight().trim());
        }catch(NumberFormatException e){
            throw new IllegalArgumentException("面料数值必须是数字");
        }
    }

    public boolean existsFabricStorageCode(String storageCode){
        return storageCode != null && !storageCode.trim().isEmpty()
                && accessoriesRepository.existsFabricStorageCode(storageCode.trim());
    }

    /** 按面料名称查询同款面料在库位置；存在返回第一条在架记录，不存在返回 null。 */
    public Fabric findSameNameFabricStorage(Fabric fabric){
        if(fabric == null || isBlank(fabric.getFabricName())){
            throw new IllegalArgumentException("面料名称不能为空");
        }
        List<Fabric> list = accessoriesRepository.selectSameNameFabricStorage(fabric.getFabricName().trim());
        return list.isEmpty() ? null : list.get(0);
    }

    // ==================== 面料盘点核验 ====================

    /** 面料盘点核验：扫跺脚架（库位）返回该位置在架的面料明细列表。 */
    public List<Fabric> fabricStocktakeList(Fabric fabric){
        if(fabric == null || isBlank(fabric.getFabricBoxCode())){
            throw new IllegalArgumentException("跺脚架编码不能为空");
        }
        String fabricBoxCode = fabric.getFabricBoxCode().trim();
        if(!accessoriesRepository.existsFabricStorageCode(fabricBoxCode)){
            throw new RuntimeException("该跺脚架/库位编码不存在");
        }
        return accessoriesRepository.selectFabricBoxDetail(fabricBoxCode);
    }

    /** 面料盘点核验：查面料当前所在跺脚架（库位）；未上架返回 null。 */
    public Fabric findFabricCurrentBox(Fabric fabric){
        if(fabric == null || isBlank(fabric.getFabricCode())){
            throw new IllegalArgumentException("面料编码不能为空");
        }
        List<Fabric> list = accessoriesRepository.selectFabricCurrentBox(fabric.getFabricCode().trim());
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Fabric> fabricStocktakeEditList(Fabric fabric) {
        if (fabric == null || isBlank(fabric.getFabricBoxCode())) {
            throw new IllegalArgumentException("请扫描跺脚架编码");
        }
        String boxCode = fabric.getFabricBoxCode().trim();
        if (!accessoriesRepository.existsFabricStorageCode(boxCode)) {
            throw new IllegalArgumentException("跺脚架编码不存在");
        }
        return accessoriesRepository.selectFabricStocktakeRows(boxCode, null, false);
    }

    @Transactional
    public void saveFabricStocktake(Fabric fabric) {
        if (fabric == null || isBlank(fabric.getFabricCode()) || isBlank(fabric.getFabricBoxCode())) {
            throw new IllegalArgumentException("面料编码和跺脚架编码不能为空");
        }
        // 兼容尚未刷新页面的旧客户端参数，但两种请求都只写入盘点数值。
        String weight = fabric.getStocktakeNumber() != null ? fabric.getStocktakeNumber() : fabric.getFabricWeight();
        if (isBlank(weight) || weight.trim().length() > 30 || !weight.trim().matches("[0-9]+(\\.[0-9]+)?")) {
            throw new IllegalArgumentException("面料数值必须为大于或等于0的数字");
        }
        String date = fabric.getInstockTime();
        if (isBlank(date)) {
            fabric.setInstockTime(null);
        } else {
            date = date.trim();
            try {
                if (!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || date.startsWith("0000")) {
                    throw new IllegalArgumentException();
                }
                java.time.LocalDate.parse(date);
            } catch (Exception e) {
                throw new IllegalArgumentException("请选择有效的生产日期（年-月-日）");
            }
            fabric.setInstockTime(date);
        }
        fabric.setFabricCode(fabric.getFabricCode().trim());
        fabric.setFabricBoxCode(fabric.getFabricBoxCode().trim());
        fabric.setStocktakeNumber(new BigDecimal(weight.trim()).stripTrailingZeros().toPlainString());
        List<Fabric> current = accessoriesRepository.selectFabricStocktakeRows(
                fabric.getFabricBoxCode(), fabric.getFabricCode(), true);
        if (current.size() != 1) {
            throw new IllegalArgumentException("面料已移架、下架、停用或编码重复，请重新扫描跺脚架");
        }
        fabric.setStocktakeTime(java.time.LocalDateTime.now().format(
                java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        int updated = accessoriesRepository.updateFabricStocktake(fabric);
        if (updated > 1) throw new IllegalStateException("面料编码重复，已取消保存");
        // MySQL 在 useAffectedRows=true 时，同值保存可能返回0；再次确认位置有效。
        if (updated == 0 && accessoriesRepository.selectFabricStocktakeRows(
                fabric.getFabricBoxCode(), fabric.getFabricCode(), true).size() != 1) {
            throw new IllegalArgumentException("面料位置已变更，请重新扫描跺脚架");
        }
        // 盘点仅维护参考数值、盘点时间和生产日期，不修改实际库存或写入流水。
    }

    private String weightDifference(String oldWeight, String newWeight){
        BigDecimal oldValue = isBlank(oldWeight) ? BigDecimal.ZERO : new BigDecimal(oldWeight.trim());
        BigDecimal newValue = new BigDecimal(newWeight.trim());
        return newValue.subtract(oldValue).stripTrailingZeros().toPlainString();
    }

    private boolean isBlank(String value){
        return value == null || value.trim().isEmpty();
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

    /** 修改辅料库位库存备注；备注归属于辅料与库位的库存记录。 */
    @Transactional
    public boolean updateStorageRemark(Accessories accessories){
        if(accessories == null || isBlank(accessories.getFlCode())){
            throw new IllegalArgumentException("物料编码不能为空");
        }
        if(isBlank(accessories.getStorageCode())){
            throw new IllegalArgumentException("库位编码不能为空");
        }
        String flCode = accessories.getFlCode().trim();
        String storageCode = accessories.getStorageCode().trim();
        String remark = accessories.getRemark() == null ? "" : accessories.getRemark().trim();
        if(remark.length() > 255){
            throw new IllegalArgumentException("库位备注不能超过255个字符");
        }
        return accessoriesRepository.updateStorageRemark(flCode, storageCode, remark) > 0;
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
    @Transactional
    public boolean updateFlBase(Accessories accessories){
        if (accessories == null || isBlank(accessories.getFlCode())) {
            throw new IllegalArgumentException("辅料编码不能为空");
        }
        String flCode = accessories.getFlCode().trim();
        String supplier = requireAccessorySupplier(accessories);
        requireAccessoryComponents(accessories, "修改辅料");
        normalizeAccessoryComponents(accessories);
        accessoriesRepository.requireActiveAccessories(Collections.singletonList(flCode));
        accessories.setFlCode(flCode);
        accessories.setSupplier(supplier);
        if (accessories.getStandardWeight() != null) {
            BigDecimal weight = accessories.getStandardWeight().setScale(4, RoundingMode.HALF_UP);
            if (weight.signum() <= 0) {
                throw new IllegalArgumentException("标准克重必须大于0，且保留4位小数后不能为0");
            }
            if (accessories.getStandardUser() == null || accessories.getStandardUser().trim().isEmpty()) {
                throw new IllegalArgumentException("未获取到当前登录人员姓名，请重新登录");
            }
            accessories.setStandardWeight(weight);
            accessories.setStandardUser(accessories.getStandardUser().trim());
        }
        String fullName = accessories.getFlName() + accessories.getFlColor() + accessories.getFlType();
        List<AccessorySupplierCandidate> candidates = accessoriesRepository.findActiveAccessorySupplierCandidates(
                accessories.getFlName(), accessories.getFlColor(), accessories.getFlType(), true);
        boolean otherExists = candidates.stream()
                .anyMatch(row -> !flCode.equals(row.getFlCode()) && sameSupplier(row.getSupplier(), supplier));
        if(otherExists){
            String conflict = candidates.stream().filter(row -> !flCode.equals(row.getFlCode()))
                    .map(AccessorySupplierCandidate::getFlCode).findFirst().orElse("");
            throw new IllegalArgumentException("辅料[" + fullName + "]的供应商已被编码[" + conflict + "]使用，请更换供应商");
        }
        try {
            return accessoriesRepository.updateFlBase(accessories) > 0;
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("辅料[" + fullName + "]已存在相同供应商档案，请勿重复修改");
        }
    }
    /** 整批事务：失效选择先拒绝，只有全部有效时才更新。 */
    @Transactional
    public int batchUpdateStandardWeight(AccessoryBatchStandardWeightRequest request){
        if (request == null || request.getIds() == null || request.getIds().isEmpty()) {
            throw new IllegalArgumentException("请先勾选需要维护的辅料");
        }
        if (request.getIds().stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("选中的辅料记录无效，请重新查询");
        }
        List<Integer> ids = request.getIds().stream().distinct().sorted().collect(Collectors.toList());
        if (request.getStandardWeight() == null) {
            throw new IllegalArgumentException("请输入标准重量");
        }
        BigDecimal weight = request.getStandardWeight().setScale(4, RoundingMode.HALF_UP);
        if (weight.signum() <= 0) {
            throw new IllegalArgumentException("标准重量必须大于0，且保留4位小数后不能为0");
        }
        if (request.getStandardUser() == null || request.getStandardUser().trim().isEmpty()) {
            throw new IllegalArgumentException("请填写盘点人");
        }
        String operator = request.getStandardUser().trim();
        List<Integer> activeIds = accessoriesRepository.lockActiveAccessoryIds(ids);
        if (activeIds.size() != ids.size() || !new HashSet<>(activeIds).equals(new HashSet<>(ids))) {
            throw new IllegalArgumentException("部分辅料已删除或停用，本次未更新，请重新查询后勾选");
        }
        accessoriesRepository.batchUpdateAccessoryStandardWeight(ids, weight, operator);
        // 同值重复提交也成功：返回本次确认保存的记录数，不依赖 JDBC 的 changed-rows 配置。
        return ids.size();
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
    @Transactional
    public boolean addInStorageCode(Accessories accessories){
        if (accessories == null || isBlank(accessories.getBatch())) {
            throw new IllegalArgumentException("入库批次不能为空");
        }
        accessories.setBatch(accessories.getBatch().trim());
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
        originOrder.setSourceNo(originOrder.getSourceNo() == null ? null : originOrder.getSourceNo().trim());
        // OMS自动建单会传入合同签订/排单完成时间；手工历史订单才回退到单号日期。
        if(originOrder.getPlanOrderDate() == null || originOrder.getPlanOrderDate().trim().isEmpty()){
            originOrder.setPlanOrderDate(FlSourceOrderPlanDateParser.parse(originOrder.getSourceNo()));
        }
        // 模版导入（非 OMS 来源）：标记为手工建单，且时效开始时间取导入时间 create_time。
        applyManualSourceDefaults(originOrder);
        List<Accessories> details = originOrder.getAccessoriesList();
        if(details == null || details.isEmpty()){
            throw new IllegalArgumentException("来源单明细不能为空");
        }
        for (Accessories detail : details) {
            detail.setFlCode(resolveSourceAccessoryCode(detail));
        }
        int result = accessoriesRepository.selectSourceOrder(originOrder);
        if(result > 0){
            throw new RuntimeException("该订单已存在！");
        }else {
            int source_id = accessoriesRepository.insertSourceOrder(originOrder);
            return accessoriesRepository.insertSourceOrderDetail(originOrder,source_id) > 0;
        }
    }

    /** 手工建单标识：加在备注里，便于列表区分与排查。 */
    public static final String MANUAL_SOURCE_TAG = "【手工建单】";

    /**
     * 手工建单（模版导入）的默认值：只打「手工建单」标记。
     * 「合同签订时间」「排单时间」都留空，时效开始时间由
     * COALESCE(plan_order_date, schedule_time, create_time) 自动回退到导入时间 createTime。
     * OMS 自动建单的 remark 固定含 "OMS"，不走这里。
     */
    private void applyManualSourceDefaults(OriginOrder originOrder){
        String remark = originOrder.getRemark() == null ? "" : originOrder.getRemark().trim();
        if(remark.contains("OMS")) return;
        if(!remark.contains(MANUAL_SOURCE_TAG)){
            originOrder.setRemark(remark.isEmpty() ? MANUAL_SOURCE_TAG : remark + " " + MANUAL_SOURCE_TAG);
        }
        originOrder.setPlanOrderDate(null);
        originOrder.setScheduleTime(null);
    }

    /**
     * 是否手工建单（模版导入）：明细里没有任何 OMS 数（occupy_number 全为空），
     * 且备注不是 OMS 自动建单产生的（历史 OMS 单可能也没有占用数，不能误判）。
     */
    public boolean isManualSourceOrder(Integer sourceNoId){
        if(sourceNoId == null) return false;
        if(accessoriesRepository.countDetailsWithOmsNumbers(sourceNoId) > 0) return false;
        String remark = accessoriesRepository.findSourceOrderRemark(sourceNoId);
        return remark == null || !remark.toUpperCase().contains("OMS");
    }
    public Map<String,Object> getSourceOrderList(OriginOrder originOrder){
        int offset = (originOrder.getPageNum() - 1) * originOrder.getPageSize();
        return accessoriesRepository.getSourceOrderList(originOrder,offset);
    }

    @Transactional
    public boolean updateSourceOrderUrgent(OriginOrder originOrder){
        if(originOrder == null || originOrder.getMainId() == null){
            throw new IllegalArgumentException("生产单id不能为空");
        }
        if(originOrder.getIsUrgent() == null ||
                (originOrder.getIsUrgent() != 0 && originOrder.getIsUrgent() != 1)){
            throw new IllegalArgumentException("加急状态只能为0或1");
        }
        return accessoriesRepository.updateSourceOrderUrgent(
                originOrder.getMainId(), originOrder.getIsUrgent()) == 1;
    }

    @Transactional
    public boolean updateSourceOrderSpecialSituation(OriginOrder originOrder){
        if(originOrder == null || originOrder.getMainId() == null){
            throw new IllegalArgumentException("生产单id不能为空");
        }
        String specialSituation = originOrder.getUnexpectedSituation() == null
                ? null : originOrder.getUnexpectedSituation().trim();
        if(specialSituation != null && specialSituation.length() > 255){
            throw new IllegalArgumentException("特殊情况不能超过255个字符");
        }
        if(specialSituation != null && specialSituation.isEmpty()){
            specialSituation = null;
        }
        return accessoriesRepository.updateSourceOrderSpecialSituation(
                originOrder.getMainId(), specialSituation) == 1;
    }

    /** 回填「合同签订时间」（时效开始时间）。 */
    public boolean updateSourceOrderPlanOrderDate(Integer sourceNoId, String planOrderDate){
        if(sourceNoId == null) return false;
        return accessoriesRepository.updateSourceOrderPlanOrderDate(sourceNoId, planOrderDate) > 0;
    }

    /** 修改生产单的工厂与备注；传空串等于清空该字段。 */
    @Transactional
    public boolean updateSourceOrderFactoryRemark(OriginOrder originOrder){
        if(originOrder == null || originOrder.getMainId() == null){
            throw new IllegalArgumentException("生产单id不能为空");
        }
        String factory = normalizeNullableText(originOrder.getFactory(), "工厂");
        String remark = normalizeNullableText(originOrder.getRemark(), "备注");
        return accessoriesRepository.updateSourceOrderFactoryRemark(
                originOrder.getMainId(), factory, remark) == 1;
    }

    /** 去空格并把空串归为 null，同时校验长度上限（列长度 255）。 */
    private String normalizeNullableText(String value, String label){
        String text = value == null ? null : value.trim();
        if(text != null && text.isEmpty()) return null;
        if(text != null && text.length() > 255){
            throw new IllegalArgumentException(label + "不能超过255个字符");
        }
        return text;
    }

    public List<Accessories> getSourceOrderDetail(OriginOrder originOrder){
        return accessoriesRepository.getSourceOrderDetail(originOrder);
    }
    public boolean hasGeneratedOutboundForSourceDetail(Integer sourceNoId, String flCode){
        return accessoriesRepository.hasGeneratedOutboundForSourceDetail(sourceNoId, flCode);
    }
    public int updateSourceDetailStockNumber(Integer detailId, BigDecimal stockNumber){
        return accessoriesRepository.updateSourceDetailStockNumber(detailId, stockNumber);
    }
    public int updateSourceDetailOmsNumbers(Integer detailId, BigDecimal stockNumber, BigDecimal occupyNumber){
        return accessoriesRepository.updateSourceDetailOmsNumbers(detailId, stockNumber, occupyNumber);
    }
    public String findSourceNoById(Integer sourceNoId){
        return accessoriesRepository.findSourceNoById(sourceNoId);
    }
    //生成出库单
    @Transactional
    public boolean generateOutOrder(OriginOrder originOrder){
        Integer sourceNoId = originOrder.getMainId();
        int is_out = accessoriesRepository.lockSourceOrderOutboundStatus(sourceNoId);
        List<Accessories> sourceDetails = accessoriesRepository.getSourceOrderDetail(originOrder);
        // 手工建单（没有 OMS 数）：不走任何 OMS 占用逻辑，直接按明细的仓库发数出库。
        boolean manual = isManualSourceOrder(sourceNoId);
        // 出库数量规则见 outgoingQuantity()，算好的数量写入 stockNumber 传给仓储层写出库明细。
        List<Accessories> eligible = new ArrayList<>();
        for(Accessories item : sourceDetails){
            BigDecimal qty = outgoingQuantity(item, manual);
            if(qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) continue;
            if(item.getFlName() != null && SNAP_FASTENER_KIT_NAME.equals(item.getFlName().trim())){
                // 旧单已按整套编码出库的，补入其他辅料时跳过，避免重复出库。
                if(is_out == 1 && accessoriesRepository.hasGeneratedOutboundForSourceDetail(sourceNoId, item.getFlCode())) continue;
                for(Accessories part : splitSnapFastenerKit(item, qty)){
                    if(is_out != 1 || !accessoriesRepository.hasGeneratedOutboundForSourceDetail(sourceNoId, part.getFlCode())){
                        eligible.add(part);
                    }
                }
                continue;
            }
            if(item.getFlCode() == null || item.getFlCode().trim().isEmpty()) continue;
            item.setStockNumber(qty);
            eligible.add(item);
        }
        if(eligible.isEmpty()){
            if(is_out == 1) throw new RuntimeException("没有新的符合条件的辅料需要加入出库单");
            throw new RuntimeException(manual
                    ? "该生产单为手工建单：当前没有『已匹配辅料编码且仓库发数大于 0』的明细，暂不能生成出库单"
                    : "当前没有『已匹配辅料编码且 OMS 占用数大于 0』的明细，暂不能生成出库单（占用为 0 的辅料需等 OMS 预分配）");
        }
        // 已有出库单时，只把后续核验通过且尚未生成出库明细的辅料补入原出库单。
        if(is_out == 1){
            Integer outId = accessoriesRepository.findActiveOutStorageId(sourceNoId);
            if(outId == null) throw new RuntimeException("未找到有效出库单");
            int added = 0;
            for(Accessories item : eligible){
                if(accessoriesRepository.addEligibleSourceDetailToOutbound(sourceNoId, outId,
                        item.getFlCode(), item.getStockNumber())) added++;
            }
            if(added == 0) throw new RuntimeException("没有新的符合条件的辅料需要加入出库单");
            return true;
        }
        String code = batchNoService.AccessoriesOutBatchNo();
        int id = accessoriesRepository.insertOutOrder(originOrder,code);
        accessoriesRepository.insertOutOrderDetail(id, eligible);
        if(accessoriesRepository.updateSourceOrderStatus(sourceNoId) == 0){
            throw new IllegalStateException("生产单出库状态更新失败");
        }
        return true;
    }

    private static final String SNAP_FASTENER_KIT_NAME = "塑钢四合扣四件套";
    private static final List<String> SNAP_FASTENER_PARTS = Arrays.asList("A", "B", "C", "D");

    private List<Accessories> splitSnapFastenerKit(Accessories item, BigDecimal quantity){
        List<Accessories> parts = new ArrayList<>(4);
        List<String> unmatched = new ArrayList<>();
        for(String suffix : SNAP_FASTENER_PARTS){
            Accessories part = new Accessories();
            part.setFlName(SNAP_FASTENER_KIT_NAME + suffix);
            part.setFlColor(item.getFlColor());
            part.setFlType(item.getFlType());
            String code = accessoriesRepository.getFlCode(part);
            if(code == null || code.trim().isEmpty()){
                unmatched.add(part.getFlName());
                continue;
            }
            part.setFlCode(code);
            part.setStockNumber(quantity);
            parts.add(part);
        }
        if(!unmatched.isEmpty()){
            throw new IllegalArgumentException("未匹配到启用的辅料编码：" + String.join("、", unmatched)
                    + "（颜色：" + Objects.toString(item.getFlColor(), "")
                    + "，规格：" + Objects.toString(item.getFlType(), "") + "）");
        }
        return parts;
    }

    private String snapFastenerPart(Accessories item){
        String name = item.getFlName() == null ? "" : item.getFlName().trim();
        if(!name.startsWith(SNAP_FASTENER_KIT_NAME)) return "";
        String suffix = name.substring(SNAP_FASTENER_KIT_NAME.length());
        return SNAP_FASTENER_PARTS.contains(suffix) ? suffix : "";
    }

    private Map<List<String>, Map<String, List<Accessories>>> groupSnapFastenerParts(List<Accessories> items){
        Map<List<String>, Map<String, List<Accessories>>> groups = new LinkedHashMap<>();
        for(Accessories item : items){
            String part = snapFastenerPart(item);
            if(part.isEmpty()) continue;
            List<String> key = Arrays.asList(item.getFlColor(), item.getFlType());
            groups.computeIfAbsent(key, ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(part, ignored -> new ArrayList<>()).add(item);
        }
        return groups;
    }

    private BigDecimal quantityOrZero(BigDecimal value){
        return value == null ? BigDecimal.ZERO : value.max(BigDecimal.ZERO);
    }

    private String snapFastenerVariant(List<String> key){
        return SNAP_FASTENER_KIT_NAME + "（颜色：" + Objects.toString(key.get(0), "")
                + "，规格：" + Objects.toString(key.get(1), "") + "）";
    }

    /** 同色同规格选中的四个部件，按待分配量和实际可用库存中的最小值发拣。 */
    private void capSnapFastenerPicking(List<Accessories> items){
        groupSnapFastenerParts(items).forEach((key, parts) -> {
            if(parts.size() != SNAP_FASTENER_PARTS.size()){
                List<String> missing = new ArrayList<>(SNAP_FASTENER_PARTS);
                missing.removeAll(parts.keySet());
                throw new IllegalArgumentException(snapFastenerVariant(key) + "需同时勾选 A、B、C、D，缺少 " + String.join("、", missing));
            }
            BigDecimal sets = parts.values().stream().map(rows -> {
                Map<String, BigDecimal> availableByCode = new HashMap<>();
                Map<String, BigDecimal> requiredByCode = new HashMap<>();
                for(Accessories row : rows){
                    availableByCode.putIfAbsent(row.getFlCode(), quantityOrZero(row.getAvailableNumber()));
                    requiredByCode.merge(row.getFlCode(), row.getStockNumber(), BigDecimal::add);
                }
                return requiredByCode.entrySet().stream()
                        .map(entry -> entry.getValue().min(availableByCode.get(entry.getKey())))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            }).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO).setScale(0, RoundingMode.DOWN);

            for(List<Accessories> rows : parts.values()){
                BigDecimal remaining = sets;
                Map<String, BigDecimal> availableByCode = new HashMap<>();
                for(Accessories row : rows){
                    BigDecimal available = availableByCode.computeIfAbsent(row.getFlCode(), ignored -> quantityOrZero(row.getAvailableNumber()));
                    BigDecimal quantity = remaining.min(row.getStockNumber()).min(available);
                    row.setAvailableNumber(quantity);
                    availableByCode.put(row.getFlCode(), available.subtract(quantity));
                    remaining = remaining.subtract(quantity);
                }
            }
        });
    }

    /** 弹力肩带最低出库量：不足该数量按该数量出。 */
    private static final BigDecimal SHOULDER_STRAP_MIN_QTY = new BigDecimal("1000");
    /** CPE 拉扣袋（含自动建单拆分出的「（新）/（旧）」行）出库不受 OMS 占用限制。 */
    private static final String CPE_BAG_NAME = "CPE印字磨砂透明拉扣袋";

    /**
     * 明细的出库数量规则：
     * 1) 辅料名称含「弹力肩带」：无论 OMS 占用如何，按需求数出库，不足 1000 按 1000（手工单同样适用）；
     * 2) 辅料名称含「CPE印字磨砂透明拉扣袋」（含「（新）/（旧）」）：无论 OMS 占用如何，按需求数出库（无最低值）；
     * 3) 手工建单（无 OMS 数）：按明细的仓库发数出库；
     * 4) 其余（OMS 自动建单）：按 OMS 占用数出库，占用为 0 或空则不出库。
     */
    private BigDecimal outgoingQuantity(Accessories item, boolean manual){
        String name = item.getFlName() == null ? "" : item.getFlName();
        if(name.contains("弹力肩带")){
            BigDecimal demand = item.getDemand() == null ? BigDecimal.ZERO : item.getDemand();
            return demand.compareTo(SHOULDER_STRAP_MIN_QTY) < 0 ? SHOULDER_STRAP_MIN_QTY : demand;
        }
        if(name.contains(CPE_BAG_NAME)){
            return item.getDemand() == null ? BigDecimal.ZERO : item.getDemand();
        }
        if(manual) return item.getStockNumber();
        return item.getOccupyNumber();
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

        Accessories request = accessoriesList.get(0);
        Set<Integer> ids = new TreeSet<>();
        for(Accessories item : accessoriesList){
            if(item.getId() == null || request.getMainId() == null || !Objects.equals(request.getMainId(), item.getMainId())
                    || !ids.add(item.getId())){
                throw new IllegalArgumentException("请选择同一出库单内有效且不重复的明细");
            }
        }
        List<Accessories> selected = accessoriesRepository.lockOutboundDetailsForPicking(request.getMainId(), ids);
        if(selected.size() != ids.size()) throw new IllegalStateException("部分出库明细已变更，请刷新后重试");
        List<Accessories> accessoriesListSure = new ArrayList<>(validateStock(selected));
        capSnapFastenerPicking(accessoriesListSure);
        accessoriesListSure.removeIf(item -> !snapFastenerPart(item).isEmpty() && item.getAvailableNumber().signum() == 0);
        if(accessoriesListSure.isEmpty()) throw new IllegalStateException("塑钢四合扣四件套库存不足，当前无法配成一套");
        if(accessoriesListSure.stream().anyMatch(item -> quantityOrZero(item.getAvailableNumber()).signum() == 0)){
            throw new IllegalStateException("选中的物料中存在可用库存为 0 的记录，无法生成拣货单");
        }
        accessoriesListSure.get(0).setCreateTime(request.getCreateTime());
        accessoriesListSure.get(0).setCreateOperator(request.getCreateOperator());

        // 1. 生成拣货单号
        String JhCode = batchNoService.AccessoriesPackingBatchNo();
        // 2. 插入拣货单主表，获取自增主键
        Long fl_packing_order_id = accessoriesRepository.addPackingOrder(JhCode, accessoriesListSure);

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
                if(snapFastenerPart(accessories).isEmpty()){
                    accessoriesRepository.addPackingOrderDetail_available(occupiedLocations, fl_packing_order_id);
                }else{
                    snapFastenerPickingRepository.insertPickingDetails(fl_packing_order_id, accessories.getId(), occupiedLocations);
                }
                // 4c. 短配：将原出库单明细的 stock_number 修改为实际可用量（例如原50→改为30）
                accessoriesRepository.updateOutStorageDetailStockNumber(accessories.getId(), availableNumber);
                // 4d. 新增一条差值出库单明细（例如差值20，is_assign=0，等待后续补货拣货）
                accessoriesRepository.addOutStorageOrderDetail(accessories);
            }else{
                // 可用 >= 发货：全部拣货
                // 5a. 占用发货数量库存（按库位逐个占用，含乐观锁），返回各库位占用量
                List<Accessories> occupiedLocations = accessoriesRepository.stockOccupyStorage(accessories);
                // 5b. 按各库位分别生成拣货明细
                if(snapFastenerPart(accessories).isEmpty()){
                    accessoriesRepository.addPackingOrderDetail_stock(occupiedLocations, fl_packing_order_id);
                }else{
                    snapFastenerPickingRepository.insertPickingDetails(fl_packing_order_id, accessories.getId(), occupiedLocations);
                }
            }
        }

        // 6. 精确更新原出库单明细状态为已分配（仅更新原明细，不影响差值新增的明细）
        if(!originalDetailIds.isEmpty()){
            int updated = accessoriesRepository.updateOutStorageOrderDetailStatus(originalDetailIds);
            if(updated != originalDetailIds.size()){
                throw new IllegalStateException("出库明细状态更新失败，请刷新后重试");
            }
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
    @Transactional
    public boolean assignPickingOrder(OriginOrder originOrder){
        boolean assigned = accessoriesRepository.assignPickingOrder(originOrder) > 0;
        if(assigned){
            refreshOrderStatusByPickingOrder(originOrder.getId());
        }
        return assigned;
    }
    //pda拣货单查询
    public List<OriginOrder> getPickingOrderByUserId(OriginOrder originOrder){
        return accessoriesRepository.getPickingOrderByUserId(originOrder);
    }
    //拣货完成上传
    @Transactional
    public boolean submitPickingItem(Accessories accessories){
        lockPickingWork(accessories.getMainId());
        Accessories detail = lockUnpickedDetail(accessories);
        if(!snapFastenerPart(detail).isEmpty()){
            if(accessories.getStockNumber() == null || accessories.getStockNumber().compareTo(detail.getStockNumber()) != 0){
                throw new IllegalArgumentException("四合扣套件部件请按分配数量拣货，实物不足请使用报缺");
            }
            accessories.setExtraNumber(BigDecimal.ZERO);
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
        }else{
            System.out.println("该拣货单已经作业过");
        }
        refreshOrderStatusByPickingOrder(accessories.getMainId());
        return true;
    }
    private Accessories lockUnpickedDetail(Accessories request){
        Accessories detail = accessoriesRepository.lockPickingDetail(request.getId());
        if(detail == null || !Objects.equals(detail.getMainId(), request.getMainId())
                || !Objects.equals(detail.getFlCode(), request.getFlCode())
                || !Objects.equals(detail.getStorageCode(), request.getStorageCode()) || detail.getStorageCode() == null){
            throw new IllegalStateException("拣货明细已变更，请刷新后重试");
        }
        if(!Integer.valueOf(0).equals(detail.getComplete())) throw new IllegalStateException("此记录已下架，请刷新后重试");
        return detail;
    }

    @Transactional
    public boolean completePickingOrder(Accessories accessories){
        lockPickingWork(accessories.getMainId());
        accessoriesRepository.updatePickingOrderStatusEnd(accessories,4,3);//更新拣货单状态
        refreshOrderStatusByPickingOrder(accessories.getMainId());
        return true;
    }

    private void lockPickingWork(Integer pickingId){
        if(pickingId == null || !snapFastenerPickingRepository.lockWorkingOrder(pickingId)){
            throw new IllegalStateException("拣货单不在作业中，请刷新后重试");
        }
        requireNoKitReturns(pickingId);
    }

    private void requireNoKitReturns(int pickingId){
        if(!snapFastenerPickingRepository.pendingReturns(pickingId, false).isEmpty()){
            throw new IllegalStateException("请先将四件套的多拣部件归还库位，并在 PDA 确认");
        }
    }

    public List<ReturnItem> getPendingKitReturns(Integer pickingId){
        if(pickingId == null) throw new IllegalArgumentException("拣货单 ID 不能为空");
        return snapFastenerPickingRepository.pendingReturns(pickingId, false);
    }

    @Transactional
    public void confirmKitReturns(Integer pickingId, List<Long> returnIds, String operator){
        if(pickingId == null || returnIds == null || returnIds.isEmpty()) throw new IllegalArgumentException("缺少待归还记录");
        boolean working = snapFastenerPickingRepository.lockWorkingOrder(pickingId);
        List<ReturnItem> pending = snapFastenerPickingRepository.pendingReturns(pickingId, true);
        if(pending.isEmpty()) return;
        if(!working) throw new IllegalStateException("拣货单状态已变更，请联系管理员核对待归还记录");
        Set<Long> pendingIds = pending.stream().map(item -> item.id).collect(Collectors.toSet());
        if(!pendingIds.equals(new HashSet<>(returnIds))){
            throw new IllegalStateException("待归还清单已变化，请核对最新清单后再确认");
        }
        for(ReturnItem item : pending) snapFastenerPickingRepository.confirmReturn(item, operator);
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
        if(accessories == null || accessories.isEmpty()) throw new IllegalArgumentException("请先选择拣货单");
        Accessories first = accessories.get(0);
        Set<Integer> pickingIds = new TreeSet<>();
        for(Accessories order : accessories){
            if(order.getId() == null || first.getMainId() == null || first.getFatherId() == null
                    || !Objects.equals(first.getMainId(), order.getMainId())
                    || !Objects.equals(first.getFatherId(), order.getFatherId()) || !pickingIds.add(order.getId())){
                throw new IllegalArgumentException("请选择同一出库单内有效且不重复的拣货单");
            }
        }
        List<Accessories> orders = new ArrayList<>(accessories);
        orders.sort(Comparator.comparing(Accessories::getId));
        int[] updated = accessoriesRepository.updatePickingStatus(orders);
        if(updated.length != orders.size() || Arrays.stream(updated).anyMatch(count -> count != 1)){
            throw new IllegalStateException("部分拣货单未完成或已安排发货，请刷新后重试");
        }
        List<Accessories> details = accessoriesRepository.getPickingDetails(pickingIds).stream()
                .filter(row -> !isCancelledKitPickingRow(row)).collect(Collectors.toList());
        if(details.isEmpty()) throw new IllegalStateException("所选拣货单没有可发货的明细");
        groupSnapFastenerParts(details).forEach((key, parts) -> {
            if(completeSnapFastenerQuantity(parts) == null){
                throw new IllegalStateException(snapFastenerVariant(key) + "的 A、B、C、D 实拣数量不一致或尚未拣齐，请核对并补齐后生成发货单");
            }
        });
        String shipCode = batchNoService.AccessoriesShipNoBatchNo();
        int ship_id = accessoriesRepository.createShipOrder(first, shipCode);
        int[] inserted = accessoriesRepository.insertShipDetail(orders, ship_id);
        if(inserted.length != orders.size() || Arrays.stream(inserted).anyMatch(count -> count == 0)){
            throw new IllegalStateException("发货单明细生成失败，请重试");
        }
        return true;
    }

    /** 只有四个部件均已拣货且实拣件数一致时才能作为整套发货。 */
    private BigDecimal completeSnapFastenerQuantity(Map<String, List<Accessories>> parts){
        if(parts.size() != SNAP_FASTENER_PARTS.size()) return null;
        BigDecimal sets = null;
        for(List<Accessories> rows : parts.values()){
            if(rows.stream().anyMatch(row -> !Integer.valueOf(1).equals(row.getComplete()) || row.getRealNumber() == null)) return null;
            BigDecimal actual = rows.stream().map(Accessories::getRealNumber).reduce(BigDecimal.ZERO, BigDecimal::add);
            if(actual.signum() <= 0 || actual.stripTrailingZeros().scale() > 0 || (sets != null && actual.compareTo(sets) != 0)) return null;
            sets = actual;
        }
        return sets;
    }

    private boolean isCancelledKitPickingRow(Accessories row){
        return !snapFastenerPart(row).isEmpty() && Integer.valueOf(1).equals(row.getComplete())
                && row.getStockNumber() != null && row.getStockNumber().signum() == 0
                && row.getRealNumber() != null && row.getRealNumber().signum() == 0;
    }
    public Map<String,Object> getDeliveryOrderList(OriginOrder originOrder){
        int pageNum = originOrder.getPageNum() == null || originOrder.getPageNum() < 1
                ? 1 : originOrder.getPageNum();
        int pageSize = originOrder.getPageSize() == null || originOrder.getPageSize() < 1
                ? 20 : Math.min(originOrder.getPageSize(), 100);
        originOrder.setPageNum(pageNum);
        originOrder.setPageSize(pageSize);
        int offset = (pageNum - 1) * pageSize;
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
        List<Accessories> refs = accessoriesRepository.selectSourceAndOutIdInShip(originOrder);
        if(refs.isEmpty()){
            throw new RuntimeException("未找到发货单对应的生产单和出库单");
        }
        Integer sourceNoId = refs.get(0).getFatherId();
        if(accessoriesRepository.delivery(originOrder) <= 0){
            throw new RuntimeException("发货单不存在、尚未集货或已经发货，请刷新后重试");
        }
        int status = refreshOrderStatus(sourceNoId, refs.get(0).getMainId());
        if(status == FlOrderStatusCalculator.PARTIALLY_SHIPPED){
            accessoriesRepository.recordSourcePartialShippingTimeFromShipOrder(sourceNoId, originOrder.getShipCode());
        }else if(status == FlOrderStatusCalculator.COMPLETED){
            accessoriesRepository.recordSourceCompleteShippingTimeFromShipOrder(sourceNoId, originOrder.getShipCode());
        }
        // 货已发出 → 进入「待中台出库」，等文员在 OMS 完成库存发货后回本系统确认
        accessoriesRepository.markOmsOutPending(sourceNoId);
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
     *   4. 将原出库明细改为实际拣货量，并新增缺额出库明细
     *   5. 新增报缺记录
     */
    @Transactional
    public List<ReturnItem> submitShortage(Accessories accessories){
        lockPickingWork(accessories.getMainId());
        Accessories detail = lockUnpickedDetail(accessories);
        boolean kitPart = !snapFastenerPart(detail).isEmpty();
        BigDecimal originalStockNumber = detail.getStockNumber();
        accessories.setStockNumber(originalStockNumber);
        // 实际下架数量
        BigDecimal realNumber = accessories.getRealNumber();
        if(realNumber == null || realNumber.signum() < 0) throw new IllegalArgumentException("实际下架数量不能小于 0");
        // 差值 = 拣货需求数 - 实际下架
        BigDecimal shortageQty = originalStockNumber.subtract(realNumber);

        if(shortageQty.compareTo(BigDecimal.ZERO) <= 0){
            throw new RuntimeException("实际下架数量不小于原需求数，无需短拣");
        }

        if(kitPart){
            reducePickingKit(accessories);
            recordPickingShortage(accessories, originalStockNumber, realNumber, shortageQty);
            return snapFastenerPickingRepository.pendingReturns(accessories.getMainId(), false);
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
            // 将当前库位对应的已分配出库明细改为实际下架量。
            // stockNumber 是当前拣货明细的原需求量；totalDemandNumber 还包含
            // 既有的未分配明细，不能用于定位当前已分配明细。
            accessoriesRepository.updateOriginalOutStorageDetailForShortage(
                    out_id,
                    accessories.getFlCode(),
                    originalStockNumber,
                    realNumber
            );
            // 只新增本次短拣仍未分配的差额，避免把已有未分配数量重复写入。
            accessoriesRepository.addOutDetailForShortage(
                    out_id,
                    accessories.getFlCode(),
                    remainingShortage
            );
        }

        // 5. 获取库位 id（用于写流水）
        recordPickingShortage(accessories, originalStockNumber, realNumber, shortageQty);
        return Collections.emptyList();
    }

    private void recordPickingShortage(Accessories accessories, BigDecimal originalStockNumber,
                                      BigDecimal realNumber, BigDecimal shortageQty){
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
        accessoriesRepository.updatePickingOrderStatus(accessories, 3, 2);
        refreshOrderStatusByPickingOrder(accessories.getMainId());
    }

    private void reducePickingKit(Accessories report){
        int pickingId = report.getMainId();
        int outId = accessoriesRepository.getOutOrderId(report);
        snapFastenerPickingRepository.lockOutbound(outId);
        List<PickingRow> rows = snapFastenerPickingRepository.lockPickingRows(pickingId);
        PickingRow reported = rows.stream().filter(row -> row.getId().equals(report.getId())).findFirst()
                .orElseThrow(() -> new IllegalStateException("找不到报缺的四件套部件"));
        Map<String, List<PickingRow>> parts = rows.stream()
                .filter(row -> !snapFastenerPart(row).isEmpty() && Objects.equals(row.getFlColor(), reported.getFlColor())
                        && Objects.equals(row.getFlType(), reported.getFlType()))
                .collect(Collectors.groupingBy(this::snapFastenerPart, LinkedHashMap::new, Collectors.toList()));
        if(parts.size() != SNAP_FASTENER_PARTS.size()) throw new IllegalStateException("原拣货单缺少四件套部件，请先核对拣货明细");

        BigDecimal sets = parts.values().stream().map(partRows -> partRows.stream()
                .map(row -> kitPickingCapacity(row, report)).reduce(BigDecimal.ZERO, BigDecimal::add))
                .min(BigDecimal::compareTo).orElse(BigDecimal.ZERO).setScale(0, RoundingMode.DOWN);

        Map<Integer, BigDecimal> retained = new HashMap<>();
        for(List<PickingRow> partRows : parts.values()){
            // 优先保留已拣到的货，再保留仍有库位占用的待拣货。
            partRows.sort(Comparator.comparing(row -> !kitRowPicked(row, report)));
            BigDecimal remaining = sets;
            for(PickingRow row : partRows){
                BigDecimal keep = remaining.min(kitPickingCapacity(row, report));
                retained.put(row.getId(), keep);
                remaining = remaining.subtract(keep);
            }
        }

        Map<String, List<PickingRow>> byCode = parts.values().stream().flatMap(Collection::stream)
                .collect(Collectors.groupingBy(Accessories::getFlCode, TreeMap::new, Collectors.toList()));
        byCode.forEach((code, codeRows) -> restoreKitOutboundDemand(outId, code, codeRows, retained));

        for(List<PickingRow> partRows : parts.values()){
            for(PickingRow row : partRows){
                BigDecimal keep = retained.get(row.getId());
                if(row.getId().equals(report.getId())){
                    accessoriesRepository.updatePickingDetailForShortage(row.getId(), keep, report.getImageUrl());
                    addKitReturn(pickingId, row, report.getRealNumber().subtract(keep));
                }else if(kitRowPicked(row, report)){
                    BigDecimal excess = quantityOrZero(row.getRealNumber()).subtract(keep);
                    if(excess.signum() > 0 || row.getStockNumber().compareTo(keep) != 0){
                        snapFastenerPickingRepository.resizePickingRow(row.getId(), keep, keep, true);
                        addKitReturn(pickingId, row, excess);
                    }
                }else if(row.getStockNumber().compareTo(keep) > 0){
                    if(row.getStorageCode() != null){
                        snapFastenerPickingRepository.releaseReservation(row.getFlCode(), row.getStorageCode(), row.getStockNumber().subtract(keep));
                    }
                    boolean noLongerNeeded = keep.signum() == 0;
                    snapFastenerPickingRepository.resizePickingRow(row.getId(), keep, noLongerNeeded ? BigDecimal.ZERO : null, noLongerNeeded);
                }
            }
        }
    }

    private boolean kitRowPicked(PickingRow row, Accessories report){
        return row.getId().equals(report.getId()) || Integer.valueOf(1).equals(row.getComplete());
    }

    private BigDecimal kitPickingCapacity(PickingRow row, Accessories report){
        if(row.getId().equals(report.getId())) return row.getStockNumber().min(report.getRealNumber());
        if(kitRowPicked(row, report)) return row.getStockNumber().min(quantityOrZero(row.getRealNumber()));
        return row.getStorageCode() == null ? BigDecimal.ZERO : row.getStockNumber();
    }

    private void addKitReturn(int pickingId, PickingRow row, BigDecimal excess){
        if(excess.signum() <= 0) return;
        if(row.getStorageCode() == null) throw new IllegalStateException("已拣部件 " + row.getFlCode() + " 缺少原库位，无法生成归还清单");
        snapFastenerPickingRepository.addReturn(pickingId, row, excess);
    }

    private void restoreKitOutboundDemand(int outId, String code, List<PickingRow> rows, Map<Integer, BigDecimal> retained){
        BigDecimal totalReduction = BigDecimal.ZERO;
        BigDecimal legacyPlan = BigDecimal.ZERO;
        BigDecimal legacyReduction = BigDecimal.ZERO;
        Map<Integer, BigDecimal> linkedReductions = new TreeMap<>();
        for(PickingRow row : rows){
            BigDecimal reduction = row.getStockNumber().subtract(retained.get(row.getId()));
            totalReduction = totalReduction.add(reduction);
            if(row.outboundDetailId == null){
                legacyPlan = legacyPlan.add(row.getStockNumber());
                legacyReduction = legacyReduction.add(reduction);
            }else if(reduction.signum() > 0){
                linkedReductions.merge(row.outboundDetailId, reduction, BigDecimal::add);
            }
        }
        if(totalReduction.signum() == 0) return;

        if(legacyReduction.signum() > 0){
            List<Accessories> candidates = snapFastenerPickingRepository.lockLegacyOutboundRows(outId, code);
            BigDecimal candidateQuantity = candidates.stream().map(Accessories::getStockNumber).reduce(BigDecimal.ZERO, BigDecimal::add);
            if(candidateQuantity.compareTo(legacyPlan) != 0){
                throw new IllegalStateException("旧拣货单的辅料 " + code + " 无法确认对应的出库明细，请先核对已分配数量");
            }
            BigDecimal remaining = legacyReduction;
            for(Accessories candidate : candidates){
                if(remaining.signum() == 0) break;
                BigDecimal deduction = remaining.min(candidate.getStockNumber());
                snapFastenerPickingRepository.reduceAssignedOutbound(outId, candidate.getId(), code, deduction);
                remaining = remaining.subtract(deduction);
            }
        }
        linkedReductions.forEach((id, quantity) -> snapFastenerPickingRepository.reduceAssignedOutbound(outId, id, code, quantity));
        snapFastenerPickingRepository.addPendingOutbound(outId, code, totalReduction);
    }

    @Transactional
    public String updateShortageSolution(String sourceNo, String solution){
        String normalizedSourceNo = sourceNo == null ? "" : sourceNo.trim();
        String normalizedSolution = solution == null ? "" : solution.trim();
        if(normalizedSourceNo.isEmpty()){
            throw new IllegalArgumentException("生产单号不能为空");
        }
        if(normalizedSolution.isEmpty()){
            throw new IllegalArgumentException("处理方案不能为空");
        }
        if(normalizedSolution.length() > 200){
            throw new IllegalArgumentException("处理方案不能超过200个字符");
        }

        List<Integer> sourceIds = accessoriesRepository.findShortageSourceOrderIds(normalizedSourceNo);
        if(sourceIds.isEmpty()){
            throw new IllegalArgumentException("未找到该生产单的缺料记录");
        }
        if(sourceIds.size() != 1){
            throw new IllegalStateException("该生产单号匹配到多条缺料记录，请人工核对后处理");
        }

        String unexpectedSituation = "缺料（处理方案：" + normalizedSolution + "）";
        if(accessoriesRepository.updateSourceShortageSolution(sourceIds.get(0), unexpectedSituation) != 1){
            throw new RuntimeException("生产单特殊情况更新失败");
        }
        return unexpectedSituation;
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

    @Transactional
    public int batchAddStorage(List<Storage> rows, String operator) {
        if (rows == null || rows.isEmpty() || rows.size() > 500) {
            throw new IllegalArgumentException("每次请导入1至500条库位");
        }
        if (isBlank(operator)) throw new IllegalArgumentException("未获取到登录人员姓名，请重新登录");
        Set<String> codes = new HashSet<>();
        for (int index = 0; index < rows.size(); index++) {
            Storage row = rows.get(index);
            if (row == null) throw new IllegalArgumentException("第" + (index + 1) + "条库位数据为空");
            String[] values = {row.getStorageCode(), row.getStorageType(), row.getBelongType(), row.getPosition()};
            String[] labels = {"库位编码", "库位类型", "归属类别", "所在区域"};
            for (int col = 0; col < values.length; col++) {
                if (isBlank(values[col]) || values[col].trim().length() > 255) {
                    throw new IllegalArgumentException("第" + (index + 1) + "条的" + labels[col] + "不能为空且最多255字符");
                }
            }
            row.setStorageCode(values[0].trim());
            row.setStorageType(values[1].trim());
            row.setBelongType(values[2].trim());
            row.setPosition(values[3].trim());
            if (!codes.add(row.getStorageCode().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("第" + (index + 1) + "条库位编码重复：" + row.getStorageCode());
            }
        }
        List<Storage> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.comparing(Storage::getStorageCode, String.CASE_INSENSITIVE_ORDER));
        String time = fabricFlowTime();
        for (Storage row : sorted) {
            if (accessoriesRepository.lockStorageCodeExists(row.getStorageCode())) {
                throw new IllegalArgumentException("库位编码已存在（含禁用库位）：" + row.getStorageCode() + "，整批未新增");
            }
            row.setCreateOperator(operator.trim());
            row.setCreateTime(time);
            if (!accessoriesRepository.addStorage(row)) throw new IllegalStateException("库位 " + row.getStorageCode() + " 新增失败，整批已回滚");
        }
        return sorted.size();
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
        snapFastenerPickingRepository.lockWorkingOrder(originOrder.getId());
        requireNoKitReturns(originOrder.getId());
        accessoriesRepository.deletePickingOrder(originOrder);//禁用拣货单
        List<Accessories> detailList = accessoriesRepository.getPickingOrderDetailList(originOrder);
        accessoriesRepository.updateOutOrderDetail(originOrder,detailList);//回退来源单详细是否生成拣货单状态
        boolean released = accessoriesRepository.shelvingPickingOrderDetail(detailList);//释放占用库存
        refreshOrderStatusByPickingOrder(originOrder.getId());
        return released;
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
        List<Accessories> pickingDetailList = accessoriesRepository.getPickingDetails(new LinkedHashSet<>(pick_ids));
        String sourceNo = accessoriesRepository.getSourceOrderInShip(accessories);
        Map<String,Object> map = new HashMap<>();
        map.put("sourceNo",sourceNo);
        map.put("pickingDetailList", mergeShippedSnapFastenerKits(pickingDetailList));
        return map;

    }

    private List<Accessories> mergeShippedSnapFastenerKits(List<Accessories> details){
        List<Accessories> items = details.stream().filter(row -> !isCancelledKitPickingRow(row)).collect(Collectors.toList());
        groupSnapFastenerParts(items).forEach((key, parts) -> {
            BigDecimal actual = completeSnapFastenerQuantity(parts);
            if(actual == null) return; // 历史发货单如有未成套记录，仍展示原部件和实发数。
            List<Accessories> rows = parts.values().stream().flatMap(Collection::stream).collect(Collectors.toList());
            Accessories kit = new Accessories();
            kit.setFlName(SNAP_FASTENER_KIT_NAME);
            kit.setFlColor(key.get(0));
            kit.setFlType(key.get(1));
            kit.setFlCode(accessoriesRepository.getFlCode(kit));
            kit.setFlUnit("套");
            kit.setStockNumber(parts.values().stream()
                    .map(partRows -> partRows.stream().map(row -> quantityOrZero(row.getStockNumber())).reduce(BigDecimal.ZERO, BigDecimal::add))
                    .min(BigDecimal::compareTo).orElse(actual));
            kit.setRealNumber(actual);
            kit.setRemark(rows.get(0).getRemark());
            kit.setStorageCode(rows.stream().map(Accessories::getStorageCode).filter(Objects::nonNull).distinct().collect(Collectors.joining("\n")));
            kit.setImageUrl(rows.stream().map(Accessories::getImageUrl).filter(url -> url != null && !url.isEmpty())
                    .distinct().collect(Collectors.joining(";")));
            int position = items.indexOf(rows.get(0));
            items.removeAll(rows);
            items.add(position, kit);
        });
        return items;
    }

    public boolean validateSourceOrder(Accessories accessories){
        if (accessories == null || accessories.getId() == null || accessories.getId() <= 0) {
            throw new IllegalArgumentException("来源单明细id不能为空");
        }
        String flCode = resolveSourceAccessoryCode(accessories);
        accessories.setFlCode(flCode);
        return accessoriesRepository.updateOriginDetail(accessories, flCode) > 0;
    }

    /** 候选接口：先让前端判断唯一/多供应商，再选择显式编码提交。 */
    public AccessorySupplierMatchResult getSourceOrderMatchCandidates(AccessorySupplierMatchRequest request){
        requireSupplierMatchRequest(request);
        List<AccessorySupplierCandidate> candidates = accessoriesRepository.findActiveAccessorySupplierCandidates(
                request.getFlName().trim(), request.getFlColor().trim(), request.getFlType().trim(), false);
        if(candidates.isEmpty()){
            return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.NONE, candidates, "未找到启用中的匹配辅料");
        }
        if(candidates.size() == 1){
            return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.UNIQUE, candidates, "匹配到唯一辅料档案");
        }
        return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.MULTIPLE, candidates,
                "匹配到多个供应商档案，请指定辅料编码");
    }

    /** 批量候选匹配：逐行返回 NONE/UNIQUE/MULTIPLE；资料不完整的行返回未匹配，不阻断整批预览。 */
    public List<AccessorySupplierMatchResult> getSourceOrderMatchCandidates(
            List<AccessorySupplierMatchItem> items) {
        if(items == null || items.isEmpty()){
            throw new IllegalArgumentException("请提供需要匹配的辅料清单");
        }
        return items.stream().map(item -> {
            try {
                requireComponent(item == null ? null : item.getFlName(), "辅料名称");
                requireComponent(item == null ? null : item.getFlColor(), "辅料颜色");
                requireComponent(item == null ? null : item.getFlType(), "辅料规格");
                List<AccessorySupplierCandidate> candidates = accessoriesRepository
                        .findActiveAccessorySupplierCandidates(
                                item.getFlName().trim(), item.getFlColor().trim(), item.getFlType().trim(), false);
                if(candidates.isEmpty()){
                    return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.NONE, candidates,
                            "未找到启用中的匹配辅料");
                }
                if(candidates.size() == 1){
                    return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.UNIQUE, candidates,
                            "匹配到唯一辅料档案");
                }
                return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.MULTIPLE, candidates,
                        "匹配到多个供应商档案，请指定辅料编码");
            } catch (IllegalArgumentException e) {
                return AccessorySupplierMatchResult.of(AccessorySupplierMatchResult.NONE,
                        Collections.emptyList(), e.getMessage());
            }
        }).collect(Collectors.toList());
    }

    /** 来源单匹配：显式编码必须完全匹配；无编码时只允许唯一候选，绝不取第一条。 */
    private String resolveSourceAccessoryCode(Accessories accessories){
        requireAccessoryComponents(accessories, "来源单辅料");
        normalizeAccessoryComponents(accessories);
        String name = accessories.getFlName().trim();
        String color = accessories.getFlColor().trim();
        String type = accessories.getFlType().trim();
        List<AccessorySupplierCandidate> candidates = accessoriesRepository.findActiveAccessorySupplierCandidates(
                name, color, type, true);
        String explicitCode = isBlank(accessories.getFlCode()) ? null : accessories.getFlCode().trim();
        if(explicitCode != null){
            boolean exists = candidates.stream().anyMatch(row -> explicitCode.equals(row.getFlCode()));
            if(!exists){
                throw new IllegalArgumentException("辅料编码[" + explicitCode + "]不存在、已停用或与名称/颜色/规格不匹配");
            }
            return explicitCode;
        }
        if(candidates.isEmpty()){
            throw new IllegalArgumentException("辅料[" + name + color + type + "]未匹配到启用档案");
        }
        if(candidates.size() > 1){
            throw new IllegalArgumentException("辅料[" + name + color + type + "]匹配到多个供应商档案，请指定辅料编码");
        }
        return candidates.get(0).getFlCode();
    }

    private void requireSupplierMatchRequest(AccessorySupplierMatchRequest request){
        if(request == null) throw new IllegalArgumentException("请输入辅料名称、颜色和规格");
        requireComponent(request.getFlName(), "辅料名称");
        requireComponent(request.getFlColor(), "辅料颜色");
        requireComponent(request.getFlType(), "辅料规格");
    }

    private String requireAccessorySupplier(Accessories accessories){
        if(accessories == null) throw new IllegalArgumentException("辅料资料不能为空");
        return requireComponent(accessories.getSupplier(), "供应商");
    }

    private void requireAccessoryComponents(Accessories accessories, String action){
        requireComponent(accessories.getFlName(), "辅料名称");
        requireComponent(accessories.getFlColor(), "辅料颜色");
        requireComponent(accessories.getFlType(), "辅料规格");
    }

    private String requireComponent(String value, String label){
        if(isBlank(value)) throw new IllegalArgumentException(label + "不能为空");
        return value.trim();
    }

    private void normalizeAccessoryComponents(Accessories accessories){
        accessories.setFlName(accessories.getFlName().trim());
        accessories.setFlColor(accessories.getFlColor().trim());
        accessories.setFlType(accessories.getFlType().trim());
    }

    private boolean sameSupplier(String left, String right){
        return Objects.equals(left == null ? null : left.trim(), right == null ? null : right.trim());
    }

    private boolean hasSameSupplier(List<AccessorySupplierCandidate> candidates, String supplier){
        return candidates.stream().anyMatch(row -> sameSupplier(row.getSupplier(), supplier));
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

    public void addStocktakeMaterial(String fullName, String operator) {
        if (isBlank(fullName)) {
            throw new IllegalArgumentException("请输入辅料全称");
        }
        String name = fullName.trim();
        if (name.length() > 255) {
            throw new IllegalArgumentException("辅料全称不能超过255个字符");
        }
        if (accessoriesRepository.insertStocktakeMaterial(name, operator) != 1) {
            throw new IllegalStateException("可盘点物料记录写入失败");
        }
    }

    @Transactional
    public int cancelStockTakeAssignment(List<Integer> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 500
                || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("请选择1至500个有效辅料盘点任务");
        }
        SortedSet<Integer> uniqueIds = new TreeSet<>(ids);
        for (Integer id : uniqueIds) {
            List<Accessories> tasks = accessoriesRepository.lockStocktakeTask(id);
            if (tasks.size() != 1 || !Integer.valueOf(1).equals(tasks.get(0).getComplete())) {
                throw new IllegalArgumentException("任务 " + id + " 已变更或不是盘点中状态，整批未取消，请刷新重选");
            }
        }
        for (Integer id : uniqueIds) {
            if (accessoriesRepository.cancelStocktakeAssignment(id) != 1) {
                throw new IllegalStateException("取消派单失败，整批已回滚，请刷新重试");
            }
        }
        return uniqueIds.size();
    }

    private void requireActiveStocktakeTask(Accessories accessories) {
        if (accessories == null || accessories.getId() == null || accessories.getId() <= 0) {
            throw new IllegalArgumentException("缺少盘点任务编号，请刷新页面后重试");
        }
        // 与取消派单共用任务行锁，防止校验后被取消再写入库存。
        List<Accessories> tasks = accessoriesRepository.lockStocktakeTask(accessories.getId());
        if (tasks.size() != 1 || !Integer.valueOf(1).equals(tasks.get(0).getComplete())) {
            throw new IllegalStateException("任务已取消派单、已完成或已停用，请返回任务列表刷新");
        }
    }

    public boolean assignStockTake(List<Accessories> accessories){
        return accessoriesRepository.assignStockTake(accessories).length > 0;
    }

    public List<Accessories> searchCheckByUserId(Accessories accessories){
        return accessoriesRepository.searchCheckByUserId(accessories);
    }
    @Transactional
    public boolean submitCheck(Accessories accessories){
        requireActiveStocktakeTask(accessories);
        int updated = accessoriesRepository.submitCheck(accessories);
        if(updated != 1){
            throw new IllegalStateException("盘点提交失败：未找到对应的辅料库存记录");
        }
        int inserted = accessoriesRepository.insertAccessoriesFlowStockTake(accessories);
        if(inserted != 1){
            throw new IllegalStateException("盘点提交失败：库存流水写入失败");
        }
        return true;
    }
    @Transactional
    public boolean completeCheckTask(Accessories accessories){
        requireActiveStocktakeTask(accessories);
        if (accessoriesRepository.completeCheckTask(accessories) != 1) {
            throw new IllegalStateException("任务状态已变更，请返回任务列表刷新");
        }
        feiShuPushService.sendToBitable(accessories.getFlAllName(),accessories.getRealNumber(),accessories.getRemark());
        return true;
    }

    public boolean updateUserStatus(Accessories accessorise){
        return accessoriesRepository.updateUserStatus(accessorise) > 0;
    }

    @Transactional
    public boolean goOffline(List<Accessories> accessories){
        List<Accessories> orderRefs = accessoriesRepository.selectSourceAndOutIdsByDetailIds(accessories);
        boolean updated = accessoriesRepository.goOffline(accessories) > 0;
        if(updated){
            refreshOrderStatuses(orderRefs);
        }
        return updated;
    }

    public Map<String, Object> getStockTakePositionList(Accessories accessories){
        int offset = (accessories.getPageNum() - 1) * accessories.getPageSize();
        return accessoriesRepository.getStockTakePositionList(accessories,offset);
    }

    @Transactional
    public int cancelStockTakePositionAssignment(List<Integer> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > 500
                || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("请选择1至500个有效库位盘点任务");
        }
        SortedSet<Integer> uniqueIds = new TreeSet<>(ids);
        for (Integer id : uniqueIds) {
            List<Accessories> tasks = accessoriesRepository.lockStocktakePositionTask(id);
            if (tasks.size() != 1 || !Integer.valueOf(1).equals(tasks.get(0).getComplete())) {
                throw new IllegalArgumentException("任务 " + id + " 已变更或不是盘点中状态，整批未取消，请刷新重选");
            }
        }
        for (Integer id : uniqueIds) {
            if (accessoriesRepository.cancelStocktakePositionAssignment(id) != 1) {
                throw new IllegalStateException("取消派单失败，整批已回滚，请刷新重试");
            }
        }
        return uniqueIds.size();
    }

    @Transactional
    public boolean assignStockTakePosition(List<Accessories> accessories){
        return accessoriesRepository.assignStockTakePosition(accessories);
    }

    public List<Accessories> searchStocktakePosition(Accessories accessories){
        return accessoriesRepository.searchStocktakePosition(accessories);
    }

    public List<Map<String, Object>> findStocktakePositionAccessories(List<String> codes) {
        Set<String> requested = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String code : codes) {
            if (!isBlank(code)) requested.add(code.trim());
        }
        return accessoriesRepository.findActiveAccessories(requested);
    }

    @Transactional
    public boolean submitStocktakePosition(List<Accessories> accessories){
        if(accessories == null || accessories.isEmpty()){
            throw new IllegalArgumentException("盘点数据不能为空");
        }
        for(Accessories item : accessories){
            if(item == null || !STOCKTAKE_POSITION_UNITS.contains(item.getFlUnit())){
                String flCode = item == null ? "" : item.getFlCode();
                throw new IllegalArgumentException("辅料[" + flCode + "]单位无效，仅支持：个、米、码、斤、条、对、套、公斤");
            }
        }
        Accessories first = accessories.get(0);
        if (first.getId() == null || isBlank(first.getStorageCode()) || accessories.stream().anyMatch(item ->
                !first.getId().equals(item.getId()) || !first.getStorageCode().equals(item.getStorageCode()))) {
            throw new IllegalArgumentException("盘点数据必须属于同一个库位任务");
        }
        boolean emptyLocation = accessories.size() == 1 && "".equals(first.getFlCode());
        if (!emptyLocation) {
            List<String> codes = new ArrayList<>();
            for (Accessories item : accessories) {
                if (isBlank(item.getFlCode())) throw new IllegalArgumentException("辅料编码不能为空");
                codes.add(item.getFlCode().trim());
            }
            accessoriesRepository.requireActiveAccessories(codes);
        }
        if (accessoriesRepository.updateStockTakingStuatus(accessories) != 1) {
            throw new IllegalStateException("任务已取消派单或已完成，请返回任务列表刷新");
        }
        if (!accessoriesRepository.submitStocktakePosition(accessories)) {
            throw new IllegalStateException("盘点明细保存失败，本次提交已回滚");
        }
        return true;
    }

    public boolean batchDeleteStockTakePosition(List<Accessories> accessories){
        return accessoriesRepository.batchDeleteStockTakePosition(accessories);
    }

    public Map<String, Object> getOperationDashboard(){
        return accessoriesRepository.getOperationDashboard();
    }

    @Transactional
    public Map<String, Object> markOperationOrderShipped(Integer sourceNoId){
        if(sourceNoId == null){
            throw new IllegalArgumentException("生产单id不能为空");
        }
        if(!accessoriesRepository.lockActiveSourceOrderForShipping(sourceNoId)){
            throw new IllegalArgumentException("生产单不存在、已隐藏或已经发货");
        }
        if(snapFastenerPickingRepository.hasPendingReturnsForSource(sourceNoId)){
            throw new IllegalStateException("该生产单还有四件套部件未确认归还，暂不能发货");
        }

        int offlineDetailCount = accessoriesRepository.markPendingOutboundDetailsOffline(sourceNoId);
        int pickingOrderCount = accessoriesRepository.completePickingOrdersForShipping(sourceNoId);
        int shipOrderCount = accessoriesRepository.completeShipOrdersForShipping(sourceNoId);
        int outboundOrderCount = accessoriesRepository.completeOutboundOrdersForShipping(sourceNoId);
        int sourceOrderCount = accessoriesRepository.completeSourceOrderForShipping(sourceNoId);
        if(sourceOrderCount != 1){
            throw new RuntimeException("生产单发货状态更新失败");
        }
        // 发货完成 → 进入「待中台出库」：文员需到 OMS 完成库存发货后，回本系统确认
        accessoriesRepository.markOmsOutPending(sourceNoId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("offlineDetailCount", offlineDetailCount);
        result.put("pickingOrderCount", pickingOrderCount);
        result.put("shipOrderCount", shipOrderCount);
        result.put("outboundOrderCount", outboundOrderCount);
        result.put("sourceOrderCount", sourceOrderCount);
        return result;
    }

    @Transactional
    public Map<String, Object> markOperationOrderPartiallyShipped(Integer sourceNoId){
        if(sourceNoId == null){
            throw new IllegalArgumentException("生产单id不能为空");
        }
        if(!accessoriesRepository.lockPartiallyPickedSourceOrderForShipping(sourceNoId)){
            throw new IllegalArgumentException("只有部分配货完成且其全部拣货单均已完成的生产单才能执行部分发货");
        }
        if(snapFastenerPickingRepository.hasPendingReturnsForSource(sourceNoId)){
            throw new IllegalStateException("该生产单还有四件套部件未确认归还，暂不能发货");
        }

        int completedPickingOrderCount = accessoriesRepository.countCompletedPickingOrders(sourceNoId);
        if(accessoriesRepository.markSourceOrderPartiallyShipped(sourceNoId) != 1){
            throw new RuntimeException("生产单部分发货状态更新失败");
        }
        // 本批货已发出 → 进入「待中台出库」，等文员在 OMS 完成库存发货后回本系统确认
        accessoriesRepository.markOmsOutPending(sourceNoId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("completedPickingOrderCount", completedPickingOrderCount);
        return result;
    }

    /**
     * 文员在 OMS 完成库存发货后，回本系统确认「已中台出库」（关闭该待办）。
     * 顺序：本系统标记发货（部分/完全发货或 PDA 发货）→ 去 OMS 做库存发货 → 回本系统确认。
     * 状态：0 未发货 / 1 待中台出库 / 2 已中台出库。
     */
    @Transactional
    public Map<String, Object> confirmOmsOutbound(Integer sourceNoId, String operator){
        if(sourceNoId == null){
            throw new IllegalArgumentException("生产单id不能为空");
        }
        Integer complete = accessoriesRepository.getSourceOrderComplete(sourceNoId);
        if(complete == null){
            throw new IllegalArgumentException("生产单不存在");
        }
        int omsStatus = accessoriesRepository.getOmsOutStatus(sourceNoId);
        if(omsStatus == 0){
            throw new IllegalStateException("该生产单还没有发货，不需要确认中台出库");
        }
        if(omsStatus == 2){
            throw new IllegalStateException("该生产单已确认过中台出库");
        }
        if(accessoriesRepository.confirmOmsOutbound(sourceNoId, operator) != 1){
            throw new RuntimeException("确认中台出库失败，请刷新后重试");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sourceNoId", sourceNoId);
        result.put("omsOutStatus", 1);
        result.put("pendingOmsOutbound", accessoriesRepository.countPendingOmsOutbound());
        return result;
    }


    @Transactional
    public boolean syncAccessoryToOutbound(Accessories accessories){
        int outId = accessoriesRepository.getOutOrderIdForOrigin(accessories);
        boolean inserted = accessoriesRepository.syncAccessoryToOutbound(accessories,outId) > 0;
        if(inserted){
            refreshOrderStatus(accessories.getMainId(), outId);
        }
        return inserted;
    }

    @Transactional
    public boolean deleteOutboundItem(Accessories accessories){
        Accessories orderRef = accessoriesRepository.selectSourceAndOutIdByDetailId(accessories.getId());
        boolean deleted = accessoriesRepository.deleteOutboundItem(accessories) > 0;
        if(deleted && orderRef != null){
            refreshOrderStatus(orderRef.getFatherId(), orderRef.getMainId());
        }
        return deleted;
    }

    private void refreshOrderStatusByPickingOrder(Integer pickingOrderId){
        if(pickingOrderId == null){
            throw new IllegalArgumentException("拣货单id不能为空");
        }
        Accessories query = new Accessories();
        query.setMainId(pickingOrderId);
        List<Accessories> refs = accessoriesRepository.selectSourceAndOutId(query);
        if(refs.isEmpty()){
            throw new RuntimeException("未找到拣货单对应的生产单和出库单");
        }
        refreshOrderStatus(refs.get(0).getFatherId(), refs.get(0).getMainId());
    }

    private void refreshOrderStatuses(List<Accessories> refs){
        if(refs == null){
            return;
        }
        Set<String> refreshed = new HashSet<>();
        for(Accessories ref : refs){
            if(ref == null || ref.getFatherId() == null || ref.getMainId() == null){
                continue;
            }
            String key = ref.getFatherId() + ":" + ref.getMainId();
            if(refreshed.add(key)){
                refreshOrderStatus(ref.getFatherId(), ref.getMainId());
            }
        }
    }

    private int refreshOrderStatus(Integer sourceNoId, Integer outStorageId){
        if(sourceNoId == null || outStorageId == null){
            throw new IllegalArgumentException("生产单id和出库单id不能为空");
        }
        Map<String, Object> values = accessoriesRepository.getOrderStatusFacts(outStorageId);
        FlOrderStatusCalculator.Facts facts = new FlOrderStatusCalculator.Facts(
                intValue(values, "positive_detail_count"),
                intValue(values, "pending_detail_count"),
                intValue(values, "active_picking_count"),
                intValue(values, "started_picking_count"),
                intValue(values, "unfinished_picking_count"),
                intValue(values, "completed_picking_count"),
                intValue(values, "shipped_order_count"),
                intValue(values, "manual_partial_shipping_count"),
                intValue(values, "unshipped_picking_count")
        );
        int status = FlOrderStatusCalculator.calculate(facts);
        accessoriesRepository.updateOrderStatus(sourceNoId, outStorageId, status);
        return status;
    }

    private int intValue(Map<String, Object> values, String key){
        Object value = values.get(key);
        if(value == null){
            value = values.get(key.toUpperCase(Locale.ROOT));
        }
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }



}
