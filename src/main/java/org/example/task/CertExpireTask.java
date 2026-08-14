package org.example.task;

import org.example.model.ExamCertificate;
import org.example.repository.ExamRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Random;

/**
 * 证书过期自动处理（每天 7:00 执行）
 * - 超过 3 天未使用 → 停用(status=2)
 * - 超过 7 天未使用 → 注销(status=0)
 */
@Component
public class CertExpireTask {

    @Autowired
    private ExamRepository examRepository;

    @Scheduled(cron = "0 0 7 * * ?")
    public void expire() {
        examRepository.expireCerts();
    }
}
