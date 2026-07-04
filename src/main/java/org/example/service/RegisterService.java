package org.example.service;

import org.example.model.RegisterSetRecord;
import org.example.repository.RegisterRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RegisterService {
    @Autowired
    private RegisterRepository registerRepository;

    public boolean registerSetRecord(RegisterSetRecord registerSetRecord) {
        return registerRepository.registerSetRecord(registerSetRecord) > 0;
    }

    public Map<String, Object> searchRegisterSetRecordList(RegisterSetRecord registerSetRecord) {
        if (registerSetRecord.getPageNum() == null || registerSetRecord.getPageNum() < 1) {
            registerSetRecord.setPageNum(1);
        }
        if (registerSetRecord.getPageSize() == null || registerSetRecord.getPageSize() < 1) {
            registerSetRecord.setPageSize(10);
        }
        int offset = (registerSetRecord.getPageNum() - 1) * registerSetRecord.getPageSize();
        return registerRepository.searchRegisterSetRecordList(registerSetRecord, offset);
    }
}
