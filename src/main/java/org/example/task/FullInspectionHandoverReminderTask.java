package org.example.task;

import org.example.repository.FullInspectionHandoverRepository;
import org.example.service.FeiShuPushService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * 定时任务：每天早上 9:00 推送昨日未完成交接的交接单
 */
@Component
public class FullInspectionHandoverReminderTask {

    @Autowired
    private FullInspectionHandoverRepository fullInspectionHandoverRepository;

    @Autowired
    private FeiShuPushService feiShuPushService;

    @Scheduled(cron = "0 0 9 * * ?")
    public void remindStuckHandovers() {
        try {
            String yesterday = LocalDate.now().minusDays(1)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            List<Map<String, Object>> stuckList = fullInspectionHandoverRepository.findStuckHandovers(yesterday);

            if (!stuckList.isEmpty()) {
                feiShuPushService.sendDailyStuckReport(stuckList);
                System.out.println("每日未完成交接单提醒已推送，" + stuckList.size() + " 单");
            } else {
                System.out.println("昨日无未完成交接单");
            }
        } catch (Exception e) {
            System.err.println("每日未完成交接单提醒任务异常: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
