package org.example.service;

import org.example.model.FnSku;
import org.example.model.Lend;
import org.example.repository.FnSkuRepository;
import org.example.repository.LendRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class FnSkuService {
    @Autowired
    private FnSkuRepository fnSkuRepository;

    public List<FnSku> fnChangeSku(FnSku fnSku){
        return fnSkuRepository.fnChangeSku(fnSku);
    }

}
