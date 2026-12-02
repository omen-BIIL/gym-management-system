package com.ncu.gym.controller;

import com.ncu.gym.common.BizException;
import com.ncu.gym.common.Result;
import com.ncu.gym.entity.EquipmentMaintain;
import com.ncu.gym.service.EquipmentMaintainService;
import com.ncu.gym.util.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 器械维护记录：二级资源挂在器材下。
 */
@RestController
@RequestMapping("/api/equipments/{equipmentId}/maintains")
@RequiredArgsConstructor
public class EquipmentMaintainController {

    private final EquipmentMaintainService maintainService;

    @GetMapping
    public Result<List<EquipmentMaintain>> list(@PathVariable Long equipmentId) {
        UserContext.require();
        if (!UserContext.isAdmin()) {
            throw new BizException(403, "只有管理员可以查看维护记录");
        }
        return Result.success(maintainService.listByEquipment(equipmentId));
    }

    @PostMapping
    public Result<EquipmentMaintain> create(@PathVariable Long equipmentId,
                                            @RequestBody EquipmentMaintain form) {
        UserContext.require();
        if (!UserContext.isAdmin()) {
            throw new BizException(403, "只有管理员可以登记维护");
        }
        return Result.success(maintainService.record(equipmentId, form));
    }
}
