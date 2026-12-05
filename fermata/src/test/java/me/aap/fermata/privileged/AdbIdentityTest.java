package me.aap.fermata.privileged;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.security.cert.X509Certificate;

public class AdbIdentityTest {
	@Rule public final TemporaryFolder folder = new TemporaryFolder();

	@Test
	public void createsASelfSignedCertificateOnceAndKeepsIt() throws Exception {
		File dir = new File(folder.getRoot(), "id");
		AdbIdentity first = AdbIdentity.load(dir);
		X509Certificate cert = (X509Certificate) first.certificate;
		cert.verify(cert.getPublicKey());
		cert.checkValidity();
		AdbIdentity again = AdbIdentity.load(dir);
		assertArrayEquals(first.key.getEncoded(), again.key.getEncoded());
		assertArrayEquals(cert.getEncoded(), again.certificate.getEncoded());
	}
}
