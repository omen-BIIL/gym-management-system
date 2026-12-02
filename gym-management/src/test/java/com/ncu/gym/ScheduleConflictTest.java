package com.ncu.gym;

import com.ncu.gym.common.BizException;
import com.ncu.gym.entity.Coach;
import com.ncu.gym.entity.Course;
import com.ncu.gym.entity.CourseSchedule;
import com.ncu.gym.mapper.CoachMapper;
import com.ncu.gym.service.CourseScheduleService;
import com.ncu.gym.service.CourseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gym_sched;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.schema-locations=classpath:db/schema.sql,classpath:db/schema-v2-additions.sql"
})
class ScheduleConflictTest {

    @Autowired
    private CourseScheduleService scheduleService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private CoachMapper coachMapper;

    private CourseSchedule build(Long coachId, String room, LocalDate date, String start, String end) {
        Course course = courseService.list().get(0);
        CourseSchedule s = new CourseSchedule();
        s.setCourseId(course.getId());
        s.setCoachId(coachId);
        s.setClassDate(date);
        s.setStartTime(LocalTime.parse(start));
        s.setEndTime(LocalTime.parse(end));
        s.setRoom(room);
        s.setCapacity(10);
        return s;
    }

    private Long firstCoachId() {
        Coach c = coachMapper.selectList(null).get(0);
        return c.getId();
    }

    @Test
    @DisplayName("同一教练同一时段重复排课应被拒绝")
    void rejectSameCoachOverlap() {
        LocalDate day = LocalDate.now().plusDays(3);
        Long coach = firstCoachId();
        scheduleService.createSchedule(build(coach, "A101", day, "10:00", "11:00"));

        BizException ex = assertThrows(BizException.class,
                () -> scheduleService.createSchedule(build(coach, "B202", day, "10:30", "11:30")));
        assertTrue(ex.getMessage().contains("教练"), "应提示教练冲突，实际：" + ex.getMessage());
        assertEquals(409, ex.getCode());
    }

    @Test
    @DisplayName("同一场地同一时段重复排课应被拒绝")
    void rejectSameRoomOverlap() {
        LocalDate day = LocalDate.now().plusDays(4);
        Long coach = firstCoachId();
        scheduleService.createSchedule(build(coach, "C303", day, "14:00", "15:00"));

        Long otherCoach = coachMapper.selectList(null).get(1).getId();
        BizException ex = assertThrows(BizException.class,
                () -> scheduleService.createSchedule(build(otherCoach, "C303", day, "14:30", "15:30")));
        assertTrue(ex.getMessage().contains("教室"), "应提示场地冲突，实际：" + ex.getMessage());
    }

    @Test
    @DisplayName("首尾相接不算冲突：11:00 结束时 11:00 可以开下一节")
    void adjacentSlotAllowed() {
        LocalDate day = LocalDate.now().plusDays(5);
        Long coach = firstCoachId();
        scheduleService.createSchedule(build(coach, "D404", day, "09:00", "10:00"));
        CourseSchedule next = scheduleService.createSchedule(build(coach, "D404", day, "10:00", "11:00"));
        assertEquals(0, next.getBookedCount());
    }
}
