package com.hbcit.smartag.controller;

import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.TraceabilityService;
import com.hbcit.smartag.vo.TraceabilityVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 绿色溯源接口：前端 Traceability.vue 传批次号查询 */
@RestController
@RequestMapping("/traceability")
public class TraceabilityController {

    @Autowired
    private TraceabilityService traceabilityService;

    @GetMapping("/{batchId}")
    public Result<TraceabilityVO> trace(@PathVariable Integer batchId) {
        return traceabilityService.trace(batchId);
    }
}
