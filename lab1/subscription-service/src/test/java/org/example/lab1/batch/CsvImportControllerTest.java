package org.example.lab1.batch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.example.lab1.controller.CsvImportController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

/** Перевіряє HTTP-контракт прийняття імпорту та відображення конфлікту дублікату. */
class CsvImportControllerTest {

    @Test
    @DisplayName("REST-запуск імпорту одразу повертає 202 та ID batch execution")
    void start_returnsAcceptedAndExecutionId() {
        CsvImportService service = mock(CsvImportService.class);
        JobExecution execution = mock(JobExecution.class);
        when(execution.getId()).thenReturn(42L);
        when(service.start(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(false)))
                .thenReturn(execution);
        CsvImportController controller = new CsvImportController(service);

        var response = controller.start(new MockMultipartFile("file", "data.csv", "text/csv", new byte[] {1}), false);

        assertEquals(HttpStatus.ACCEPTED, response.getStatusCode());
        assertEquals(new ImportAcceptedResponse(42L, "/api/admin/imports/42"), response.getBody());
    }

    @Test
    @DisplayName("Статус імпорту повертає read, write, filter та skip лічильники")
    void status_returnsBatchCounters() {
        CsvImportService service = mock(CsvImportService.class);
        ImportStatusResponse expected = new ImportStatusResponse(42L, "COMPLETED", 12, 10, 1, 1, "done");
        when(service.status(42L)).thenReturn(expected);
        CsvImportController controller = new CsvImportController(service);

        assertEquals(expected, controller.status(42L));
    }

    @Test
    @DisplayName("Повторне завантаження без allowRerun повертає HTTP 409")
    void duplicate_mapsToConflict() {
        var response = new ImportExceptionHandler().duplicate(new DuplicateImportException("Файл уже імпортувався"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(Map.of("error", "Файл уже імпортувався"), response.getBody());
    }
}
