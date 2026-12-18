package com.javaadmin.product.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.javaadmin.core.exception.BusinessException;
import com.javaadmin.core.result.ResultCode;
import com.javaadmin.product.entity.ProductInfo;
import com.javaadmin.product.entity.ProductStock;
import com.javaadmin.product.entity.StockLog;
import com.javaadmin.product.mapper.ProductInfoMapper;
import com.javaadmin.product.mapper.ProductStockMapper;
import com.javaadmin.product.mapper.StockLogMapper;
import com.javaadmin.product.service.ProductStockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 商品库存实现：
 * <pre>
 * M4 教学要点：
 * 1) createProduct：商品+库存+流水 三写在同一事务（@Transactional）
 * 2) deduct：单条原子 UPDATE（主防线），返回行数=1 才成功；
 *    失败时写「扣减失败流水」并抛业务异常 → 由 order 侧 @GlobalTransactional 触发全局回滚
 * 3) 库存的判定永远以 DB 为准（缓存只读加速，不做库存判定）——见架构文档 Redis 原则
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductStockServiceImpl implements ProductStockService {

    private final ProductInfoMapper productInfoMapper;
    private final ProductStockMapper stockMapper;
    private final StockLogMapper stockLogMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProduct(String productCode, String productName, BigDecimal price, Integer initialStock) {
        ProductInfo info = new ProductInfo();
        info.setProductCode(productCode);
        info.setProductName(productName);
        info.setPrice(price);
        info.setStatus(0);
        productInfoMapper.insert(info);

        ProductStock stock = new ProductStock();
        stock.setProductId(info.getId());
        stock.setStock(initialStock == null ? 0 : initialStock);
        stock.setFrozenStock(0);
        stockMapper.insert(stock);

        saveStockLog(info.getId(), 1, initialStock == null ? 0 : initialStock, null, "创建商品初始库存");
        return info.getId();
    }

    @Override
    public boolean deduct(Long productId, Integer quantity, String orderNo) {
        int rows = stockMapper.deductStock(productId, quantity);
        if (rows == 1) {
            saveStockLog(productId, 2, quantity, orderNo, "订单扣减");
            return true;
        }
        // 库存不足 / 商品不存在：写失败流水（便于对账），由全局事务契约决定回滚
        saveStockLog(productId, 2, quantity, orderNo, "扣减失败：库存不足");
        return false;
    }

    @Override
    public Map<String, Object> stockDetail(Long productId) {
        ProductInfo info = productInfoMapper.selectById(productId);
        ProductStock stock = stockMapper.selectByProductId(productId);
        if (info == null || stock == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "商品不存在");
        }
        Map<String, Object> result = new HashMap<>(4);
        result.put("productId", productId);
        result.put("productName", info.getProductName());
        result.put("price", info.getPrice());
        result.put("stock", stock.getStock());
        result.put("frozenStock", stock.getFrozenStock());
        return result;
    }

    @Override
    public Object pageProducts(long pageNum, long pageSize) {
        Page<ProductInfo> page = productInfoMapper.selectPage(new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<ProductInfo>().orderByDesc(ProductInfo::getCreateTime));
        return page.getRecords();
    }

    private void saveStockLog(Long productId, Integer changeType, Integer quantity, String orderNo, String remark) {
        StockLog logRow = new StockLog();
        logRow.setProductId(productId);
        logRow.setChangeType(changeType);
        logRow.setQuantity(quantity);
        logRow.setOrderNo(orderNo);
        logRow.setRemark(remark);
        stockLogMapper.insert(logRow);
    }
}