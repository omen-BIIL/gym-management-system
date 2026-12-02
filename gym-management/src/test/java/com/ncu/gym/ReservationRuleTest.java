package com.ncu.gym;

import com.ncu.gym.common.BizException;
import com.ncu.gym.entity.Course;
import com.ncu.gym.entity.CourseSchedule;
import com.ncu.gym.mapper.CoachMapper;
import com.ncu.gym.service.CourseScheduleService;
import com.ncu.gym.service.CourseService;
import com.ncu.gym.service.ReservationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gym_rule;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.schema-locations=classpath:db/schema.sql,classpath:db/schema-v2-additions.sql"
})
class ReservationRuleTest {

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private CourseScheduleService scheduleService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private CoachMapper coachMapper;

    private Long createSchedule(int capacity, String start, String end) {
        Course course = courseService.list().get(0);
        CourseSchedule s = new CourseSchedule();
        s.setCourseId(course.getId());
        s.setCoachId(coachMapper.selectList(null).get(0).getId());
        s.setClassDate(LocalDate.now().plusDays(3));
        s.setStartTime(LocalTime.parse(start));
        s.setEndTime(LocalTime.parse(end));
        s.setRoom("E505");
        s.setCapacity(capacity);
        return scheduleService.createSchedule(s).getId();
    }

    @Test
    @DisplayName("同一会员对同一节课重复预约应被拒绝")
    void rejectDuplicateReservation() {
        Long scheduleId = createSchedule(5, "16:00", "17:00");
        reservationService.reserve(scheduleId, 1L);

        BizException ex = assertThrows(BizException.class,
                () -> reservationService.reserve(scheduleId, 1L));
        assertTrue(ex.getMessage().contains("重复"), "应提示重复预约，实际：" + ex.getMessage());
    }

    @Test
    @DisplayName("名额满后再预约应返回名额已满")
    void rejectWhenFull() {
        Long scheduleId = createSchedule(1, "18:00", "19:00");
        reservationService.reserve(scheduleId, 1L);

        BizException ex = assertThrows(BizException.class,
                () -> reservationService.reserve(scheduleId, 2L));
        assertTrue(ex.getMessage().contains("名额"), "应提示名额已满，实际：" + ex.getMessage());
    }
}
