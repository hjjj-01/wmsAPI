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
 * 证书编码每周一自动刷新（格式 CA-MMDD-XXXX）
 */
@Component
public class CertRefreshTask {

    @Autowired
    private ExamRepository examRepository;

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final Random r = new Random();

    @Scheduled(cron = "0 0 0 * * MON")
    public void refresh() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMdd"));
        List<ExamCertificate> certs = examRepository.listActiveCerts();
        for (ExamCertificate cert : certs) {
            String newCode;
            do {
                StringBuilder sb = new StringBuilder("CA-").append(date).append("-");
                for (int i = 0; i < 4; i++) {
                    sb.append(CHARS.charAt(r.nextInt(CHARS.length())));
                }
                newCode = sb.toString();
            } while (examRepository.getCertByCode(newCode) != null);
            examRepository.refreshCertCode(cert.getId(), newCode);
        }
    }
}
