/* M1 provenance: exact-patch-java. Verbatim from patches/src/MitmCertificates.java. Baseline 3.294/499. */
package app.control.launcher;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ConcurrentHashMap;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

/**
 * Leaf certificates for the network monitor's HTTPS interception
 * (new in 3.148), signed by Control's existing monitoring CA
 * (NetworkCa: files/control-ca/ca.der + ca-key.pkcs8).
 *
 * Certificates are built as DER by hand, the same approach
 * NetworkCa uses for the CA itself, so no Bouncy Castle API
 * surface is needed. Each leaf: CN + SAN dNSName = host,
 * basicConstraints CA:false, keyUsage digitalSignature +
 * keyEncipherment, extendedKeyUsage serverAuth, 398-day validity.
 *
 * Trust reality, stated plainly in the UI: this only decrypts
 * clients that trust the monitoring CA — the debuggable copy by
 * default, never release apps targeting API 24+ (user CAs are
 * not trusted), and never apps that pin certificates or set
 * their own trust anchors in networkSecurityConfig.
 */
public final class MitmCertificates {

    private final X509Certificate caCert;
    private final PrivateKey caKey;
    private final Map<String, SSLContext> cache =
            new ConcurrentHashMap<>();

    private MitmCertificates(X509Certificate caCert, PrivateKey caKey) {
        this.caCert = caCert;
        this.caKey = caKey;
    }

