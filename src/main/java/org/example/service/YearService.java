package org.example.service;

import org.example.model.Orders;
import org.example.repository.YearRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
@Service
public class YearService {
    @Autowired
    private YearRepository yearRepository;
    public boolean hcAddUser(Orders orders){
        int result =  yearRepository.hcAddUser(orders);
        return  result > 0 ;
    };
    public boolean pdAddUser(Orders orders){
        int result =  yearRepository.pdAddUser(orders);
        return  result > 0 ;
    };
    public boolean GoodComplete(Orders orders){
        int result =  yearRepository.GoodComplete(orders);
        return  result > 0 ;
    };
    public boolean BadComplete(Orders orders){
        int result =  yearRepository.BadComplete(orders);
        return  result > 0 ;
    };
    public boolean GoodsComplete(Orders orders){
        int result =  yearRepository.GoodsComplete(orders);
        return  result > 0 ;
    };
    public boolean hc_setUser(Orders orders){
        int result =  yearRepository.hc_setUser(orders);
        return  result > 0 ;
    };
    public List<Orders> hcGetUser(){
        return yearRepository.hcGetUser();
    }
    public List<Orders> pdGetUser(){
        return yearRepository.pdGetUser();
    }
    public List<Orders> getBadUsers(){
        return yearRepository.getBadUsers();
    }
    public boolean resetBig(){
        int result =  yearRepository.resetBig();
        return  result > 0 ;
    };
    public boolean resetBigBad(){
        int result =  yearRepository.resetBigBad();
        return  result > 0 ;
    };
    public boolean delBigUser(){
        int result =  yearRepository.delBigUser();
        return  result > 0 ;
    };
    public boolean HCresetBig(){
        int result =  yearRepository.HCresetBig();
        return  result > 0 ;
    };
    public boolean HCdelBigUser(){
        int result =  yearRepository.HCdelBigUser();
        return  result > 0 ;
    };
    public boolean selectUser(Orders orders){
        int result =  yearRepository.selectUser(orders);
        return  result > 0 ;
    }
    public List<Orders> getProgramList(){
        return yearRepository.getProgramList();
    }
    public boolean voteSet(Orders orders){
        int result =  yearRepository.voteSet(orders);
        return  result > 0 ;
    }
    public List<Orders> getProgramAllnum(){
        return yearRepository.getProgramAllnum();
    }
}
