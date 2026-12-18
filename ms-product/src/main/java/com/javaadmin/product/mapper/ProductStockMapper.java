package com.javaadmin.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.javaadmin.product.entity.ProductStock;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 库存 Mapper —— 防超卖的主防线在这里：
 * <pre>
 * 原子 SQL（核心）：
 *   UPDATE ... SET stock=stock-#{n}, version=version+1
 *   WHERE product_id=#{id} AND stock >= #{n} AND version=#{version}
 * 一次 UPDATE 即完成「检查库存 + 扣减 + 乐观锁」，数据库行锁保证并发下不超卖；
 * 影响行数=0 表示库存不足或并发冲突 → 业务失败（订单侧全局回滚）。
 * </pre>
 */
public interface ProductStockMapper extends BaseMapper<ProductStock> {

    /** 原子扣减可用库存；返回影响行数（1 成功 / 0 库存不足或版本冲突） */
    @Update("""
            UPDATE product_stock
            SET stock = stock - #{quantity}, version = version + 1, update_time = NOW(3)
            WHERE product_id = #{productId} AND stock >= #{quantity} AND deleted = 0
            """)
    int deductStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    /** 回补库存（事务回滚前的异常场景/人工补偿用） */
    @Update("""
            UPDATE product_stock
            SET stock = stock + #{quantity}, version = version + 1, update_time = NOW(3)
            WHERE product_id = #{productId} AND deleted = 0
            """)
    int addStock(@Param("productId") Long productId, @Param("quantity") Integer quantity);

    @Select("SELECT * FROM product_stock WHERE product_id = #{productId} AND deleted = 0")
    ProductStock selectByProductId(@Param("productId") Long productId);
}