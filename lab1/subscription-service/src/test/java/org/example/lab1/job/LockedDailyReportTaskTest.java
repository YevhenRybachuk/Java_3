package org.example.lab1.job;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.example.lab1.service.ScheduledMaintenanceService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit-тест перевіряє бізнес-дію запланованого методу; ShedLock перевіряється інтеграційним запуском двох вузлів. */
class LockedDailyReportTaskTest {

    @Test
    @DisplayName("Заплановане завдання формує звіт і передає кількість рядків у журнал")
    void createDailyReport_invokesReportService() {
        ScheduledMaintenanceService maintenanceService = mock(ScheduledMaintenanceService.class);
        when(maintenanceService.createDailySubscriptionReport()).thenReturn(4);
        LockedDailyReportTask task = new LockedDailyReportTask(maintenanceService);

        task.createDailyReport();

        verify(maintenanceService).createDailySubscriptionReport();
    }
}
