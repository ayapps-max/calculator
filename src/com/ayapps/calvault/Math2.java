package com.ayapps.calvault;

public class Math2 {
  private final String s; private int i;
  private Math2(String s) { this.s = s; }

  public static double eval(String text) {
    Math2 m = new Math2(text);
    double v = m.sum();
    if (m.i < m.s.length()) throw new RuntimeException();
    return v;
  }
  private boolean take(String t) {
    if (s.startsWith(t, i)) { i += t.length(); return true; }
    return false;
  }
  private double sum() {
    double v = product();
    while (true) {
      if (take("+")) v += product();
      else if (take("-")) v -= product();
      else return v;
    }
  }
  private double product() {
    double v = unary();
    while (true) {
      if (take("×")) v *= unary();
      else if (take("÷")) v /= unary();
      else if (i < s.length() && "(πesctl√".indexOf(s.charAt(i)) >= 0) v *= unary();
      else return v;
    }
  }
  private double unary() {
    if (take("-")) return -unary();
    double v = postfix();
    if (take("^")) v = Math.pow(v, unary());
    return v;
  }
  private double postfix() {
    double v = atom();
    while (true) {
      if (take("!")) {
        if (v < 0 || v > 170 || v != Math.floor(v)) throw new RuntimeException();
        double f = 1; for (int k = 2; k <= v; k++) f *= k; v = f;
      } else if (take("%")) v /= 100;
      else return v;
    }
  }
  private double group() {
    double v = sum();
    if (!take(")") && i < s.length()) throw new RuntimeException();
    return v;
  }
  private double atom() {
    if (take("sin(")) return Math.sin(Math.toRadians(group()));
    if (take("cos(")) return Math.cos(Math.toRadians(group()));
    if (take("tan(")) return Math.tan(Math.toRadians(group()));
    if (take("ln(")) return Math.log(group());
    if (take("log(")) return Math.log10(group());
    if (take("√(")) return Math.sqrt(group());
    if (take("(")) return group();
    if (take("π")) return Math.PI;
    if (take("e")) return Math.E;
    int start = i;
    while (i < s.length() && "0123456789.".indexOf(s.charAt(i)) >= 0) i++;
    return Double.parseDouble(s.substring(start, i));
  }
}
