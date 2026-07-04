package org.example.service;

import org.example.model.Baling;
import org.example.repository.BalingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class BalingService {
    @Autowired
    private BalingRepository balingRepository;
    public List<Baling> selectAccessorieslList(Baling baling){
        return balingRepository.selectAccessorieslList(baling);
    }
    public List<Baling> selectDeviceList(Baling baling){
        return balingRepository.selectDeviceList(baling);
    }
    @Transactional
    public boolean addRepairRecord(Baling baling){
        balingRepository.addRepairRecord(baling);
        if(baling.getRepairType().equals("parts")){
            return balingRepository.subAccessories(baling) > 0;
        } else if (baling.getRepairType().equals("unrepairable")) {
            return balingRepository.addAccessories(baling) > 0;
        } else{
            return true;
        }
    }
    public Map<String,Object> selectRepairRecordList(Baling baling){
        int offset = (baling.getPageNum() - 1) * baling.getPageSize();
        return balingRepository.selectRepairRecordList(baling,offset);
    }
    public boolean addAccessoriesStorage(Baling baling){
        return balingRepository.addAccessoriesStorage(baling) > 0;
    }
    public boolean addAccessoriesType(Baling baling){
        return balingRepository.addAccessoriesType(baling) > 0;
    }
    public boolean editDevice(Baling baling){
        return balingRepository.editDevice(baling) > 0;
    }
    public boolean updateRepairRecord(Baling baling){
        if(baling.getRepairRecord().equals(baling.getNewRecord())){
            return balingRepository.updateRepairRecord(baling) > 0 && balingRepository.updateAccessories(baling) > 0;
        }else{
            return balingRepository.updateRepairRecord(baling) > 0 && balingRepository.updateAccessories2(baling) > 0;
        }
    }
    public boolean updateAccessoriesStorage(Baling baling){
        return balingRepository.updateAccessoriesStorage(baling) > 0;
    }
    public boolean batchAddMachine(List<Baling> balingList){
        return balingRepository.batchAddMachine(balingList).length > 0;
    }
}
