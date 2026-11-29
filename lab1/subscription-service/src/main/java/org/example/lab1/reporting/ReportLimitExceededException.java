package org.example.lab1.reporting;

/** Виникає, коли адміністративний звіт перевищує налаштовану кількість рядків. */
public class ReportLimitExceededException extends RuntimeException {
    private final int maximum;

    public ReportLimitExceededException(int maximum) {
        super("Звіт перевищує дозволений ліміт у " + maximum + " записів");
        this.maximum = maximum;
    }

    public int getMaximum() {
        return maximum;
    }
}
