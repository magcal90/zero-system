package com.zero.common.domain.bets;

import java.math.BigInteger;

public final class CombinationUtils {
    private CombinationUtils() {}

    public static BigInteger nCk(int n, int k) {
        if (k < 0 || n < 0 || k > n) return BigInteger.ZERO;
        k = Math.min(k, n - k);
        BigInteger result = BigInteger.ONE;
        for (int i = 1; i <= k; i++) {
            result = result.multiply(BigInteger.valueOf(n - (i - 1)))
                    .divide(BigInteger.valueOf(i));
        }
        return result;
    }

    public static BigInteger nPk(int n, int k) {
        if (k < 0 || n < 0 || k > n) return BigInteger.ZERO;
        BigInteger result = BigInteger.ONE;
        for (int i = 0; i < k; i++) {
            result = result.multiply(BigInteger.valueOf(n - i));
        }
        return result;
    }
}
