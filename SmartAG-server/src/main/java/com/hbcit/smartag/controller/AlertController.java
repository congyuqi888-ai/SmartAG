package com.hbcit.smartag.controller;

import com.hbcit.smartag.entity.AlertRecord;
import com.hbcit.smartag.mapper.AlertRecordMapper;
import com.hbcit.smartag.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/alert")
@Slf4j
public class AlertController {

    @Autowired
    private AlertRecordMapper alertRecordMapper;

    @GetMapping("/records")
    public Result<List<AlertRecord>> latestRecords() {
        return Result.success(alertRecordMapper.findLatest(50));
    }

    @PutMapping("/resolve/{id}")
    public Result<Void> resolve(@PathVariable Integer id) {
        AlertRecord record = alertRecordMapper.selectById(id);
        if (record != null) {
            record.setStatus(1);
            alertRecordMapper.updateById(record);
        }
        return Result.success(null);
    }
}
