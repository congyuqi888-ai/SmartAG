package com.hbcit.smartag.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hbcit.smartag.entity.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据访问层：继承 MyBatis-Plus 的 BaseMapper，
 * 自动拥有单表 CRUD 方法，无需手写 SQL 与 XML 映射文件
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
