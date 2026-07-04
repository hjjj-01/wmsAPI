package org.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

@Service
public class BatchNoService {
    @Autowired
    private StringRedisTemplate redisTemplate;

    public String generateBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("MMdd"));
        String redisKey = "ordersNo:" + date;

        // 2. 利用 Redis 的原子自增命令
        // 如果 Key 不存在，Redis 会自动创建并从 1 开始
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        // 3. 设置过期时间（可选，保持 24 小时即可，节省空间）
        if (sequence != null && sequence == 1) {
            redisTemplate.expire(redisKey, 24, TimeUnit.HOURS);
        }

        // 4. 格式化为 3 位数字（不足补0）
        return String.format("QC%s%03d", date, sequence);
    }

    public String badBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("MMdd"));
        String redisKey = "badorderNo:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1) {
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("BL%s%04d",date,sequence);
    }

    public String storageBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("MMdd"));
        String redisKey = "storageNo:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("ST%s%04d",date,sequence);
    }

    public String flBoxBatchNo() {
        String redisKey = "flBoxNo";
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        return String.format("P%03d",sequence);
    }
    public String flBatchNo() {
        String redisKey = "flNo";
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        return String.format("%04d",sequence);
    }
    public String fabricBoxBatchNo() {
        String redisKey = "fabricBoxNo";
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        return String.format("PM%03d",sequence);
    }
    public String FabricCodeBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("MMdd"));
        String redisKey = "fabricCode:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("FA%s%04d",date,sequence);
    }
    public String TuningWaveBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("MMdd"));
        String redisKey = "TWCode:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("DB%s%03d",date,sequence);
    }
    public String JhCodeBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String redisKey = "JhCode:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("JH-%s%03d",date,sequence);
    }
    public String PackBoxBatchNo() {
        String redisKey = "packBoxNo";
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        return String.format("A%04d",sequence);
    }
    //辅料出库单
    public String AccessoriesOutBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String redisKey = "ckCode:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("FLCK-%s%03d",date,sequence);
    }
    //辅料拣货单
    public String AccessoriesPackingBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String redisKey = "jhCode:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("FLJH-%s%03d",date,sequence);
    }
    //辅料发货单
    public String AccessoriesShipNoBatchNo() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMMdd"));
        String redisKey = "fhCode:" + date;
        Long sequence = redisTemplate.opsForValue().increment(redisKey);
        if(sequence != null && sequence == 1){
            redisTemplate.expire(redisKey,24,TimeUnit.HOURS);
        }
        return String.format("FH%s%03d",date,sequence);
    }
}
