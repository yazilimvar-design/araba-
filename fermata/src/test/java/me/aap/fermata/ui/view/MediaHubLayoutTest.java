package me.aap.fermata.ui.view;

import static org.junit.Assert.assertTrue;


import java.nio.file.Files;
import java.nio.file.Path;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.w3c.dom.Element;

/** Uses Android text metrics with the actual XML geometry; the unit suite does not bundle app resources. */
@RunWith(RobolectricTestRunner.class)
public class MediaHubLayoutTest {
	private static final String ANDROID = "http://schemas.android.com/apk/res/android";

	@Test
	public void tileIconNameAndSubtitleFitTheTileHeight() throws Exception {
		Path resources = repository().resolve("fermata/src/main/res");
		Element card = DocumentBuilderFactory.newInstance().newDocumentBuilder()
				.parse(resources.resolve("layout/dashboard_featured_item.xml").toFile()).getDocumentElement();
		Element icon = element(card, "dashboard_item_icon");
		Element title = element(card, "dashboard_item_title");
		Element subtitle = element(card, "dashboard_item_subtitle");
		float padding = dimension(resources, card.getAttribute("android:padding"));
		float height = dimension(resources, card.getAttribute("android:layout_height"));
		// One title line and one subtitle line, about 1.3 times their text size each.
		float occupied = 2 * padding +
				dimension(resources, icon.getAttribute("android:layout_height")) +
				1.3F * dimension(resources, title.getAttribute("android:textSize")) +
				1.3F * dimension(resources, subtitle.getAttribute("android:textSize"));
		assertTrue("Tile content needs " + occupied + "dp, available " + height,
				occupied <= height);
	}

	private static Element element(Element root, String id) {
		var children = root.getElementsByTagName("*");
		for (int i = 0; i < children.getLength(); i++) {
			Element child = (Element) children.item(i);
			if (("@+id/" + id).equals(child.getAttribute("android:id"))) return child;
		}
		throw new AssertionError("Missing " + id);
	}

	private static float dimension(Path resources, String value) throws Exception {
		if (value.startsWith("@dimen/")) {
			var document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
					.parse(resources.resolve("values/dimens.xml").toFile());
			var dimensions = document.getElementsByTagName("dimen");
			for (int i = 0; i < dimensions.getLength(); i++) {
				Element dimen = (Element) dimensions.item(i);
				if (value.substring(7).equals(dimen.getAttribute("name"))) {
					value = dimen.getTextContent();
					break;
				}
			}
		}
		return Float.parseFloat(value.replace("dp", "").replace("sp", ""));
	}

	private static Path repository() {
		Path path = Path.of(System.getProperty("user.dir")).toAbsolutePath();
		while (path != null) {
			if (Files.exists(path.resolve("settings.gradle"))) return path;
			path = path.getParent();
		}
		throw new AssertionError("Repository not found");
	}
}
