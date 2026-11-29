package org.example.lab1.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import org.example.lab1.dto.SubscriptionRequestDto;
import org.example.lab1.dto.SubscriptionResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.oauth2.jwt.Jwt;

/** Перевірки повторного запиту, прив'язки ключа до користувача та валідації Idempotency-Key. */
class IdempotentSubscriptionCreationServiceTest {
    private JdbcTemplate jdbcTemplate;
    private ObjectMapper objectMapper;
    private SubscriptionService subscriptionService;
    private IdempotentSubscriptionCreationService idempotentService;
    private Jwt user;
    private SubscriptionRequestDto request;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        subscriptionService = mock(SubscriptionService.class);
        idempotentService = new IdempotentSubscriptionCreationService(jdbcTemplate, objectMapper, subscriptionService);
        user = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("user-42")
                .issuedAt(Instant.parse("2025-01-01T00:00:00Z"))
                .expiresAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
        request = new SubscriptionRequestDto();
        request.setName("Premium");
        request.setPrice(new BigDecimal("12.50"));
        request.setBillingDate(LocalDate.of(2026, 1, 1));
        request.setCategoryId(2L);
    }

    @Test
    @DisplayName("Перший запит із новим ключем створює підписку та зберігає її відповідь")
    void create_firstRequest_createsAndStoresResponse() {
        SubscriptionResponseDto created = response(15L);
        stubEmptyStoredResponse("user-42");
        when(subscriptionService.create(request, user)).thenReturn(created);

        SubscriptionResponseDto result = idempotentService.create("request-001", request, user);

        assertSame(created, result);
        verify(subscriptionService).create(request, user);
        verify(jdbcTemplate).update(anyString(), any(), eq("user-42"), eq("request-001"));
    }

    @Test
    @DisplayName("Повторний запит із тим самим ключем повертає кешовану відповідь без повторного створення")
    void create_repeatedKey_returnsStoredResponseWithoutCreatingAgain() throws Exception {
        SubscriptionResponseDto previous = response(15L);
        String storedJson = objectMapper.writeValueAsString(previous);
        stubStoredResponse("user-42", storedJson);

        SubscriptionResponseDto result = idempotentService.create("request-001", request, user);

        assertEquals(previous.getId(), result.getId());
        assertEquals(previous.getName(), result.getName());
        verify(subscriptionService, never()).create(any(SubscriptionRequestDto.class), any(Jwt.class));
    }

    @Test
    @DisplayName("Один ключ різних користувачів обробляється як окремий запит")
    void create_sameKeyDifferentUser_usesThatUserAsScope() {
        Jwt otherUser = Jwt.withTokenValue("other-token")
                .header("alg", "none")
                .subject("user-99")
                .issuedAt(Instant.parse("2025-01-01T00:00:00Z"))
                .expiresAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
        stubEmptyStoredResponse("user-99");
        when(subscriptionService.create(request, otherUser)).thenReturn(response(99L));

        idempotentService.create("request-001", request, otherUser);

        verify(jdbcTemplate).update(anyString(), any(), eq("user-99"), eq("request-001"));
        verify(subscriptionService).create(request, otherUser);
    }

    @Test
    @DisplayName("Порожній Idempotency-Key відхиляється до звернення до бази та сервісу")
    void create_blankKey_rejectsRequest() {
        assertThrows(IllegalArgumentException.class, () -> idempotentService.create(" ", request, user));

        verify(jdbcTemplate, never()).update(anyString(), any(Object[].class));
        verify(subscriptionService, never()).create(any(SubscriptionRequestDto.class), any(Jwt.class));
    }

    private void stubEmptyStoredResponse(String principalId) {
        when(jdbcTemplate.query(anyString(), anyRowMapper(), eq(principalId), eq("request-001")))
                .thenReturn(Collections.singletonList(null));
    }

    private void stubStoredResponse(String principalId, String json) {
        when(jdbcTemplate.query(anyString(), anyRowMapper(), eq(principalId), eq("request-001")))
                .thenReturn(List.of(json));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static RowMapper<String> anyRowMapper() {
        return (RowMapper) any(RowMapper.class);
    }

    private static SubscriptionResponseDto response(Long id) {
        SubscriptionResponseDto response = new SubscriptionResponseDto();
        response.setId(id);
        response.setName("Premium");
        response.setPrice(new BigDecimal("12.50"));
        response.setBillingDate(LocalDate.of(2026, 1, 1));
        response.setUserId(42L);
        response.setUsername("user-42");
        response.setCategoryId(2L);
        response.setCategoryName("Streaming");
        return response;
    }
}
