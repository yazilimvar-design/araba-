package me.aap.fermata.privileged;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;

/**
 * The key pair wireless debugging knows this app by, with the self signed certificate its TLS
 * handshake wants. Kept in the app's private storage (never backed up).
 */
final class AdbIdentity {
	/** OID 1.2.840.113549.1.1.11 (SHA256withRSA) with NULL parameters. */
	private static final byte[] SHA256_RSA = {0x30, 0x0d, 0x06, 0x09, 0x2a, (byte) 0x86, 0x48,
			(byte) 0x86, (byte) 0xf7, 0x0d, 0x01, 0x01, 0x0b, 0x05, 0x00};
	/** OID 2.5.4.3 (common name). */
	private static final byte[] COMMON_NAME = {0x06, 0x03, 0x55, 0x04, 0x03};

	final PrivateKey key;
	final Certificate certificate;

	private AdbIdentity(PrivateKey key, Certificate certificate) {
		this.key = key;
		this.certificate = certificate;
	}

	static synchronized AdbIdentity load(File dir) throws IOException, GeneralSecurityException {
		File keyFile = new File(dir, "key.pk8");
		File certFile = new File(dir, "cert.der");
		if (keyFile.isFile() && certFile.isFile()) {
			PrivateKey key = KeyFactory.getInstance("RSA")
					.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(keyFile.toPath())));
			return new AdbIdentity(key, parse(Files.readAllBytes(certFile.toPath())));
		}
		if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot store the key");
		KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
		generator.initialize(2048);
		KeyPair pair = generator.generateKeyPair();
		byte[] cert = selfSigned(pair);
		Files.write(keyFile.toPath(), pair.getPrivate().getEncoded());
		Files.write(certFile.toPath(), cert);
		return new AdbIdentity(pair.getPrivate(), parse(cert));
	}

	private static Certificate parse(byte[] der) throws GeneralSecurityException {
		return CertificateFactory.getInstance("X.509")
				.generateCertificate(new ByteArrayInputStream(der));
	}

	static byte[] selfSigned(KeyPair pair) throws GeneralSecurityException {
		byte[] name = der(0x30, der(0x31, der(0x30, COMMON_NAME,
				der(0x0c, "Boreal".getBytes(StandardCharsets.UTF_8)))));
		byte[] validity = der(0x30, der(0x17, ascii("200101000000Z")),
				der(0x17, ascii("491231235959Z")));
		byte[] body = der(0x30, der(0xa0, der(0x02, new byte[]{2})), der(0x02, new byte[]{1}),
				SHA256_RSA, name, validity, name, pair.getPublic().getEncoded());
		Signature signature = Signature.getInstance("SHA256withRSA");
		signature.initSign(pair.getPrivate());
		signature.update(body);
		return der(0x30, body, SHA256_RSA, der(0x03, new byte[]{0}, signature.sign()));
	}

	private static byte[] ascii(String s) {
		return s.getBytes(StandardCharsets.US_ASCII);
	}

	private static byte[] der(int tag, byte[]... parts) {
		int length = 0;
		for (byte[] p : parts) length += p.length;
		ByteArrayOutputStream out = new ByteArrayOutputStream(length + 4);
		out.write(tag);
		if (length < 0x80) {
			out.write(length);
		} else if (length < 0x100) {
			out.write(0x81);
			out.write(length);
		} else {
			out.write(0x82);
			out.write(length >> 8);
			out.write(length & 0xff);
		}
		for (byte[] p : parts) out.write(p, 0, p.length);
		return out.toByteArray();
	}
}
