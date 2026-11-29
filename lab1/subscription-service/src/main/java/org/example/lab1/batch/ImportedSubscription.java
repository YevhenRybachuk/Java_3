package org.example.lab1.batch;

import org.example.lab1.entity.Subscription;

/** Зберігає номер CSV-рядка разом із сутністю, щоб позначити помилку запису у skip-журналі. */
public record ImportedSubscription(int rowNumber, Subscription subscription) { }
