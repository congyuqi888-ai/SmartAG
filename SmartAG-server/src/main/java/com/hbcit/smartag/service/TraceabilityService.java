package com.hbcit.smartag.service;

import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.vo.TraceabilityVO;

/** 绿色溯源业务：按批次号汇总生长周期环境数据与农事记录 */
public interface TraceabilityService {

    Result<TraceabilityVO> trace(Integer batchId);
}
