package me.aap.fermata.addon.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class WebResumePolicyTest {
	private static final String URL = "https://m.youtube.com/watch?v=abc&pp=1";

	@Test
	public void savesAndRestoresAfterReopening() {
		WebResumePolicy p = new WebResumePolicy("");
		p.observe(URL, 0, 600);
		p.observe(URL, 0, 600);
		p.observe(URL, 200, 600);
		WebResumePolicy again = new WebResumePolicy(p.encode());
		assertEquals(-1, again.observe(URL, 0, 600), 0);
		assertEquals(200, again.observe(URL, 1, 600), 0);
		assertEquals(-1, again.observe(URL, 201, 600), 0);
	}

	@Test
	public void leavesLiveShortAndPositionedVideosAlone() {
		WebResumePolicy p = new WebResumePolicy("yt:abc\t200\n");
		p.observe(URL, 0, -1);
		assertEquals(-1, p.observe(URL, 0, -1), 0);
		p = new WebResumePolicy("yt:abc\t200\n");
		p.observe(URL, 300, 600);
		assertEquals(-1, p.observe(URL, 300, 600), 0);
		p = new WebResumePolicy("");
		p.observe(URL, 40, 60);
		p.observe(URL, 40, 60);
		assertEquals("", p.encode());
	}

	@Test
	public void growingLengthIsLiveAndFinishedIsForgotten() {
		WebResumePolicy p = new WebResumePolicy("");
		p.observe(URL, 100, 600);
		p.observe(URL, 100, 600);
		p.observe(URL, 105, 605);
		assertEquals("", p.encode());
		p = new WebResumePolicy("yt:abc\t200\n");
		p.observe(URL, 590, 600);
		p.observe(URL, 590, 600);
		assertEquals("", p.encode());
	}

	@Test
	public void keysIgnoreServicesAndKeepVideoIdentity() {
		assertEquals("yt:abc", WebResumePolicy.key(URL));
		assertNull(WebResumePolicy.key("https://www.netflix.com/watch/1"));
		assertNull(WebResumePolicy.key("https://m.youtube.com/"));
		assertEquals("https://a.example/v?id=1", WebResumePolicy.key("https://a.example/v?id=1#t"));
	}
}
