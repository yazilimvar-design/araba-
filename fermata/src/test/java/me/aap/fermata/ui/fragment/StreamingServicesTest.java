package me.aap.fermata.ui.fragment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;

public class StreamingServicesTest {
	@Test
	public void remembersOnlyOrdinaryServicePages() {
		assertEquals("Netflix", StreamingServices.serviceOf("https://www.netflix.com/watch/1").name);
		assertEquals("TV+", StreamingServices.serviceOf("https://tvplus.com.tr/dizi/x").name);
		assertEquals("YouTube Music", StreamingServices.serviceOf("https://music.youtube.com/watch?v=x").name);
		assertEquals("Spotify", StreamingServices.serviceOf("https://open.spotify.com/track/1").name);
		assertNull(StreamingServices.serviceOf("https://www.youtube.com/watch?v=x"));
		assertNull(StreamingServices.serviceOf("https://accounts.spotify.com/login"));
		assertNull(StreamingServices.serviceOf("https://www.netflix.com/tr/login"));
		assertNull(StreamingServices.serviceOf("http://www.netflix.com/"));
		assertNull(StreamingServices.serviceOf("https://notnetflix.com/"));
	}

	@Test
	public void servicesUseHttpsAndDeclarePackageVisibility() throws IOException {
		Path manifest = Paths.get("src/main/AndroidManifest.xml");
		if (!Files.exists(manifest)) manifest = Paths.get("fermata").resolve(manifest);
		String xml = new String(Files.readAllBytes(manifest), StandardCharsets.UTF_8);
		assertEquals(4, StreamingServices.ALL.size());
		assertEquals(2, StreamingServices.MUSIC.size());
		assertFalse(StreamingServices.MUSIC.get(0).appFirst);
		assertTrue(StreamingServices.MUSIC.get(1).appFirst);
		java.util.List<StreamingServices.Service> all = new java.util.ArrayList<>(StreamingServices.ALL);
		all.addAll(StreamingServices.MUSIC);
		for (StreamingServices.Service s : all) {
			assertEquals("https", URI.create(s.url).getScheme());
			if (s.appFirst) assertTrue(s.packageName, xml.contains("<package android:name=\"" + s.packageName + "\""));
		}
	}
}
