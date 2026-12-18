package com.javaadmin.points.controller;

import com.javaadmin.core.result.R;
import com.javaadmin.points.entity.PointsAccount;
import com.javaadmin.points.mapper.PointsAccountMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.javaadmin.points.entity.PointsLog;
import com.javaadmin.points.mapper.PointsLogMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 积分查询（管理/展示用；入账走 MQ 消费）。
 */
@Tag(name = "积分", description = "积分账户与流水查询（M4）")
@RestController
@RequestMapping("/points")
@RequiredArgsConstructor
public class PointsController {

    private final PointsAccountMapper accountMapper;
    private final PointsLogMapper logMapper;

    @Operation(summary = "用户积分总览")
    @GetMapping("/{userId}")
    public R<Map<String, Object>> overview(@PathVariable Long userId) {
        PointsAccount account = accountMapper.selectByUserId(userId);
        Map<String, Object> result = new HashMap<>(2);
        result.put("points", account == null ? 0 : account.getPoints());
        result.put("account", account);
        return R.ok(result);
    }

    @Operation(summary = "积分流水（幂等观察点：同 orderNo 只应出现一条 change_type=1）")
    @GetMapping("/{userId}/logs")
    public R<List<PointsLog>> logs(@PathVariable Long userId) {
        return R.ok(logMapper.selectList(new LambdaQueryWrapper<PointsLog>()
                .eq(PointsLog::getUserId, userId)
                .orderByDesc(PointsLog::getCreateTime)));
    }
}