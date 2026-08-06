package org.example.service;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FeiShuService {
    public List<String> change (List<String> baseList,List<String> realList){
        if (baseList == null) {
            return Collections.emptyList();
        }
        // 以 realList 为过滤集合
        Set<String> realSet = new HashSet<>(realList != null ? realList : Collections.emptyList());

        // 保留 baseList 里有、realList 里没有的元素，按 baseList 原顺序返回
        return baseList.stream()
                .filter(item -> !realSet.contains(item))
                .collect(Collectors.toList());
    }
}
