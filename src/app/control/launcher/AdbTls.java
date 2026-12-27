/* M1 provenance: jadx-evolved-common. jadx of 3.294 (current behavior incl. smali hooks); 1.44 original exists, not restored in M1. Baseline 3.294/499. */
package app.control.launcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.util.Hashtable;
import java.util.Vector;
import org.bouncycastle.crypto.params.AsymmetricKeyParameter;
import org.bouncycastle.crypto.util.PrivateKeyFactory;
import org.bouncycastle.tls.Certificate;
import org.bouncycastle.tls.CertificateEntry;
import org.bouncycastle.tls.CertificateRequest;
import org.bouncycastle.tls.DefaultTlsClient;
import org.bouncycastle.tls.ProtocolName;
import org.bouncycastle.tls.ProtocolVersion;
import org.bouncycastle.tls.SignatureAndHashAlgorithm;
import org.bouncycastle.tls.TlsAuthentication;
import org.bouncycastle.tls.TlsClientContext;
import org.bouncycastle.tls.TlsClientProtocol;
import org.bouncycastle.tls.TlsCredentials;
import org.bouncycastle.tls.TlsServerCertificate;
import org.bouncycastle.tls.crypto.TlsCertificate;
import org.bouncycastle.tls.crypto.TlsCryptoParameters;
import org.bouncycastle.tls.crypto.impl.bc.BcDefaultTlsCredentialedSigner;
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCertificate;
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCrypto;

final class AdbTls {
    private AdbTls() {
    }

    static final class Connection {
        private final Client client;
        private final TlsClientProtocol protocol;
        private final Socket socket;

        private Connection(Socket socket, TlsClientProtocol tlsClientProtocol, Client client) {
            this.socket = socket;
            this.protocol = tlsClientProtocol;
            this.client = client;
        }

        InputStream inputStream() {
            return this.protocol.getInputStream();
        }

        OutputStream outputStream() {
            return this.protocol.getOutputStream();
        }

        byte[] exportedKeyMaterial() {
            return this.client.exportedKeyMaterial();
        }

        void close() {
            try {
                this.protocol.close();
            } catch (Exception e) {
            }
            try {
                this.socket.close();
            } catch (Exception e2) {
            }
        }
    }

    static Connection connect(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, int i2, int i3) throws IOException {
        return connect(keyPair, bArr, inetAddress, i, i2, i3, null);
    }

    static Connection connect(KeyPair keyPair, byte[] bArr, InetAddress inetAddress, int i, int i2, int i3, String str) throws IOException {
        Socket socket = new Socket();
        boolean z = false;
        try {
            socket.connect(new InetSocketAddress(inetAddress, i), i2);
            socket.setSoTimeout(i3);
            Client client = new Client(new BcTlsCrypto(new SecureRandom()), keyPair, bArr, str);
            TlsClientProtocol tlsClientProtocol = new TlsClientProtocol(socket.getInputStream(), socket.getOutputStream());
            tlsClientProtocol.connect(client);
            z = true;
            return new Connection(socket, tlsClientProtocol, client);
        } catch (Throwable th) {
            if (!z) {
                try {
                    socket.close();
                } catch (Exception e) {
                }
            }
            throw th;
        }
    }

    static final class Client extends DefaultTlsClient {
        private final String alpn;
        private final byte[] certDer;
        private volatile TlsClientContext context;
        private volatile byte[] exportedKeyMaterial;
        private final KeyPair keyPair;

        Client(BcTlsCrypto bcTlsCrypto, KeyPair keyPair, byte[] bArr, String str) {
            super(bcTlsCrypto);
            this.keyPair = keyPair;
            this.certDer = bArr;
            this.alpn = str;
        }

        protected Vector getProtocolNames() {
            if (this.alpn == null) {
                return super.getProtocolNames();
            }
            Vector vector = new Vector();
            vector.add(ProtocolName.asUtf8Encoding(this.alpn));
            return vector;
        }

        public void init(TlsClientContext tlsClientContext) {
            super.init(tlsClientContext);
            this.context = tlsClientContext;
        }

        byte[] exportedKeyMaterial() {
            return this.exportedKeyMaterial;
        }

        public void notifyHandshakeComplete() throws IOException {
            super.notifyHandshakeComplete();
            this.exportedKeyMaterial = this.context.exportKeyingMaterial("adb-label\u0000", (byte[]) null, 64);
        }

        protected ProtocolVersion[] getSupportedVersions() {
            return new ProtocolVersion[]{ProtocolVersion.TLSv13};
        }

        public TlsAuthentication getAuthentication() {
            return new TlsAuthentication() { // from class: app.control.launcher.AdbTls.Client.1
                public void notifyServerCertificate(TlsServerCertificate tlsServerCertificate) {
                    TlsCertificate[] certificateList;
                    if (tlsServerCertificate != null) {
                        try {
                            if (tlsServerCertificate.getCertificate() != null && (certificateList = tlsServerCertificate.getCertificate().getCertificateList()) != null && certificateList.length > 0) {
                                AdbKeyStore.lastPeerFingerprint = AdbKeyStore.fingerprint(certificateList[0].getEncoded());
                            }
                        } catch (Exception e) {
                        }
                    }
                }

                public TlsCredentials getClientCredentials(CertificateRequest certificateRequest) throws IOException {
                    BcTlsCrypto crypto = (BcTlsCrypto) Client.this.getCrypto();
                    AsymmetricKeyParameter asymmetricKeyParameterCreateKey = PrivateKeyFactory.createKey(Client.this.keyPair.getPrivate().getEncoded());
                    BcTlsCertificate bcTlsCertificate = new BcTlsCertificate(crypto, Client.this.certDer);
                    byte[] certificateRequestContext = certificateRequest == null ? null : certificateRequest.getCertificateRequestContext();
                    if (certificateRequestContext == null) {
                        certificateRequestContext = new byte[0];
                    }
                    return new BcDefaultTlsCredentialedSigner(new TlsCryptoParameters(Client.this.context), crypto, asymmetricKeyParameterCreateKey, new Certificate(certificateRequestContext, new CertificateEntry[]{new CertificateEntry(bcTlsCertificate, (Hashtable) null)}), SignatureAndHashAlgorithm.rsa_pss_rsae_sha256);
                }
            };
        }
    }
}
