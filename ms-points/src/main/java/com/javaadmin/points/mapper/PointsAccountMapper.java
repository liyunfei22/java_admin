package com.javaadmin.points.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javaadmin.points.entity.PointsAccount;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 积分账户 Mapper：upsert 应对并发创建/累加（ON DUPLICATE KEY 原子加总）。
 */
public interface PointsAccountMapper extends BaseMapper<PointsAccount> {

    @Insert("""
            INSERT INTO points_account (id, user_id, points, create_time, update_time, deleted, version)
            VALUES (#{id}, #{userId}, #{points}, NOW(3), NOW(3), 0, 0)
            ON DUPLICATE KEY UPDATE points = points + VALUES(points), update_time = NOW(3)
            """)
    int upsertAndAdd(@Param("id") Long id, @Param("userId") Long userId, @Param("points") Long points);

    @Select("SELECT * FROM points_account WHERE user_id = #{userId} AND deleted = 0")
    PointsAccount selectByUserId(@Param("userId") Long userId);
}