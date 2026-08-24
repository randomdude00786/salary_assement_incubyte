package com.acme.salary.util;

public final class StatisticalMath {

    private StatisticalMath() {
    }

    public static double calculateMean(double[] values) {
        if (values == null || values.length == 0) {
            return 0.0;
        }
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.length;
    }

    public static double calculateMedian(double[] sortedValues) {
        return calculatePercentile(sortedValues, 50.0);
    }

    public static double calculatePercentile(double[] sortedValues, double percentile) {
        if (sortedValues == null || sortedValues.length == 0) {
            return 0.0;
        }
        if (sortedValues.length == 1) {
            return sortedValues[0];
        }

        double p = Math.max(0.0, Math.min(100.0, percentile));
        double rank = (p / 100.0) * (sortedValues.length - 1);
        int lowerIndex = (int) Math.floor(rank);
        double fraction = rank - lowerIndex;

        if (lowerIndex >= sortedValues.length - 1) {
            return sortedValues[sortedValues.length - 1];
        }

        return sortedValues[lowerIndex] + fraction * (sortedValues[lowerIndex + 1] - sortedValues[lowerIndex]);
    }

    public static double calculateStandardDeviation(double[] values, double mean) {
        if (values == null || values.length <= 1) {
            return 0.0;
        }
        double sumSquaredDiff = 0.0;
        for (double v : values) {
            double diff = v - mean;
            sumSquaredDiff += diff * diff;
        }
        // Sample standard deviation (Bessel's correction N - 1)
        return Math.sqrt(sumSquaredDiff / (values.length - 1));
    }

    public static double calculateIQR(double[] sortedValues) {
        if (sortedValues == null || sortedValues.length == 0) {
            return 0.0;
        }
        double q1 = calculatePercentile(sortedValues, 25.0);
        double q3 = calculatePercentile(sortedValues, 75.0);
        return Math.max(0.0, q3 - q1);
    }

    public static double calculateLowerFence(double q1, double iqr, double multiplier) {
        return q1 - (multiplier * iqr);
    }

    public static double calculateUpperFence(double q3, double iqr, double multiplier) {
        return q3 + (multiplier * iqr);
    }

    public static double calculateZScore(double value, double mean, double stdDev) {
        if (stdDev <= 0.0000001) {
            return 0.0;
        }
        return (value - mean) / stdDev;
    }
}
