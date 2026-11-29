package org.example.lab1.batch;

/** Поточний стан Spring Batch виконання та лічильники його кроку. */
public record ImportStatusResponse(long executionId, String status, int read,
                                   int write, int filter, int skip, String message) { }
