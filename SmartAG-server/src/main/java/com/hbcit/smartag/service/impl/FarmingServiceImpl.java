package com.hbcit.smartag.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hbcit.smartag.dto.FarmingOperationDto;
import com.hbcit.smartag.entity.CropBatch;
import com.hbcit.smartag.entity.FarmingOperation;
import com.hbcit.smartag.entity.Greenhouse;
import com.hbcit.smartag.entity.User;
import com.hbcit.smartag.exception.BusinessException;
import com.hbcit.smartag.mapper.CropBatchMapper;
import com.hbcit.smartag.mapper.FarmingOperationMapper;
import com.hbcit.smartag.mapper.GreenhouseMapper;
import com.hbcit.smartag.mapper.UserMapper;
import com.hbcit.smartag.result.PageResult;
import com.hbcit.smartag.result.Result;
import com.hbcit.smartag.service.FarmingService;
import com.hbcit.smartag.vo.FarmingRecordVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FarmingServiceImpl implements FarmingService {

    @Autowired
    private FarmingOperationMapper farmingOperationMapper;
    @Autowired
    private GreenhouseMapper greenhouseMapper;
    @Autowired
    private CropBatchMapper cropBatchMapper;
    @Autowired
    private UserMapper userMapper;

    /** 从 SecurityContext 取当前登录用户编号（JWT 的 subject） */
    private String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new BusinessException("未登录或登录已过期");
        }
        return auth.getName();
    }

    private User currentUser() {
        User user = userMapper.selectById(currentUserId());
        if (user == null) {
            throw new BusinessException("当前登录用户不存在");
        }
        return user;
    }

    private boolean isAdmin(User user) {
        return user.getUserLevel() != null && (user.getUserLevel() == 1 || user.getUserLevel() == 2);
    }

    @Override
    public PageResult<FarmingRecordVO> page(Integer greenhouseId, int page, int pageSize) {
        int p = page <= 0 ? 1 : page;
        int s = pageSize <= 0 ? 10 : pageSize;
        List<FarmingRecordVO> records =
                farmingOperationMapper.selectPageByGreenhouse(greenhouseId, (p - 1) * s, s);
        records.forEach(r -> r.setTaskId(r.getId()));
        long total = farmingOperationMapper.countByGreenhouse(greenhouseId);
        return PageResult.of(records, total);
    }

    @Override
    public Result<Void> add(FarmingOperationDto dto) {
        User me = currentUser();

        // ① 完成任务：前端「去完成」会把 taskId 带回来，此时只更新现场照片与时间
        if (dto.getTaskId() != null) {
            FarmingOperation task = farmingOperationMapper.selectById(dto.getTaskId());
            if (task == null) {
                throw new BusinessException("任务不存在");
            }
            if (!me.getUserId().equals(task.getUserId())) {
                throw new BusinessException("只能完成指派给自己的任务");
            }
            if (!StringUtils.hasText(dto.getImageUrl())) {
                throw new BusinessException("完成任务必须上传现场照片");
            }
            task.setImageUrl(dto.getImageUrl());
            task.setOperationTime(LocalDateTime.now());
            if (StringUtils.hasText(dto.getOperationDetails())) {
                task.setOperationDetails(dto.getOperationDetails());
            }
            if (StringUtils.hasText(dto.getImageUrl())) {
                task.setImageUrl(dto.getImageUrl());
            }
            farmingOperationMapper.updateById(task);
            return Result.success(null);
        }

        FarmingOperation op = new FarmingOperation();
        op.setGreenhouseId(dto.getGreenhouseId());
        op.setOperationName(dto.getOperationName());
        op.setOperationDetails(dto.getOperationDetails());
        op.setImageUrl(dto.getImageUrl());
        op.setOperationTime(dto.getOperationTime() == null ? LocalDateTime.now() : dto.getOperationTime());
        fillCropInfo(op, dto.getGreenhouseId());

        // ② 指派任务：执行人 = 被指派人，指派人 = 当前登录用户
        if (StringUtils.hasText(dto.getAssignedUserId())) {
            User assignee = userMapper.selectById(dto.getAssignedUserId());
            if (assignee == null) {
                throw new BusinessException("被指派的用户不存在");
            }
            if (dto.getDeadline() == null) {
                throw new BusinessException("指派任务必须设置截止时间");
            }
            op.setUserId(assignee.getUserId());
            op.setUserName(assignee.getUserName());
            op.setAssignerId(me.getUserId());
            op.setDeadline(dto.getDeadline());
            op.setImageUrl(null);        // 任务尚未完成，现场照片为空
            op.setOperationTime(LocalDateTime.now());
        } else {
            // ③ 普通农事记录：执行人 = 当前用户
            op.setUserId(me.getUserId());
            op.setUserName(me.getUserName());
        }

        farmingOperationMapper.insert(op);
        return Result.success(null);
    }

    @Override
    public Result<Void> update(FarmingOperationDto dto) {
        if (dto.getId() == null) {
            throw new BusinessException("缺少记录编号");
        }
        FarmingOperation op = farmingOperationMapper.selectById(dto.getId());
        if (op == null) {
            throw new BusinessException("记录不存在");
        }
        User me = currentUser();
        // 管理员可改全部；普通用户只能改执行人是自己的记录
        if (!isAdmin(me) && !me.getUserId().equals(op.getUserId())) {
            throw new BusinessException("没有权限修改该记录");
        }

        if (StringUtils.hasText(dto.getOperationName())) {
            op.setOperationName(dto.getOperationName());
        }
        op.setOperationDetails(dto.getOperationDetails());
        op.setImageUrl(dto.getImageUrl());
        if (dto.getOperationTime() != null) {
            op.setOperationTime(dto.getOperationTime());
        }
        if (StringUtils.hasText(dto.getAssignedUserId())) {
            User assignee = userMapper.selectById(dto.getAssignedUserId());
            if (assignee != null) {
                op.setUserId(assignee.getUserId());
                op.setUserName(assignee.getUserName());
            }
        }
        if (dto.getDeadline() != null) {
            op.setDeadline(dto.getDeadline());
        }
        farmingOperationMapper.updateById(op);
        return Result.success(null);
    }

    @Override
    public Result<Void> delete(Integer id) {
        FarmingOperation op = farmingOperationMapper.selectById(id);
        if (op == null) {
            throw new BusinessException("记录不存在");
        }
        User me = currentUser();
        if (!isAdmin(me) && !me.getUserId().equals(op.getUserId())) {
            throw new BusinessException("没有权限删除该记录");
        }
        farmingOperationMapper.deleteById(id);
        return Result.success(null);
    }

    @Override
    public List<FarmingRecordVO> assignedTasks() {
        List<FarmingRecordVO> list = farmingOperationMapper.selectAssignedTasks(currentUserId());
        list.forEach(r -> r.setTaskId(r.getId()));
        return list;
    }

    @Override
    public List<FarmingRecordVO> myTasks() {
        List<FarmingRecordVO> list = farmingOperationMapper.selectMyTasks(currentUserId());
        list.forEach(r -> r.setTaskId(r.getId()));
        return list;
    }

    /** 补齐作物与批次信息：优先用大批棚表上挂的当前批次 */
    private void fillCropInfo(FarmingOperation op, Integer greenhouseId) {
        Greenhouse gh = greenhouseMapper.selectById(greenhouseId);
        if (gh != null) {
            op.setCropId(gh.getCropId());
            op.setBatchId(gh.getBatchId());
        }
        if (op.getBatchId() == null) {
            CropBatch batch = cropBatchMapper.selectCurrentByGreenhouseId(greenhouseId);
            if (batch != null) {
                op.setBatchId(batch.getBatchId());
                op.setCropId(batch.getCropId());
            }
        }
    }
}
