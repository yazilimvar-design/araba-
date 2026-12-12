package me.aap.fermata.auto;

import org.junit.Test;
import org.w3c.dom.Element;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Path;
import static org.junit.Assert.*;

/** Verifies Android's discoverable launcher contract rather than service class names in UI. */
public class DemTvAutoEntryTest {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";

    @Test public void oneProjectionEntryAndOneMediaEntry() throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        var document = factory.newDocumentBuilder().parse(Path.of("src/auto/AndroidManifest.xml").toFile());
        var services = document.getElementsByTagName("service");
        int projectionEntries = 0;
        int mediaEntries = 0;
        boolean explicitPlaybackAvailable = false;
        for (int i = 0; i < services.getLength(); i++) {
            Element service = (Element) services.item(i);
            String name = service.getAttributeNS(ANDROID, "name");
            if (name.endsWith("AutoFermataMediaService")) {
                explicitPlaybackAvailable = !"false".equals(service.getAttributeNS(ANDROID, "enabled"));
            }
            var filters = service.getElementsByTagName("intent-filter");
            for (int j = 0; j < filters.getLength(); j++) {
                Element filter = (Element) filters.item(j);
                var categories = filter.getElementsByTagName("category");
                for (int k = 0; k < categories.getLength(); k++) {
                    Element category = (Element) categories.item(k);
                    if (category.getAttributeNS(ANDROID, "name").equals(
                            "com.google.android.gms.car.category.CATEGORY_PROJECTION")) {
                        projectionEntries++;
                        assertTrue(name.endsWith(".CarService"));
                    }
                }
                var actions = filter.getElementsByTagName("action");
                for (int k = 0; k < actions.getLength(); k++) {
                    if ("android.media.browse.MediaBrowserService".equals(
                            ((Element) actions.item(k)).getAttributeNS(ANDROID, "name"))) {
                        mediaEntries++;
                        assertTrue(name.endsWith("AutoFermataMediaService"));
                    }
                }
            }
        }
        assertEquals(1, projectionEntries);
        assertEquals("Android Auto lists media apps through one MediaBrowserService", 1, mediaEntries);
        assertTrue("Media playback must remain explicitly bindable", explicitPlaybackAvailable);
    }
}
