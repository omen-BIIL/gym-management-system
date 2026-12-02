package com.ncu.gym.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 器械维护记录：登记一次保养/维修，并把下次保养日期回写到器材台账。
 */
@Data
@TableName("equipment_maintain")
public class EquipmentMaintain {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long equipmentId;
    private LocalDate maintainDate;
    private String maintainType;
    private String content;
    private BigDecimal cost;
    private String operator;
    private LocalDate nextDate;
    private LocalDateTime createTime;
}
