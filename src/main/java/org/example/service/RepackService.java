package org.example.service;

import org.example.model.Repack;
import org.example.repository.RepackRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class RepackService {
    @Autowired
    private RepackRepository repackRepository;
    public boolean verify(Repack repack){
        return repackRepository.verify(repack);
    }

    public Map<String,Object> selectRecord(Repack repack){
        int offset = (repack.getPageNum() - 1) * repack.getPageSize();
        return repackRepository.selectRecord(repack,offset);
    }

    public boolean completeVerify(Repack repack){
        return repackRepository.completeVerify(repack);
    }
}
