package com.suit.feetinchescalculator;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/** An exact fraction, so 1/3 of a foot times 3 is a foot again. */
final class Frac {
    static final Frac ZERO = new Frac(BigInteger.ZERO, BigInteger.ONE);

    final BigInteger n, d;

    Frac(BigInteger n, BigInteger d) {
        if (d.signum() < 0) { n = n.negate(); d = d.negate(); }
        BigInteger g = n.gcd(d);
        if (g.signum() != 0 && !g.equals(BigInteger.ONE)) { n = n.divide(g); d = d.divide(g); }
        this.n = n;
        this.d = d;
    }

    static Frac of(long n, long d) { return new Frac(BigInteger.valueOf(n), BigInteger.valueOf(d)); }

    /** "12", "3.25" or "3." */
    static Frac of(String decimal) {
        BigDecimal b = new BigDecimal(decimal.endsWith(".") ? decimal + "0" : decimal);
        return b.scale() <= 0 ? new Frac(b.toBigIntegerExact(), BigInteger.ONE) : new Frac(b.unscaledValue(), BigInteger.TEN.pow(b.scale()));
    }

    Frac plus(Frac o) { return new Frac(n.multiply(o.d).add(o.n.multiply(d)), d.multiply(o.d)); }
    Frac minus(Frac o) { return plus(new Frac(o.n.negate(), o.d)); }
    Frac times(Frac o) { return new Frac(n.multiply(o.n), d.multiply(o.d)); }
    Frac over(Frac o) { return new Frac(n.multiply(o.d), d.multiply(o.n)); }
    Frac abs() { return n.signum() < 0 ? new Frac(n.negate(), d) : this; }
    int sign() { return n.signum(); }

    /** The nearest whole number; a half goes away from zero. */
    BigInteger round() { return new BigDecimal(n).divide(new BigDecimal(d), 0, RoundingMode.HALF_UP).toBigInteger(); }

    boolean whole() { return d.equals(BigInteger.ONE); }

    /** "5.2917": at most this many decimals, no zeros at the end. */
    String decimal(int places) {
        BigDecimal b = new BigDecimal(n).divide(new BigDecimal(d), places, RoundingMode.HALF_UP).stripTrailingZeros();
        return b.signum() == 0 ? "0" : b.toPlainString();
    }

    @Override public boolean equals(Object o) { return o instanceof Frac && ((Frac) o).n.equals(n) && ((Frac) o).d.equals(d); }
    @Override public int hashCode() { return n.hashCode() * 31 + d.hashCode(); }
    @Override public String toString() { return n + "/" + d; }
}
