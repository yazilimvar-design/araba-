package me.aap.fermata.assistant;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class VoskModelStoreTest {
	private static final String ABC =
			"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
	@Rule
	public final TemporaryFolder tmp = new TemporaryFolder();

	private static byte[] zip(String... names) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ZipOutputStream z = new ZipOutputStream(bytes)) {
			for (String n : names) {
				z.putNextEntry(new ZipEntry(n));
				z.write("abc".getBytes(UTF_8));
			}
		}
		return bytes.toByteArray();
	}

	@Test
	public void unpacksOnlyListedFilesWithMatchingChecksums() throws Exception {
		File target = tmp.newFolder("model");
		VoskModelStore.unpack(new ByteArrayInputStream(zip("top/a/b", "top/../../evil", "top/x")),
				target, Map.of("a/b", ABC));
		assertTrue(new File(target, "a/b").isFile());
		assertFalse(new File(target, "x").exists());
		assertFalse(new File(tmp.getRoot(), "evil").exists());
		assertThrows(IOException.class, () -> VoskModelStore.unpack(
				new ByteArrayInputStream(zip("top/a")), target, Map.of("a", ABC.replace('b', 'c'))));
		assertThrows(IOException.class, () -> VoskModelStore.unpack(
				new ByteArrayInputStream(zip("top/a")), target, Map.of("missing", ABC)));
	}

	@Test
	public void manifestRejectsEscapingPaths() throws Exception {
		assertTrue(VoskModelStore.manifest(new ByteArrayInputStream(
				(ABC + "  ivector/final.ie\n").getBytes(UTF_8))).containsKey("ivector/final.ie"));
		assertThrows(IOException.class, () -> VoskModelStore.manifest(
				new ByteArrayInputStream((ABC + "  ../x\n").getBytes(UTF_8))));
	}

	@Test
	public void findsWholeWordsInTheSymbolTable() throws Exception {
		byte[] table = {9, 9, 6, 0, 0, 0, 'k', 'a', 'n', 'k', 'a', 'm', 1};
		assertTrue(VoskModelStore.contains(new ByteArrayInputStream(table), "kankam"));
		assertFalse(VoskModelStore.contains(new ByteArrayInputStream(table), "kanka"));
	}
}
