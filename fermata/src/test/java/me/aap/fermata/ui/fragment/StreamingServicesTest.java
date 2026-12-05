package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;

public class StreamingServicesTest {
	@Test
	public void servicesUseHttpsAndDeclarePackageVisibility() throws IOException {
		Path manifest = Path.of("src/main/AndroidManifest.xml");
		if (!Files.exists(manifest)) manifest = Path.of("fermata").resolve(manifest);
		String xml = Files.readString(manifest);
		assertEquals(4, StreamingServices.ALL.size());
		for (StreamingServices.Service s : StreamingServices.ALL) {
			assertEquals("https", URI.create(s.url).getScheme());
			assertTrue(s.packageName, xml.contains("<package android:name=\"" + s.packageName + "\""));
		}
	}
}
