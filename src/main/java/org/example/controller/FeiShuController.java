package org.example.controller;

import org.example.service.FeiShuService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/api/feishu")
public class FeiShuController {

    @Autowired
    private FeiShuService feiShuService;

    private static final Logger logger = LoggerFactory.getLogger(AccessoriesController.class);

    private static class Feishu{
        private List<String> baseList;
        private List<String> realList;

        public List<String> getBaseList() {
            return baseList;
        }

        public void setBaseList(List<String> baseList) {
            this.baseList = baseList;
        }

        public List<String> getRealList() {
            return realList;
        }

        public void setRealList(List<String> realList) {
            this.realList = realList;
        }

        @Override
        public String toString() {
            return "Feishu{" +
                    "baseList=" + baseList +
                    ", realList=" + realList +
                    '}';
        }
    }

    @GetMapping("/change")
    /**
     * GET /api/feishu/change：接收并记录飞书变更请求参数。
     */
    public ResponseEntity<?> changeGet(
            @RequestParam("baseList") List<String> baseList,
            @RequestParam("realList") List<String> realList) {
        logger.info("[/change GET] baseList={}, realList={}", baseList, realList);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/change")
    /**
     * POST /api/feishu/change：提交飞书变更数据并执行同步处理。
     */
    public ResponseEntity<?> changePost(@RequestBody Feishu feishu) {
        logger.info("[/change POST] {}", feishu);
        try{
            List<String> result = feiShuService.change(feishu.getBaseList(), feishu.getRealList());
            return ResponseEntity.ok(result);
        }catch (Exception e){
            logger.info("change error : {}",e.getMessage());
            return ResponseEntity.badRequest().build();
        }

    }

}
