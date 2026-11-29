package org.example.lab1.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.lab1.dto.SubscriptionRequestDto;
import org.example.lab1.dto.SubscriptionResponseDto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.Jwt;

/** Зберігає успішну відповідь POST-запиту в одній транзакції зі створенням підписки. */
@Service
@RequiredArgsConstructor
public class IdempotentSubscriptionCreationService {
    private static final int MAX_KEY_LENGTH = 255;

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final SubscriptionService subscriptionService;

    @Transactional
    public SubscriptionResponseDto create(String idempotencyKey, SubscriptionRequestDto request, Jwt user) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > MAX_KEY_LENGTH) {
            throw new IllegalArgumentException("Idempotency-Key must contain 1 to 255 characters");
        }
        String principalId = user.getSubject();
        if (principalId == null || principalId.isBlank()) {
            throw new IllegalArgumentException("Authenticated user must have a subject");
        }

        // Upsert серіалізує паралельні запити з однаковими користувачем і ключем через блокування рядка БД.
        jdbcTemplate.update("""
                INSERT INTO idempotency_records (principal_id, idempotency_key, response_body)
                VALUES (?, ?, NULL)
                ON DUPLICATE KEY UPDATE idempotency_key = VALUES(idempotency_key)
                """, principalId, idempotencyKey);

        // Рядок залишається заблокованим, доки підписка та збережена відповідь не зафіксуються разом.
        List<String> previousResponses = jdbcTemplate.query(
                "SELECT response_body FROM idempotency_records WHERE principal_id = ? AND idempotency_key = ? FOR UPDATE",
                (resultSet, row) -> resultSet.getString("response_body"), principalId, idempotencyKey);
        String previousResponse = previousResponses.get(0);
        if (previousResponse != null) {
            return deserialize(previousResponse);
        }

        // Помилка відкочує і підписку, і ключ, тому невдала відповідь не потрапляє до кешу.
        SubscriptionResponseDto created = subscriptionService.create(request, user);
        jdbcTemplate.update("""
                UPDATE idempotency_records SET response_body = ?
                WHERE principal_id = ? AND idempotency_key = ?
                """, serialize(created), principalId, idempotencyKey);
        return created;
    }

    private String serialize(SubscriptionResponseDto response) {
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not store the idempotent response", e);
        }
    }

    private SubscriptionResponseDto deserialize(String response) {
        try {
            return objectMapper.readValue(response, SubscriptionResponseDto.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not read the stored idempotent response", e);
        }
    }
}
