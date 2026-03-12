package dz.cn.controller;

import dz.cn.annotation.AutoLog;
import dz.cn.annotation.QPSLimit;
import dz.cn.service.RecordService;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class RecordController {

    @Resource
    private RecordService recordService;

    @AutoLog
    @QPSLimit
    @GetMapping("/getVisitCount")
    public Result<?> getVisitCount() {
        return recordService.getVisitCount();
    }
}
