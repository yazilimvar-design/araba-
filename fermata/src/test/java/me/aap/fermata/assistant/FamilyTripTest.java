package me.aap.fermata.assistant;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.Random;

public class FamilyTripTest {
	@Test
	public void commands() {
		CarCommand c = CarCommand.parse("Spor salonu adresim Mamak 1. cadde olarak kaydet");
		assertEquals(CarCommand.Type.SAVE_PLACE, c.type);
		assertEquals("spor salonu", c.text);
		assertEquals("mamak 1 cadde", c.phone);
		assertEquals(CarCommand.Type.SET_HOME, CarCommand.parse("ev adresim X sokak kaydet").type);
		c = CarCommand.parse("450 kilometre yol masrafı");
		assertEquals(CarCommand.Type.TRIP_COST, c.type);
		assertEquals(450, c.value);
		assertEquals("200", CarCommand.parse("450 km yol masrafı otoyol 200 lira").text);
		assertEquals(CarCommand.Type.CHILD_MODE, CarCommand.parse("çocuk modu").type);
		assertEquals(CarCommand.Type.QUIZ, CarCommand.parse("bilgi yarışması başlat").type);
	}

	@Test
	public void places() {
		List<String> names = List.of(CarPlaces.HOME, CarPlaces.GYM, "annem");
		assertEquals(CarPlaces.GYM, CarPlaces.match("spor salonuna git", names));
		assertEquals("okul", CarPlaces.match("beni okula götür", List.of("okul")));
		assertNull(CarPlaces.match("spor haberlerini aç", names));
		String stored = CarPlaces.update("", "spor salonu", "A sokak");
		assertEquals("A sokak", CarPlaces.decode(stored).get("spor salonu"));
		assertTrue(CarPlaces.decode(CarPlaces.update(stored, "spor salonu", "")).isEmpty());
	}

	@Test
	public void tripCost() {
		assertEquals(6.5, TripCost.number("6,5"), 0);
		assertTrue(TripCost.number("abc") < 0);
		assertEquals(1370, TripCost.oneWay(450, 6, 40, 290), 0.001);
		String text = TripCost.describe(450, 6, 40, 290);
		assertTrue(text, text.contains("1370") && text.contains("2740"));
		assertNull(TripCost.describe(450, -1, 40, 0));
	}

	@Test
	public void quiz() {
		for (String[] q : Quiz.BANK) assertTrue(q[0], q[0].endsWith("?") && !q[1].isEmpty());
		assertTrue(Quiz.matches(List.of("Ankara'dır", "cevap ankara"), "ankara"));
		assertFalse(Quiz.matches(List.of("ayva"), "ay"));
		Quiz quiz = new Quiz(new Random(1), 0);
		assertNotNull(quiz.question());
		for (int i = 0; i < Quiz.ROUNDS; i++) {
			assertTrue(quiz.isActive(i));
			quiz.answer(List.of("geç"), i);
		}
		assertFalse(quiz.isActive(Quiz.ROUNDS));
		quiz = new Quiz(new Random(1), 0);
		assertFalse(quiz.isActive(Quiz.IDLE_MILLIS));
		assertTrue(quiz.answer(List.of("bitir"), 1).contains("bitti"));
	}
}
