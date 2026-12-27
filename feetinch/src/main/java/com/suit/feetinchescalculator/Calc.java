package com.suit.feetinchescalculator;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Works out sums such as "5 ft 3 1/2 in + 2 ft 8 in". No Android classes, so it can be unit tested.
 * Text form: operators are " + ", " - ", " * " and " : "; "#" stands for the result of the sum before.
 */
final class Calc {

    /** An amount in inches to the power p: 0 a plain number, 1 a length, 2 an area, 3 a volume. */
    static final class Value {
        final Frac v;
        final int p;
        Value(Frac v, int p) { this.v = v; this.p = p; }
    }

    enum Problem { EMPTY, UNITS, ZERO, IMPOSSIBLE }

    static final class Result {
        final Value value;      // null when there is a problem
        final Problem problem;  // null when there is a value
        Result(Value value) { this.value = value; problem = null; }
        Result(Problem problem) { this.problem = problem; value = null; }
    }

    private static final Pattern OPERATOR = Pattern.compile(" ([-+*:])(?: |$)");
    private static final Pattern FEET = Pattern.compile("(\\d+\\.?\\d*) ft(?: |$)(.*)");
    private static final Pattern INCHES = Pattern.compile("(?:(\\d+\\.?\\d*)(?: |$))?(?:(\\d+)/(\\d+)(?: |$))?(in)?");
    static final Frac FOOT = Frac.of(12, 1);

    private Calc() { }

    static Result evaluate(String text, Value carry) {
        List<Value> values = new ArrayList<>();
        List<Character> operators = new ArrayList<>();
        Matcher m = OPERATOR.matcher(text);
        int from = 0;
        while (m.find()) {
            values.add(amount(text.substring(from, m.start()), carry));
            operators.add(m.group(1).charAt(0));
            from = m.end();
        }
        String last = text.substring(from);
        if (!last.isEmpty()) values.add(amount(last, carry));
        else if (!operators.isEmpty()) operators.remove(operators.size() - 1);  // "5 ft +" is still 5 ft
        if (values.isEmpty() || values.contains(null)) return new Result(Problem.EMPTY);

        // times and divided by come first
        for (int i = 0; i < operators.size(); ) {
            char o = operators.get(i);
            if (o == '+' || o == '-') { i++; continue; }
            Value a = values.get(i), b = values.get(i + 1);
            if (o == ':' && b.v.sign() == 0) return new Result(Problem.ZERO);
            int p = o == '*' ? a.p + b.p : a.p - b.p;
            if (p < 0 || p > 3) return new Result(Problem.IMPOSSIBLE);
            values.set(i, new Value(o == '*' ? a.v.times(b.v) : a.v.over(b.v), p));
            values.remove(i + 1);
            operators.remove(i);
        }
        Value sum = values.get(0);
        for (int i = 0; i < operators.size(); i++) {
            Value b = values.get(i + 1);
            if (b.p != sum.p) return new Result(b.p > 1 || sum.p > 1 ? Problem.IMPOSSIBLE : Problem.UNITS);
            sum = new Value(operators.get(i) == '+' ? sum.v.plus(b.v) : sum.v.minus(b.v), sum.p);
        }
        return new Result(sum);
    }

    /** "5 ft 3 1/2 in", "5 ft 3" (inches), "3.5 in", "7" (a plain number) or "#"; null when it is none of these. */
    static Value amount(String s, Value carry) {
        if (s.equals("#")) return carry;
        Frac total = Frac.ZERO;
        boolean feet = false;
        Matcher f = FEET.matcher(s);
        if (f.matches()) {
            feet = true;
            total = Frac.of(f.group(1)).times(FOOT);
            s = f.group(2);
        }
        Matcher i = INCHES.matcher(s);
        if (!i.matches() || (!feet && s.isEmpty())) return null;
        if (i.group(1) != null) total = total.plus(Frac.of(i.group(1)));
        if (i.group(2) != null) total = total.plus(Frac.of(Long.parseLong(i.group(2)), Long.parseLong(i.group(3))));
        return new Value(total, feet || i.group(3) != null || i.group(4) != null ? 1 : 0);
    }

    /** A length rounded to 1/parts of an inch, as "5 ft 3 1/2 in". Without feet when withFeet is false. */
    static String length(Frac inches, int parts, boolean withFeet) {
        BigInteger all = inches.abs().times(Frac.of(parts, 1)).round(), size = BigInteger.valueOf(parts);
        BigInteger[] split = all.divideAndRemainder(size);
        BigInteger whole = split[0], feet = BigInteger.ZERO;
        if (withFeet) {
            BigInteger[] f = whole.divideAndRemainder(BigInteger.valueOf(12));
            feet = f[0];
            whole = f[1];
        }
        StringBuilder s = new StringBuilder();
        if (feet.signum() != 0) s.append(feet).append(" ft ");
        Frac rest = new Frac(split[1], size);
        if (whole.signum() != 0 || rest.sign() == 0) s.append(whole).append(' ');
        if (rest.sign() != 0) s.append(rest.n).append('/').append(rest.d).append(' ');
        s.append("in");
        return (inches.sign() < 0 && all.signum() != 0 ? "-" : "") + s;
    }

    /** True when rounding to 1/parts of an inch changes nothing. */
    static boolean exact(Frac inches, int parts) { return inches.times(Frac.of(parts, 1)).whole(); }
}
