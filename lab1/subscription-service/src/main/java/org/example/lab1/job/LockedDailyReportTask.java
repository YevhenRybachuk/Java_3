package org.example.lab1.job;

import lombok.RequiredArgsConstructor;
import org.example.lab1.service.ScheduledMaintenanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

/** Запускає щоденне завдання формування звіту не більше ніж на одному екземплярі сервісу одночасно. */
@Component
@RequiredArgsConstructor
public class LockedDailyReportTask {
    private static final Logger log = LoggerFactory.getLogger(LockedDailyReportTask.class);
    private final ScheduledMaintenanceService maintenanceService;

    @Scheduled(cron = "${jobs.daily-report.cron}")
    @SchedulerLock(name = "dailySubscriptionReport", lockAtMostFor = "PT4M", lockAtLeastFor = "PT0S")
    public void createDailyReport() {
        int inserted = maintenanceService.createDailySubscriptionReport();
        log.info("ShedLock daily report task completed; inserted report rows: {}", inserted);
    }
}
