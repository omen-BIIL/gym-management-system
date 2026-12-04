package com.ncu.gym;

import com.ncu.gym.common.BizException;
import com.ncu.gym.entity.Equipment;
import com.ncu.gym.entity.EquipmentMaintain;
import com.ncu.gym.service.EquipmentMaintainService;
import com.ncu.gym.service.EquipmentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gym_equip;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.schema-locations=classpath:db/schema.sql,classpath:db/schema-v2-additions.sql"
})
class EquipmentMaintainTest {

    @Autowired
    private EquipmentService equipmentService;
    @Autowired
    private EquipmentMaintainService maintainService;

    private Long newEquipment() {
        Equipment e = new Equipment();
        e.setEquipmentNo("EQ-T" + System.nanoTime() % 100000);
        e.setEquipmentName("跑步机");
        e.setCategory("有氧");
        e.setStatus("NORMAL");
        e.setCreateTime(LocalDateTime.now());
        equipmentService.save(e);
        return e.getId();
    }

    @Test
    @DisplayName("登记维护后，下次保养日期应回写到器材台账")
    void writeBackNextMaintain() {
        Long id = newEquipment();
        LocalDate next = LocalDate.now().plusDays(90);

        EquipmentMaintain form = new EquipmentMaintain();
        form.setMaintainDate(LocalDate.now().minusDays(1));
        form.setMaintainType("ROUTINE");
        form.setContent("跑带润滑、螺丝紧固");
        form.setCost(new BigDecimal("120.00"));
        form.setOperator("曹玉童");
        form.setNextDate(next);
        maintainService.record(id, form);

        List<EquipmentMaintain> records = maintainService.listByEquipment(id);
        assertEquals(1, records.size());
        assertEquals(next, equipmentService.getById(id).getNextMaintain(), "台账上的下次保养日期应被回写");
    }

    @Test
    @DisplayName("维护日期不能晚于今天")
    void rejectFutureMaintainDate() {
        Long id = newEquipment();
        EquipmentMaintain form = new EquipmentMaintain();
        form.setMaintainDate(LocalDate.now().plusDays(2));

        BizException ex = assertThrows(BizException.class, () -> maintainService.record(id, form));
        assertTrue(ex.getMessage().contains("不能晚于今天"), "实际：" + ex.getMessage());
    }
}
