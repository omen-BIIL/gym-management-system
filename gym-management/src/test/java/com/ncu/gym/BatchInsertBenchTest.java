package com.ncu.gym;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 批量写入基准：1000 条记录分别用「逐条 update」与「JDBC batch」写入，记录耗时。
 * 结果打印在 surefire 输出里，作为 3.3 批量操作耗时的数据来源。
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:gym_bench;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1",
        "spring.sql.init.schema-locations=classpath:db/schema.sql,classpath:db/schema-v2-additions.sql"
})
class BatchInsertBenchTest {

    private static final int N = 1000;
    private static final String SQL = "INSERT INTO sys_user (id, username, password, role, real_name, phone, status, create_time) "
            + "VALUES (?, ?, ?, ?, ?, ?, 1, CURRENT_TIMESTAMP)";

    @Autowired
    private JdbcTemplate jdbc;

    private Object[] args(int i, int base) {
        return new Object[]{(long) base + i, "bench_" + base + "_" + i, "x", "MEMBER",
                "基准用户" + i, "137" + String.format("%08d", base + i)};
    }

    @Test
    @DisplayName("1000 条批量写入：逐条 vs JDBC batch")
    void batchVsLoop() {
        // 预热
        jdbc.update(SQL, args(0, 7000));

        long t1 = System.currentTimeMillis();
        for (int i = 1; i <= N; i++) {
            jdbc.update(SQL, args(i, 7100));
        }
        long loopMs = System.currentTimeMillis() - t1;

        List<Object[]> batch = new ArrayList<>(N);
        for (int i = 1; i <= N; i++) {
            batch.add(args(i, 9100));
        }
        long t2 = System.currentTimeMillis();
        jdbc.batchUpdate(SQL, batch);
        long batchMs = System.currentTimeMillis() - t2;

        Integer loopCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE id BETWEEN 7101 AND 8100", Integer.class);
        Integer batchCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sys_user WHERE id BETWEEN 9101 AND 10100", Integer.class);

        System.out.printf("[BENCH] 逐条 update: %d ms    JDBC batch: %d ms    行数: %d / %d%n",
                loopMs, batchMs, loopCount, batchCount);

        assertEquals(N, loopCount);
        assertEquals(N, batchCount);
    }
}
