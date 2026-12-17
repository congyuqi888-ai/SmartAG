package com.hbcit.smartag.controller;

import com.hbcit.smartag.dto.FarmingOperationDto;
import com.hbcit.smartag.result.PageResult;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.FarmingService;
import com.hbcit.smartag.vo.FarmingRecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 农事接口：对应前端 FarmingOperationCard / AssignedTasks / MyTasks */
@RestController
@RequestMapping("/farming")
public class FarmingController {

    @Autowired
    private FarmingService farmingService;

    /** 分页：前端用 POST 传 {greenhouseId, page, pageSize} */
    @PostMapping("/page")
    public Result<PageResult<FarmingRecordVO>> page(@RequestBody Map<String, Object> body) {
        Integer greenhouseId = body.get("greenhouseId") == null ? 1
                : Integer.valueOf(String.valueOf(body.get("greenhouseId")));
        int page = body.get("page") == null ? 1 : Integer.parseInt(String.valueOf(body.get("page")));
        int pageSize = body.get("pageSize") == null ? 10 : Integer.parseInt(String.valueOf(body.get("pageSize")));
        return Result.success(farmingService.page(greenhouseId, page, pageSize));
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody FarmingOperationDto dto) {
        return farmingService.add(dto);
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody FarmingOperationDto dto) {
        return farmingService.update(dto);
    }

    @DeleteMapping("/delete")
    public Result<Void> delete(@RequestParam Integer id) {
        return farmingService.delete(id);
    }

    @GetMapping("/assigned-tasks")
    public Result<List<FarmingRecordVO>> assignedTasks() {
        return Result.success(farmingService.assignedTasks());
    }

    @GetMapping("/my-tasks")
    public Result<List<FarmingRecordVO>> myTasks() {
        return Result.success(farmingService.myTasks());
    }
}
