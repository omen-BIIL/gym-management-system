package com.ncu.gym.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ncu.gym.common.BizException;
import com.ncu.gym.entity.Equipment;
import com.ncu.gym.entity.EquipmentMaintain;
import com.ncu.gym.mapper.EquipmentMaintainMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 器械维护记录服务。
 */
@Service
@RequiredArgsConstructor
public class EquipmentMaintainService extends ServiceImpl<EquipmentMaintainMapper, EquipmentMaintain> {

    private final EquipmentService equipmentService;

    public List<EquipmentMaintain> listByEquipment(Long equipmentId) {
        Equipment db = equipmentService.getById(equipmentId);
        if (db == null) {
            throw new BizException("器材不存在");
        }
        return list(new QueryWrapper<EquipmentMaintain>()
                .eq("equipment_id", equipmentId)
                .orderByDesc("maintain_date")
                .orderByDesc("id"));
    }

    /** 登记一次维护：写记录、回写下次保养日期，两步在同一事务里 */
    @Transactional(rollbackFor = Exception.class)
    public EquipmentMaintain record(Long equipmentId, EquipmentMaintain form) {
        Equipment db = equipmentService.getById(equipmentId);
        if (db == null) {
            throw new BizException("器材不存在");
        }
        if (form == null || form.getMaintainDate() == null) {
            throw new BizException("维护日期不能为空");
        }
        if (form.getMaintainDate().isAfter(LocalDate.now())) {
            throw new BizException("维护日期不能晚于今天");
        }

        EquipmentMaintain entity = new EquipmentMaintain();
        entity.setEquipmentId(equipmentId);
        entity.setMaintainDate(form.getMaintainDate());
        entity.setMaintainType(StringUtils.hasText(form.getMaintainType()) ? form.getMaintainType() : "ROUTINE");
        entity.setContent(form.getContent());
        entity.setCost(form.getCost() == null ? BigDecimal.ZERO : form.getCost());
        entity.setOperator(form.getOperator());
        entity.setNextDate(form.getNextDate());
        entity.setCreateTime(LocalDateTime.now());
        save(entity);

        if (entity.getNextDate() != null) {
            Equipment update = new Equipment();
            update.setId(equipmentId);
            update.setNextMaintain(entity.getNextDate());
            equipmentService.updateById(update);
        }
        return entity;
    }
}
