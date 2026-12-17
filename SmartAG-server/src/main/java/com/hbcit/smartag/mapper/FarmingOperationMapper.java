package com.hbcit.smartag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hbcit.smartag.entity.FarmingOperation;
import com.hbcit.smartag.vo.FarmingRecordVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 农事记录访问层。
 * 列表类查询需要「大棚名称 / 作物名称 / 指派人姓名」，
 * 这几列不在 farming_operation 表里，因此用 LEFT JOIN 补齐，
 * 并把列名直接 AS 成前端的驼峰字段名，避免再写 resultMap。
 */
@Mapper
public interface FarmingOperationMapper extends BaseMapper<FarmingOperation> {

    String BASE_SELECT =
            "SELECT fo.id, fo.greenhouse_id AS greenhouseId, fo.crop_id AS cropId, fo.batch_id AS batchId, " +
            "       fo.operation_name AS operationName, fo.operation_details AS operationDetails, " +
            "       fo.image_url AS imageUrl, fo.operation_time AS operationTime, " +
            "       fo.user_id AS userId, fo.user_name AS userName, " +
            "       fo.assigner_id AS assignerId, fo.deadline, " +
            "       g.name AS greenhouseName, cb.crop_name AS cropName, u2.user_name AS assignerName " +
            "FROM farming_operation fo " +
            "LEFT JOIN greenhouse g ON g.greenhouse_id = fo.greenhouse_id " +
            "LEFT JOIN crop_batch cb ON cb.batch_id = fo.batch_id " +
            "LEFT JOIN `user` u2 ON u2.user_id = fo.assigner_id ";

    /** 某个大棚的农事记录（分页，按时间倒序） */
    @Select(BASE_SELECT + "WHERE fo.greenhouse_id = #{greenhouseId} " +
            "ORDER BY fo.operation_time DESC LIMIT #{offset}, #{size}")
    List<FarmingRecordVO> selectPageByGreenhouse(@Param("greenhouseId") Integer greenhouseId,
                                                 @Param("offset") int offset,
                                                 @Param("size") int size);

    @Select("SELECT COUNT(*) FROM farming_operation WHERE greenhouse_id = #{greenhouseId}")
    long countByGreenhouse(@Param("greenhouseId") Integer greenhouseId);

    /** 我指派出去的任务 */
    @Select(BASE_SELECT + "WHERE fo.assigner_id = #{assignerId} ORDER BY fo.deadline DESC")
    List<FarmingRecordVO> selectAssignedTasks(@Param("assignerId") String assignerId);

    /** 指派给我的任务 */
    @Select(BASE_SELECT + "WHERE fo.assigner_id IS NOT NULL AND fo.user_id = #{userId} " +
            "ORDER BY fo.deadline ASC")
    List<FarmingRecordVO> selectMyTasks(@Param("userId") String userId);

    /** 某个批次的全部农事记录（溯源用） */
    @Select(BASE_SELECT + "WHERE fo.batch_id = #{batchId} ORDER BY fo.operation_time ASC")
    List<FarmingRecordVO> selectByBatchId(@Param("batchId") Integer batchId);
}
