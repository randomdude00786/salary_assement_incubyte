package com.acme.salary.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class StatisticalMathTest {

    @Test
    @DisplayName("Should handle empty and single-element arrays gracefully")
    void testBoundaryConditions_EmptyAndSingle() {
        assertThat(StatisticalMath.calculateMean(new double[0])).isEqualTo(0.0);
        assertThat(StatisticalMath.calculateMedian(new double[0])).isEqualTo(0.0);
        assertThat(StatisticalMath.calculatePercentile(new double[0], 50.0)).isEqualTo(0.0);
        assertThat(StatisticalMath.calculateStandardDeviation(new double[0], 0.0)).isEqualTo(0.0);
        assertThat(StatisticalMath.calculateIQR(new double[0])).isEqualTo(0.0);

        double[] single = new double[]{100.0};
        assertThat(StatisticalMath.calculateMean(single)).isEqualTo(100.0);
        assertThat(StatisticalMath.calculateMedian(single)).isEqualTo(100.0);
        assertThat(StatisticalMath.calculatePercentile(single, 25.0)).isEqualTo(100.0);
        assertThat(StatisticalMath.calculatePercentile(single, 90.0)).isEqualTo(100.0);
        assertThat(StatisticalMath.calculateStandardDeviation(single, 100.0)).isEqualTo(0.0);
        assertThat(StatisticalMath.calculateIQR(single)).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Should calculate exact percentiles with linear interpolation on sorted arrays")
    void testPercentiles_Interpolation() {
        double[] values = new double[]{10.0, 20.0, 30.0, 40.0, 50.0}; // Odd length N=5
        assertThat(StatisticalMath.calculateMean(values)).isEqualTo(30.0);
        assertThat(StatisticalMath.calculateMedian(values)).isEqualTo(30.0);
        assertThat(StatisticalMath.calculatePercentile(values, 25.0)).isEqualTo(20.0);
        assertThat(StatisticalMath.calculatePercentile(values, 75.0)).isEqualTo(40.0);
        assertThat(StatisticalMath.calculatePercentile(values, 90.0)).isCloseTo(46.0, within(0.01));

        double[] evenValues = new double[]{10.0, 20.0, 30.0, 40.0}; // Even length N=4
        assertThat(StatisticalMath.calculateMedian(evenValues)).isEqualTo(25.0);
        assertThat(StatisticalMath.calculatePercentile(evenValues, 25.0)).isCloseTo(17.5, within(0.01));
        assertThat(StatisticalMath.calculatePercentile(evenValues, 75.0)).isCloseTo(32.5, within(0.01));
    }

    @Test
    @DisplayName("Should calculate sample standard deviation correctly with Bessel's correction")
    void testStandardDeviation() {
        double[] values = new double[]{2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0}; // N=8, Mean=5.0
        double mean = StatisticalMath.calculateMean(values);
        assertThat(mean).isEqualTo(5.0);

        double stdDev = StatisticalMath.calculateStandardDeviation(values, mean);
        // Variance = 32 / 7 = 4.5714 => StdDev = ~2.138
        assertThat(stdDev).isCloseTo(2.138, within(0.01));

        // Zero variance test
        double[] identical = new double[]{50.0, 50.0, 50.0};
        assertThat(StatisticalMath.calculateStandardDeviation(identical, 50.0)).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Should calculate IQR and outlier fences accurately")
    void testIQRAndFences() {
        double[] values = new double[]{10.0, 20.0, 30.0, 40.0, 50.0};
        double iqr = StatisticalMath.calculateIQR(values); // Q3(40) - Q1(20) = 20
        assertThat(iqr).isEqualTo(20.0);

        double lowerFence = StatisticalMath.calculateLowerFence(20.0, 20.0, 1.5); // 20 - 30 = -10
        double upperFence = StatisticalMath.calculateUpperFence(40.0, 20.0, 1.5); // 40 + 30 = 70

        assertThat(lowerFence).isEqualTo(-10.0);
        assertThat(upperFence).isEqualTo(70.0);
    }

    @Test
    @DisplayName("Should calculate Z-Score correctly")
    void testZScore() {
        assertThat(StatisticalMath.calculateZScore(70.0, 50.0, 10.0)).isEqualTo(2.0);
        assertThat(StatisticalMath.calculateZScore(30.0, 50.0, 10.0)).isEqualTo(-2.0);
        assertThat(StatisticalMath.calculateZScore(50.0, 50.0, 0.0)).isEqualTo(0.0);
    }
}
