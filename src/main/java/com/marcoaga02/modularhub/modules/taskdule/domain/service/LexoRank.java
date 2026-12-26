package com.marcoaga02.modularhub.modules.taskdule.domain.service;

import java.math.BigInteger;
import java.util.List;
import java.util.stream.LongStream;

public final class LexoRank {

    private static final int RADIX = 36;

    private static final BigInteger BASE = BigInteger.valueOf(RADIX);

    private final int width;

    private final BigInteger step;

    private final int maxLength;

    private final BigInteger capacity;

    public LexoRank(int width, long step, int maxLength) {
        this.width = width;
        this.step = BigInteger.valueOf(step);
        this.maxLength = maxLength;
        this.capacity = BASE.pow(width);
    }

    public String initial() {
        return render(step, width);
    }

    public String after(String rank) {
        BigInteger next = parse(rank.substring(0, width)).add(step);

        return next.compareTo(capacity) < 0 ? render(next, width) : between(rank, null);
    }

    public String between(String lower, String upper) {
        int length = Math.max(width, Math.max(lengthOf(lower), lengthOf(upper)));
        BigInteger low = lower == null ? BigInteger.ZERO : scale(lower, length);
        BigInteger high = upper == null ? BASE.pow(length) : scale(upper, length);

        if (low.compareTo(high) >= 0) {
            throw new IllegalArgumentException("The lower rank must precede the upper rank");
        }

        while (high.subtract(low).compareTo(BigInteger.TWO) < 0) {
            low = low.multiply(BASE);
            high = high.multiply(BASE);
            length++;
        }

        return render(low.add(high).divide(BigInteger.TWO), length);
    }

    public boolean needsRebalance(String rank) {
        return rank.length() > maxLength;
    }

    public List<String> rebalance(int count) {
        BigInteger spacing = step.min(capacity.divide(BigInteger.valueOf(count + 1L)));

        return LongStream.rangeClosed(1, count)
                .mapToObj(index -> render(spacing.multiply(BigInteger.valueOf(index)), width))
                .toList();
    }

    private static int lengthOf(String rank) {
        return rank == null ? 0 : rank.length();
    }

    private static BigInteger scale(String rank, int length) {
        return parse(rank).multiply(BASE.pow(length - rank.length()));
    }

    private static BigInteger parse(String rank) {
        return new BigInteger(rank, RADIX);
    }

    private static String render(BigInteger value, int length) {
        String digits = value.toString(RADIX);

        return "0".repeat(length - digits.length()) + digits;
    }
}
