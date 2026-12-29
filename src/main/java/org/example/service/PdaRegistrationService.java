package org.example.service;

import org.example.repository.AccessoriesRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** PDA 自助注册仅创建普通启用账号，不接收角色或权限参数。 */
@Service
public class PdaRegistrationService {
    @Autowired
    private AccessoriesRepository accessoriesRepository;

    // 锁住工号记录或其间隙，避免并发注册同一工号；包含已停用账号。
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void register(String employeeNo, String name, String password) {
        String account = employeeNo == null ? "" : employeeNo.trim();
        String displayName = name == null ? "" : name.trim();
        if (!account.matches("[A-Za-z0-9_-]{1,50}")) {
            throw new IllegalArgumentException("工号须为1至50位字母、数字、下划线或短横线");
        }
        if (displayName.isEmpty() || displayName.length() > 50 || displayName.matches("(?s).*\\p{Cntrl}.*")) {
            throw new IllegalArgumentException("姓名不能为空，且不能超过50个字符");
        }
        if (password == null || password.trim().isEmpty() || password.length() < 6
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("密码至少6位，最多72个字节（中文等字符会占多个字节）");
        }
        String encrypted = new BCryptPasswordEncoder().encode(password);
        if (accessoriesRepository.existsRegistrationAccountForUpdate(account)) {
            throw new IllegalArgumentException("该工号已注册；如账号已停用，请联系管理员");
        }
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        if (accessoriesRepository.Register(account, encrypted, displayName, now) != 1) {
            throw new IllegalStateException("注册失败，请重试");
        }
    }
}
