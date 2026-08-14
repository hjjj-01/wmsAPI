package org.example.service;

import org.example.model.FullInspectionHandover;
import org.example.model.FullInspectionHandoverItem;
import org.example.model.FullInspectionHandoverRegister;
import org.example.repository.FullInspectionHandoverRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class FullInspectionHandoverService {
    @Autowired
    private FullInspectionHandoverRepository fullInspectionHandoverRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private FeiShuPushService feiShuPushService;

    /**
     * 创建交接单（含入库单明细）
     */
    @Transactional
    public Map<String, Object> createHandover(Map<String, Object> params) {
        FullInspectionHandover handover = new FullInspectionHandover();
        handover.setHandoverNo(fullInspectionHandoverRepository.generateHandoverNo());
        handover.setStatus(0);
        handover.setCreateTime((String) params.get("createTime"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) params.get("items");
        handover.setTotalCount(items.size());
        handover.setCompletedCount(0);

        Integer handoverId = fullInspectionHandoverRepository.addHandover(handover);

        for (Map<String, Object> item : items) {
            FullInspectionHandoverItem hi = new FullInspectionHandoverItem();
            hi.setHandoverId(handoverId);
            hi.setHandoverNo(handover.getHandoverNo());
            hi.setStorageNo((String) item.get("storageNo"));
            hi.setPieceCount(item.get("pieceCount") != null ? Integer.parseInt(item.get("pieceCount").toString()) : 0);
            hi.setStyleNo((String) item.get("styleNo"));
            hi.setOtherInfo((String) item.get("otherInfo"));
            hi.setStatus(0);
            hi.setCreateTime(handover.getCreateTime());
            fullInspectionHandoverRepository.addHandoverItem(hi);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("handoverId", handoverId);
        result.put("handoverNo", handover.getHandoverNo());
        return result;
    }

    /**
     * 交接单列表
     */
    public Map<String, Object> listHandover(FullInspectionHandover handover) {
        int offset = (handover.getPageNum() - 1) * handover.getPageSize();
        return fullInspectionHandoverRepository.listHandover(handover, offset);
    }

    /**
     * 交接单详情
     */
    public Map<String, Object> getHandoverDetail(Integer handoverId) {
        return fullInspectionHandoverRepository.getHandoverDetail(handoverId);
    }

    /**
     * 删除交接单
     */
    public boolean deleteHandover(Integer handoverId) {
        return fullInspectionHandoverRepository.deleteHandover(handoverId) > 0;
    }

    /**
     * 更新入库单明细
     */
    public boolean updateHandoverItem(FullInspectionHandoverItem item) {
        return fullInspectionHandoverRepository.updateHandoverItem(item) > 0;
    }

    // ==================== 员工操作 ====================

    /**
     * 扫描交接单
     */
    public Map<String, Object> scanHandover(String handoverNo) {
        return fullInspectionHandoverRepository.getHandoverByNo(handoverNo);
    }

    /**
     * 完成一个入库单（需先有全检前登记）
     */
    @Transactional
    public Map<String, Object> completeItem(Integer itemId, String operator, String time) {
        // 查询该明细对应的交接单ID
        List<Map<String, Object>> itemRows = jdbcTemplate.queryForList(
            "SELECT handover_id FROM full_inspection_handover_item WHERE id=?", itemId);
        if (itemRows.isEmpty()) {
            throw new RuntimeException("入库单不存在");
        }
        Integer handoverId = (Integer) itemRows.get(0).get("handover_id");

        // 校验：必须有全检前登记
        if (!fullInspectionHandoverRepository.hasStageRegister(handoverId, "before_repair")) {
            throw new RuntimeException("该交接单尚未完成【全检前】库位登记，无法进行全检操作");
        }

        int rows = fullInspectionHandoverRepository.completeHandoverItem(itemId, time, operator);
        Map<String, Object> result = new HashMap<>();
        result.put("success", rows > 0);

        fullInspectionHandoverRepository.incrementCompletedCount(handoverId, time);

        int completed = fullInspectionHandoverRepository.getCompletedItemCount(handoverId);
        int total = fullInspectionHandoverRepository.getTotalItemCount(handoverId);

        int newStatus;
        if (completed >= total) {
            newStatus = 2;
        } else if (completed > 0) {
            newStatus = 1;
        } else {
            newStatus = 0;
        }
        fullInspectionHandoverRepository.updateHandoverStatus(handoverId, newStatus, time);

        result.put("handoverId", handoverId);
        result.put("completedCount", completed);
        result.put("totalCount", total);
        result.put("allCompleted", completed >= total);
        return result;
    }

    /**
     * 更新交接单状态为完成
     */
    public boolean completeHandover(String handoverNo, String time) {
        Map<String, Object> handover = fullInspectionHandoverRepository.getHandoverByNo(handoverNo);
        if (handover == null) return false;
        Integer handoverId = (Integer) handover.get("id");
        return fullInspectionHandoverRepository.updateHandoverStatus(handoverId, 2, time) > 0;
    }

    // ==================== 环节登记 ====================

    public boolean addRegister(FullInspectionHandoverRegister register) {
        Map<String, Object> handover = fullInspectionHandoverRepository.getHandoverByNo(register.getHandoverNo());
        if (handover == null) {
            throw new RuntimeException("交接单不存在");
        }
        Integer handoverId = (Integer) handover.get("id");
        register.setHandoverId(handoverId);

        String stage = register.getStage();

        // 全检后登记：必须全检已完成（所有入库单都确认完成）
        if ("after_repair".equals(stage)) {
            if (!fullInspectionHandoverRepository.getStageStatus(handoverId).get("repairCompleted")) {
                throw new RuntimeException("全检作业尚未全部完成，无法进行【全检后】登记");
            }
        }

        // 已取走：必须有全检后登记
        if ("taken_away".equals(stage)) {
            if (!fullInspectionHandoverRepository.hasStageRegister(handoverId, "after_repair")) {
                throw new RuntimeException("尚未完成【全检后】库位登记，无法进行【已取走】操作");
            }
        }

        // 防止重复登记同一环节
        if (fullInspectionHandoverRepository.hasStageRegister(handoverId, stage)) {
            throw new RuntimeException("该环节已登记过，请勿重复提交");
        }

        int rows = fullInspectionHandoverRepository.addRegister(register);

        // 登记成功后推送飞书
        if (rows > 0) {
            try {
                String stageName;
                String stageColor;
                switch (stage) {
                    case "before_repair":
                        stageName = "全检前"; stageColor = "blue"; break;
                    case "after_repair":
                        stageName = "全检后"; stageColor = "wathet"; break;
                    case "taken_away":
                        stageName = "已取走"; stageColor = "green"; break;
                    default:
                        stageName = stage; stageColor = "grey"; break;
                }
                // 查入库单明细
                List<Map<String, Object>> items = jdbcTemplate.queryForList(
                    "SELECT storage_no, piece_count, style_no FROM full_inspection_handover_item WHERE handover_id=? AND deleted=0", handoverId);
                feiShuPushService.sendFullInspectionHandoverNotify(
                    stageName, stageColor,
                    register.getHandoverNo(), register.getLocation(),
                    register.getOperator(), register.getRegisterTime(),
                    items
                );
            } catch (Exception e) {
                System.err.println("全检交接飞书推送异常: " + e.getMessage());
                // 推送失败不影响登记结果
            }
        }

        return rows > 0;
    }

    public List<Map<String, Object>> getRegisters(String handoverNo) {
        Map<String, Object> handover = fullInspectionHandoverRepository.getHandoverByNo(handoverNo);
        if (handover == null) return null;
        return fullInspectionHandoverRepository.getRegistersByHandoverId((Integer) handover.get("id"));
    }

    /**
     * 获取下次交接单号（预生成）
     */
    public String getNextHandoverNo() {
        return fullInspectionHandoverRepository.generateHandoverNo();
    }
}
