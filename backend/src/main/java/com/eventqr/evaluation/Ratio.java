package com.eventqr.evaluation;

/** A measure against its target. With no data, percent and met are null. */
public record Ratio(int numerator, int denominator, Double percent, double targetPct, Boolean met) {
    static Ratio of(int numerator, int denominator, double targetPct) {
        if (denominator == 0) {
            return new Ratio(0, 0, null, targetPct, null);
        }
        double pct = Math.round(numerator * 10000.0 / denominator) / 100.0;
        return new Ratio(numerator, denominator, pct, targetPct, pct >= targetPct);
    }
}
