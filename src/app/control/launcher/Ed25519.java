/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.math.BigInteger;

final class Ed25519 {
    static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
    static final BigInteger D = new BigInteger("37095705934669439343138083508754565189542113879843219016388785533085940283555");
    static final BigInteger SQRT_M1 = new BigInteger("19681161376707505956807079304988542015446066515923890162744021073123829784752");
    static final BigInteger L = BigInteger.ONE.shiftLeft(252).add(new BigInteger("27742317777372353535851937790883648493"));
    static final Point IDENTITY = new Point(BigInteger.ZERO, BigInteger.ONE);
    static final Point BASE = new Point(new BigInteger("15112221349535400772501151409588531511454012693041857206046113283949847762202"), new BigInteger("46316835694926478169428394003475163141307993866256225615783033603165251855960"));
    static final Point M = new Point(new BigInteger("31406539342727633121250288103050113562375374900226415211311216773867585644232"), new BigInteger("21177308356423958466833845032658859666296341766942662650232962324899758529114"));
    static final Point N = new Point(new BigInteger("49918732221787544735331783592030787422991506689877079631459872391322455579424"), new BigInteger("54629554431565467720832445949441049581317094546788069926228343916274969994000"));

    static final class Point {
        final BigInteger x;
        final BigInteger y;

        Point(BigInteger bigInteger, BigInteger bigInteger2) {
            this.x = bigInteger;
            this.y = bigInteger2;
        }

        public boolean equals(Object obj) {
            if (!(obj instanceof Point)) {
                return false;
            }
            Point point = (Point) obj;
            return this.x.equals(point.x) && this.y.equals(point.y);
        }

        public int hashCode() {
            return (this.x.hashCode() * 31) + this.y.hashCode();
        }
    }

    private Ed25519() {
    }

    static Point add(Point point, Point point2) {
        BigInteger bigIntegerMod = point.x.multiply(point2.x).mod(P);
        BigInteger bigIntegerMod2 = point.y.multiply(point2.y).mod(P);
        BigInteger bigIntegerMod3 = D.multiply(bigIntegerMod).multiply(bigIntegerMod2).mod(P);
        return new Point(point.x.multiply(point2.y).add(point2.x.multiply(point.y)).mod(P).multiply(BigInteger.ONE.add(bigIntegerMod3).modInverse(P)).mod(P), bigIntegerMod2.add(bigIntegerMod).mod(P).multiply(BigInteger.ONE.subtract(bigIntegerMod3).mod(P).modInverse(P)).mod(P));
    }

    static Point negate(Point point) {
        return new Point(P.subtract(point.x).mod(P), point.y);
    }

    static Point scalarmult(Point point, BigInteger bigInteger) {
        if (bigInteger.signum() < 0) {
            throw new IllegalArgumentException("negative scalar");
        }
        Point pointAdd = IDENTITY;
        for (int i = 0; i < bigInteger.bitLength(); i++) {
            if (bigInteger.testBit(i)) {
                pointAdd = add(pointAdd, point);
            }
            point = add(point, point);
        }
        return pointAdd;
    }

    static byte[] encode(Point point) {
        byte[] bArrBigToLe = bigToLe(point.y, 32);
        if (point.x.testBit(0)) {
            bArrBigToLe[31] = (byte) (bArrBigToLe[31] | (-128));
        }
        return bArrBigToLe;
    }

    static Point decode(byte[] bArr) {
        if (bArr == null || bArr.length != 32) {
            throw new IllegalArgumentException("encoded point must be 32 bytes");
        }
        int i = (bArr[31] >> 7) & 1;
        byte[] bArr2 = (byte[]) bArr.clone();
        bArr2[31] = (byte) (bArr2[31] & 127);
        BigInteger bigIntegerMod = leToBig(bArr2).mod(P);
        BigInteger bigIntegerMod2 = bigIntegerMod.multiply(bigIntegerMod).mod(P);
        BigInteger bigIntegerMod3 = bigIntegerMod2.subtract(BigInteger.ONE).mod(P);
        BigInteger bigIntegerMod4 = D.multiply(bigIntegerMod2).add(BigInteger.ONE).mod(P);
        BigInteger bigIntegerMod5 = bigIntegerMod4.multiply(bigIntegerMod4).mod(P);
        BigInteger bigIntegerMod6 = bigIntegerMod5.multiply(bigIntegerMod4).mod(P);
        BigInteger bigIntegerMod7 = bigIntegerMod6.multiply(bigIntegerMod5).multiply(bigIntegerMod5).mod(P);
        BigInteger bigIntegerMod8 = bigIntegerMod3.multiply(bigIntegerMod6).mod(P).multiply(bigIntegerMod3.multiply(bigIntegerMod7).mod(P).modPow(P.subtract(BigInteger.valueOf(5L)).shiftRight(3), P)).mod(P);
        BigInteger bigIntegerMod9 = bigIntegerMod4.multiply(bigIntegerMod8).multiply(bigIntegerMod8).mod(P);
        if (!bigIntegerMod9.equals(bigIntegerMod3)) {
            if (bigIntegerMod9.equals(P.subtract(bigIntegerMod3).mod(P))) {
                bigIntegerMod8 = bigIntegerMod8.multiply(SQRT_M1).mod(P);
            } else {
                throw new IllegalArgumentException("point is not on the curve");
            }
        }
        if (bigIntegerMod8.signum() == 0 && i == 1) {
            throw new IllegalArgumentException("invalid encoding: x = 0 with sign bit set");
        }
        if ((bigIntegerMod8.testBit(0) ? 1 : 0) != i) {
            bigIntegerMod8 = P.subtract(bigIntegerMod8).mod(P);
        }
        return new Point(bigIntegerMod8, bigIntegerMod);
    }

    static BigInteger leToBig(byte[] bArr) {
        byte[] bArr2 = new byte[bArr.length];
        for (int i = 0; i < bArr.length; i++) {
            bArr2[i] = bArr[(bArr.length - 1) - i];
        }
        return new BigInteger(1, bArr2);
    }

    static byte[] bigToLe(BigInteger bigInteger, int i) {
        byte[] byteArray = bigInteger.toByteArray();
        byte[] bArr = new byte[i];
        int iMin = Math.min(byteArray.length, i);
        for (int i2 = 0; i2 < iMin; i2++) {
            bArr[i2] = byteArray[(byteArray.length - 1) - i2];
        }
        return bArr;
    }
}
