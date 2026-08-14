package org.example.task;

import org.example.repository.ExamRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时任务：每天凌晨 00:00:00 把所有证书的「今日是否使用」归零（未使用）。
 */
@Component
public class CertResetTask {

    @Autowired
    private ExamRepository examRepository;

    @Scheduled(cron = "0 0 0 * * ?")
    public void resetCertUsedToday() {
        examRepository.resetCertUsedToday();
    }
}
