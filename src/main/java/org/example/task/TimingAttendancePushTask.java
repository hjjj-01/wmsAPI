package org.example.task;

import org.example.timing.service.TimingAttendancePushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

// 已停用计时汇报登记提醒任务。保留原实现，荒废项目期间不创建任务 Bean。
// @Component
public class TimingAttendancePushTask {
    private static final Logger LOG = LoggerFactory.getLogger(TimingAttendancePushTask.class);
    private final TimingAttendancePushService service;
    private final boolean dailyEnabled;
    private final boolean overdueEnabled;
    public TimingAttendancePushTask(TimingAttendancePushService service,
            @Value("${timing.attendance-push.daily-enabled:true}") boolean dailyEnabled,
            @Value("${timing.attendance-push.overdue-enabled:true}") boolean overdueEnabled) {
        this.service = service; this.dailyEnabled = dailyEnabled; this.overdueEnabled = overdueEnabled;
    }

    // @Scheduled(cron = "${timing.attendance-push.daily-cron:0 5 21 * * ?}", zone = "Asia/Shanghai")
    public void sendDaily() {
        // 已停用。原调用保留在注释中，后续恢复时取消本行注释。
        // if (dailyEnabled) send("daily");
    }

    // @Scheduled(cron = "${timing.attendance-push.overdue-cron:0 8 21 * * ?}", zone = "Asia/Shanghai")
    public void sendOverdue() {
        // 已停用。原调用保留在注释中，后续恢复时取消本行注释。
        // if (overdueEnabled) send("overdue");
    }

    private void send(String type) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        try {
            Map<String, Object> receipt = service.sendScheduled(type, today);
            LOG.info("计时登记推送 type={} date={} status={} count={}", type, today, receipt.get("status"), receipt.get("count"));
        } catch (RuntimeException e) {
            // Upstream credentials, webhook URLs and employee names must not be written to logs.
            LOG.error("计时登记推送失败 type={} date={} errorType={}", type, today, e.getClass().getSimpleName());
        }
    }
}
