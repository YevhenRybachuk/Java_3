package org.example.lab1.batch;

/** Ідентифікатор виконання, який клієнт використовує для опитування статусу імпорту. */
public record ImportAcceptedResponse(long executionId, String statusUrl) { }
