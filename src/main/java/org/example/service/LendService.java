package org.example.service;

import org.example.model.Lend;
import org.example.repository.LendRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class LendService {
    @Autowired
    private LendRepository lendRepository;

    public boolean borrow(Lend lend){
        return lendRepository.borrow(lend) > 0;
    }
    public boolean outBorrow(Lend lend){
        return lendRepository.outBorrow(lend) > 0;
    }

    public List<Lend> getRecordList(Lend lend){
        return lendRepository.getRecordList(lend);
    }
    public List<Lend> getOutRecordList(Lend lend){
        return lendRepository.getOutRecordList(lend);
    }
    public boolean returnLend(Lend lend){
        return lendRepository.returnLend(lend) > 0;
    }
    public boolean outReturnLend(Lend lend){
        return lendRepository.outReturnLend(lend) > 0;
    }

    public Map<String, Object> adminGetRecordList(Lend lend){
        int offset = (lend.getPageNum()-1) * lend.getPageSize();
        return lendRepository.adminGetRecordList(lend,offset);
    }
    public Map<String, Object> admingetOutRecordList(Lend lend){
        int offset = (lend.getPageNum()-1) * lend.getPageSize();
        return lendRepository.adminGetOutRecordList(lend,offset);
    }
}
