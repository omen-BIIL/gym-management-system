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
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gym_conc;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.schema-locations=classpath:db/schema.sql,classpath:db/schema-v2-additions.sql"
})
class ReservationConcurrencyTest {

    private static final int THREADS = 10;
    private static final int CAPACITY = 3;

    @Autowired
    private ReservationService reservationService;
    @Autowired
    private CourseScheduleService scheduleService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private CoachMapper coachMapper;
    @Autowired
    private JdbcTemplate jdbc;

    /** 造 10 个会员与年卡，会员 id 从 901 开始 */
    private List<Long> prepareMembers() {
        List<Long> ids = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (int i = 0; i < THREADS; i++) {
            long id = 901 + i;
            jdbc.update("INSERT INTO sys_user (id, username, password, role, real_name, phone, status, create_time) "
                    + "VALUES (?, ?, ?, ?, ?, ?, 1, CURRENT_TIMESTAMP)", id, "cc_user_" + i, "x", "MEMBER",
                    "并发会员" + i, "1390000" + String.format("%04d", i));
            jdbc.update("INSERT INTO member (id, user_id, member_no, name, gender, phone, join_date, status, create_time) "
                    + "VALUES (?, ?, ?, ?, 1, ?, ?, 1, CURRENT_TIMESTAMP)", id, id, "MC900" + i,
                    "并发会员" + i, "1390000" + String.format("%04d", i), today);
            jdbc.update("INSERT INTO member_card (id, card_no, member_id, card_type_id, start_date, end_date, "
                    + "total_times, remain_times, status, renew_count, create_time) "
                    + "VALUES (?, ?, ?, 3, ?, ?, 0, 0, 'ACTIVE', 0, CURRENT_TIMESTAMP)",
                    id, "CARD900" + i, id, today.minusDays(5), today.plusDays(300));
            ids.add(id);
        }
        return ids;
    }

    @Test
    @DisplayName("10 个会员同时抢 3 个名额，最终只能有 3 个预约成功")
    void noOverbookingUnderConcurrency() throws Exception {
        List<Long> members = prepareMembers();
        Course course = courseService.list().get(0);
        CourseSchedule s = new CourseSchedule();
        s.setCourseId(course.getId());
        s.setCoachId(coachMapper.selectList(null).get(0).getId());
        s.setClassDate(LocalDate.now().plusDays(4));
        s.setStartTime(LocalTime.parse("19:30"));
        s.setEndTime(LocalTime.parse("20:30"));
        s.setRoom("F606");
        s.setCapacity(CAPACITY);
        Long scheduleId = scheduleService.createSchedule(s).getId();

        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        CountDownLatch ready = new CountDownLatch(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger full = new AtomicInteger();
        List<String> unexpected = new ArrayList<>();

        for (Long mid : members) {
            pool.submit(() -> {
                ready.countDown();
                try {
                    go.await();
                    reservationService.reserve(scheduleId, mid);
                    ok.incrementAndGet();
                } catch (BizException e) {
                    if (e.getMessage().contains("名额")) {
                        full.incrementAndGet();
                    } else {
                        synchronized (unexpected) { unexpected.add(e.getMessage()); }
                    }
                } catch (Exception e) {
                    synchronized (unexpected) { unexpected.add(e.getClass().getSimpleName() + ": " + e.getMessage()); }
                }
            });
        }
        ready.await(10, TimeUnit.SECONDS);
        go.countDown();
        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);

        assertEquals(CAPACITY, ok.get(),
                "成功预约数应等于容量；实际成功 " + ok.get() + "，满员拒绝 " + full.get() + "，异常 " + unexpected);
        CourseSchedule after = scheduleService.getById(scheduleId);
        assertEquals(CAPACITY, after.getBookedCount(), "booked_count 不能超过 capacity");
        assertEquals(CAPACITY + full.get(), THREADS, "成功与满员拒绝应覆盖全部请求");
    }
}