    /** Load the monitoring CA from Control's files dir, or return
     *  null when it has not been generated yet (the existing
     *  "Add CA automatically" road generates it). */
    public static MitmCertificates load(File filesDir) {
        try {
            File dir = new File(filesDir, "control-ca");
            File certFile = new File(dir, "ca.der");
            File keyFile = new File(dir, "ca-key.pkcs8");
            if (!certFile.isFile() || !keyFile.isFile()) return null;
            X509Certificate ca = (X509Certificate) CertificateFactory
                    .getInstance("X.509")
                    .generateCertificate(new ByteArrayInputStream(
                            readAll(certFile)));
            PrivateKey key = KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(
                            readAll(keyFile)));
            return new MitmCertificates(ca, key);
        } catch (Exception e) {
            return null;
        }
    }

    /** For tests / direct construction. */
    public static MitmCertificates of(X509Certificate caCert,
                                      PrivateKey caKey) {
        return new MitmCertificates(caCert, caKey);
    }

    public X509Certificate caCertificate() {
        return caCert;
    }

    /** Server SSLContext presenting a leaf for {@code host},
     *  cached per host. */
    public SSLContext serverContextFor(String host) throws Exception {
        SSLContext cached = cache.get(host);
        if (cached != null) return cached;
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048, new SecureRandom());
        KeyPair leaf = gen.generateKeyPair();
        byte[] leafDer = buildLeaf(host, leaf);
        X509Certificate leafCert = (X509Certificate) CertificateFactory
                .getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(leafDer));
        KeyStore ks = KeyStore.getInstance(KeyStore.getDefaultType());
        ks.load(null, null);
        char[] password = "control-mitm".toCharArray();
        ks.setKeyEntry("leaf", leaf.getPrivate(), password,
                new java.security.cert.Certificate[]{leafCert, caCert});
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(
                KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, password);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(kmf.getKeyManagers(), null, new SecureRandom());
        cache.put(host, ctx);
        return ctx;
    }

    /** Build a leaf certificate DER for {@code host}. */
    byte[] buildLeaf(String host, KeyPair leaf) throws Exception {
        byte[] algId = seq(concat(
                oid(new int[]{1, 2, 840, 113549, 1, 1, 11}),
                new byte[]{5, 0}));
        byte[] issuer = caCert.getSubjectX500Principal().getEncoded();
        byte[] subject = seq(rdn(3, host));
        long now = System.currentTimeMillis();
        byte[] validity = seq(concat(
                generalizedTime(new Date(now - 86400000L)),
                generalizedTime(new Date(now + 398L * 86400000L))));
        byte[] san = seq(concat(
                oid(new int[]{2, 5, 29, 17}),
                octet(seq(tlv(0x82,
                        host.getBytes(StandardCharsets.US_ASCII))))));
        byte[] basic = seq(concat(
                oid(new int[]{2, 5, 29, 19}),
                new byte[]{1, 1, -1},
                octet(seq(new byte[0]))));
        // keyUsage: digitalSignature(0) + keyEncipherment(2)
        byte[] keyUsage = seq(concat(
                oid(new int[]{2, 5, 29, 15}),
                new byte[]{1, 1, -1},
                octet(new byte[]{3, 2, 5, (byte) 0xA0})));
        // extendedKeyUsage: serverAuth 1.3.6.1.5.5.7.3.1
        byte[] eku = seq(concat(
                oid(new int[]{2, 5, 29, 37}),
                octet(seq(oid(new int[]{1, 3, 6, 1, 5, 5, 7, 3, 1})))));
        byte[] extensions = explicit(3, seq(concat(san, basic, keyUsage,
                eku)));
        byte[] serial = new byte[8];
        new SecureRandom().nextBytes(serial);
        serial[0] = (byte) (serial[0] & 0x7F);
        if (serial[0] == 0) serial[0] = 1;
        byte[] tbs = seq(concat(
                explicit(0, integer(new byte[]{2})),
                integer(serial),
                algId,
                issuer,
                validity,
                subject,
                leaf.getPublic().getEncoded(),
                extensions));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(caKey);
        sig.update(tbs);
        byte[] signature = sig.sign();
        byte[] bitString = new byte[signature.length + 1];
        System.arraycopy(signature, 0, bitString, 1, signature.length);
        return seq(concat(tbs, algId, tlv(3, bitString)));
    }

    private static byte[] readAll(File file) throws Exception {
        FileInputStream in = new FileInputStream(file);
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int n;
            while ((n = in.read(chunk)) >= 0) buf.write(chunk, 0, n);
            return buf.toByteArray();
        } finally {
            in.close();
        }
    }

    // ---- DER helpers (same shapes as NetworkCa) ----

    private static byte[] concat(byte[]... parts) {
        int length = 0;
        for (byte[] p : parts) length += p.length;
        byte[] out = new byte[length];
        int at = 0;
        for (byte[] p : parts) {
            System.arraycopy(p, 0, out, at, p.length);
            at += p.length;
        }
        return out;
    }

    private static byte[] tlv(int tag, byte[] body) {
        byte[] len;
        if (body.length < 128) {
            len = new byte[]{(byte) body.length};
        } else if (body.length < 256) {
            len = new byte[]{(byte) 0x81, (byte) body.length};
        } else {
            len = new byte[]{(byte) 0x82,
                    (byte) (body.length >> 8), (byte) body.length};
        }
        return concat(new byte[]{(byte) tag}, len, body);
    }

    private static byte[] seq(byte[] body) {
        return tlv(48, body);
    }

    private static byte[] octet(byte[] body) {
        return tlv(4, body);
    }

    private static byte[] integer(byte[] body) {
        return tlv(2, body);
    }

    private static byte[] explicit(int n, byte[] body) {
        return tlv(0xA0 + n, body);
    }

    private static byte[] oid(int[] arcs) {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        buf.write(arcs[0] * 40 + arcs[1]);
        for (int i = 2; i < arcs.length; i++) {
            int v = arcs[i];
            int[] stack = new int[5];
            stack[0] = v & 0x7F;
            int rest = v >> 7;
            int depth = 1;
            while (rest > 0) {
                stack[depth++] = (rest & 0x7F) | 0x80;
                rest >>= 7;
            }
            while (depth > 0) buf.write(stack[--depth]);
        }
        return tlv(6, buf.toByteArray());
    }

    private static byte[] rdn(int type, String value) {
        return tlv(49, seq(concat(
                oid(new int[]{2, 5, 4, type}),
                tlv(12, value.getBytes(StandardCharsets.UTF_8)))));
    }

    private static byte[] generalizedTime(Date date) {
        SimpleDateFormat fmt = new SimpleDateFormat(
                "yyyyMMddHHmmss'Z'", Locale.US);
        fmt.setTimeZone(TimeZone.getTimeZone("UTC"));
        return tlv(24, fmt.format(date)
                .getBytes(StandardCharsets.US_ASCII));
    }
}
