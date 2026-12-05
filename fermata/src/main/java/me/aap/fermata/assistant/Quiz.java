package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** A short offline Turkish quiz answered by voice. Questions are written for this app. */
public final class Quiz {
	static final int ROUNDS = 10;
	/** An abandoned quiz must not swallow later commands. */
	static final long IDLE_MILLIS = 90_000L;
	static final String[][] BANK = {
			{"Türkiye'nin başkenti neresidir?", "ankara"},
			{"Bir yılda kaç ay vardır?", "on iki|12"},
			{"Bir haftada kaç gün vardır?", "yedi|7"},
			{"Dünyanın uydusunun adı nedir?", "ay"},
			{"Güneş sistemindeki en büyük gezegen hangisidir?", "jüpiter"},
			{"Güneşe en yakın gezegen hangisidir?", "merkür"},
			{"Kızıl gezegen olarak bilinen gezegen hangisidir?", "mars"},
			{"Nefes alırken vücudumuzun kullandığı gazın adı nedir?", "oksijen"},
			{"Arıların yaptığı tatlı besinin adı nedir?", "bal"},
			{"Yavrusuna kuzu denen hayvan hangisidir?", "koyun"},
			{"Dünyanın en uzun boylu hayvanı hangisidir?", "zürafa"},
			{"Karada yaşayan en büyük hayvan hangisidir?", "fil"},
			{"Bir üçgenin kaç kenarı vardır?", "üç|3"},
			{"Yedi çarpı sekiz kaç eder?", "elli altı|56"},
			{"Yüzün yarısı kaçtır?", "elli|50"},
			{"Dokuz kere dokuz kaç eder?", "seksen bir|81"},
			{"Bir saatte kaç dakika vardır?", "altmış|60"},
			{"Türkiye'nin en kalabalık şehri hangisidir?", "istanbul"},
			{"Peri bacalarıyla ünlü bölgemiz neresidir?", "kapadokya"},
			{"Beyaz travertenleriyle ünlü yerimiz neresidir?", "pamukkale"},
			{"Türkiye'nin en yüksek dağı hangisidir?", "ağrı|ağrı dağı"},
			{"Türkiye'nin yüz ölçümü en büyük gölü hangisidir?", "van|van gölü"},
			{"Çayıyla ünlü Karadeniz ilimiz hangisidir?", "rize"},
			{"Kayısısıyla ünlü ilimiz hangisidir?", "malatya"},
			{"Cumhuriyet hangi yıl ilan edildi?", "1923|bin dokuz yüz yirmi üç"},
			{"İstiklal Marşı'nın şairi kimdir?", "mehmet akif|mehmet akif ersoy"},
			{"İtalya'nın başkenti neresidir?", "roma"},
			{"Fransa'nın başkenti neresidir?", "paris"},
			{"Japonya'nın başkenti neresidir?", "tokyo"},
			{"Piramitleriyle ünlü Afrika ülkesi hangisidir?", "mısır"},
			{"Gökkuşağında kaç ana renk sayılır?", "yedi|7"},
			{"Sarı ile mavi karışınca hangi renk olur?", "yeşil"},
			{"Trafik ışığında dur anlamına gelen renk hangisidir?", "kırmızı"},
			{"İnsan vücudunda kanı pompalayan organ hangisidir?", "kalp"},
			{"Buz eriyince neye dönüşür?", "su|suya"},
			{"Bir futbol takımı sahada kaç oyuncuyla başlar?", "on bir|11"}
	};

	private final List<String[]> questions;
	private int index;
	private int score;
	private long touched;
	private boolean over;

	public Quiz(Random random, long now) {
		List<String[]> all = new ArrayList<>(Arrays.asList(BANK));
		Collections.shuffle(all, random);
		questions = all.subList(0, ROUNDS);
		touched = now;
	}

	public boolean isActive(long now) {
		return !over && (now - touched < IDLE_MILLIS);
	}

	public String question() {
		return "Soru " + (index + 1) + ": " + questions.get(index)[0];
	}

	/** Takes everything the recognizer heard and returns what to say next. */
	public String answer(List<String> heard, long now) {
		touched = now;
		String first = heard.isEmpty() ? "" : WakeWord.normalize(heard.get(0));
		if (first.matches("(?:yarışmayı |oyunu )?(?:bitir|kapat|dur|çık)|iptal|yeter")) {
			over = true;
			return "Yarışma bitti. Skorun " + index + " soruda " + score + ".";
		}
		if (first.matches("tekrar(?: et| söyle| sor)?")) return question();
		String answer = questions.get(index)[1];
		String shown = answer.split("\\|")[0];
		String result;
		if (matches(heard, answer)) {
			score++;
			result = "Doğru! ";
		} else if (first.matches("geç|pas|bilmiyorum")) {
			result = "Cevap: " + shown + ". ";
		} else {
			result = "Olmadı. Cevap: " + shown + ". ";
		}
		if (++index >= questions.size()) {
			over = true;
			return result + "Yarışma bitti. Skorun " + questions.size() + " soruda " + score + ".";
		}
		return result + "Skor " + score + ". " + question();
	}

	/** True when an accepted answer is heard as whole words. */
	static boolean matches(List<String> heard, @Nullable String accepted) {
		if (accepted == null) return false;
		for (String h : heard) {
			String spoken = ' ' + WakeWord.normalize(h) + ' ';
			for (String a : accepted.split("\\|")) {
				if (spoken.contains(' ' + a + ' ')) return true;
			}
		}
		return false;
	}
}
