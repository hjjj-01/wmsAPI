package org.example.task;

import org.example.service.FlDailyShippingNotifyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FlDailyShippingNotifyTask {
    private static final Logger logger = LoggerFactory.getLogger(FlDailyShippingNotifyTask.class);

    private final FlDailyShippingNotifyService notifyService;

    public FlDailyShippingNotifyTask(FlDailyShippingNotifyService notifyService) {
        this.notifyService = notifyService;
    }

    @Scheduled(
            cron = "${feishu.fl-daily-shipping.cron:0 0 9 * * ?}",
            zone = "${feishu.fl-daily-shipping.zone:Asia/Shanghai}")
    public void pushUnfinishedShippingOrders(){
        try {
            int messageCount = notifyService.pushDailyUnfinishedShippingOrders();
            if(messageCount > 0){
                logger.info("辅料未完成发货每日推送完成，共发送 {} 条消息", messageCount);
            }
        }catch (Exception e){
            logger.error("辅料未完成发货每日推送失败", e);
        }
    }
}
