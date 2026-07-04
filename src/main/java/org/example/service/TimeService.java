package org.example.service;

import org.example.model.Accessories;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.List;

@Component
public class TimeService {
    @Autowired
    private FeiShuPushService feiShuPushService;
    @Autowired
    private AccessoriesService accessoriesService;

    @Scheduled(cron = "0 30 18 * * ?")
    public void accessoriesNoToZT_1(){
        List<Accessories> accessoriesList = accessoriesService.getNoToZT();
        if(accessoriesList.size() > 0){
            StringBuilder sb = new StringBuilder();
            for (Accessories accessories : accessoriesList) {
                sb.append(accessories.getInStorageCode()).append(" ");
            }
            String context = sb.toString() + "以上订单暂未完成中台入库，请相关负责人及时处理。";
            feiShuPushService.sendFlNoToZT(context);
        }
    }

    @Scheduled(cron = "0 0 21 * * ?")
    public void accessoriesNoToZT_2(){
        List<Accessories> accessoriesList = accessoriesService.getNoToZT();
        if(accessoriesList.size() > 0){
            StringBuilder sb = new StringBuilder();
            for (Accessories accessories : accessoriesList) {
                sb.append(accessories.getInStorageCode()).append(" ");
            }
            String context = sb.toString() + "以上订单暂未完成中台入库，请相关负责人及时处理。";
            feiShuPushService.sendFlNoToZT(context);
        }
    }

}
