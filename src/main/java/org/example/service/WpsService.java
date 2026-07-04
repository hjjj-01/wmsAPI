package org.example.service;

import org.example.model.Wps;
import org.example.repository.WpsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WpsService {
    @Autowired
    private WpsRepository wpsRepository;

    public boolean upload(Wps wps){
        return wpsRepository.upload(wps) > 0 ;
    }

//    public List<Wps> download(Wps wps){
//        return wpsRepository.download(wps) ;
//    }
}
