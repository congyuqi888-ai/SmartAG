package com.hbcit.smartag.service;

import com.hbcit.smartag.dto.FarmingOperationDto;
import com.hbcit.smartag.result.PageResult;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.vo.FarmingRecordVO;

import java.util.List;

/**
 * 农事业务：一张 farming_operation 表同时承载
 * 「普通农事记录」「指派任务」「完成任务」三种场景
 */
public interface FarmingService {

    PageResult<FarmingRecordVO> page(Integer greenhouseId, int page, int pageSize);

    /** 新增 / 指派 / 完成任务，由 dto 里的字段决定走哪条分支 */
    Result<Void> add(FarmingOperationDto dto);

    Result<Void> update(FarmingOperationDto dto);

    Result<Void> delete(Integer id);

    /** 我指派出去的任务 */
    List<FarmingRecordVO> assignedTasks();

    /** 指派给我的任务 */
    List<FarmingRecordVO> myTasks();
}
