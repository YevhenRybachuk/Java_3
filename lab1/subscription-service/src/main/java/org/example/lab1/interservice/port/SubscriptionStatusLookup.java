package org.example.lab1.interservice.port;

/** Порт для перевірки поточного статусу підписки. */
public interface SubscriptionStatusLookup { String findStatus(long id); }
