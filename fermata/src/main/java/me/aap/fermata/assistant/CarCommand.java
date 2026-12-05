package me.aap.fermata.assistant;

import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Offline Turkish phrases for the car features around the media commands. Patterns are whole
 * sentences, so that anything else still reaches the media grammar unchanged.
 */
public final class CarCommand {
	public enum Type {
		NAVIGATE, NAVIGATE_HOME, NAVIGATE_WORK, NEARBY, SET_HOME, SET_WORK, WEATHER, SET_CITY,
		DIAL_NUMBER, DIAL_NAME, OPEN_DIALER, SAVE_CONTACT, PARK_SAVE, PARK_ASK, PARK_CLEAR,
		NOTE_ADD, NOTE_READ, NOTE_CLEAR, TIMER, ALARM, BRIEFING, TIME, DATE, CAR_CONTROL,
		SAVE_PLACE, TRIP_COST, CHILD_MODE, QUIZ
	}

	private static final Locale TR = Locale.forLanguageTag("tr");

	public final Type type;
	/** Destination, place, name, note or label; "" when there is none. */
	public final String text;
	/** The number to dial or save; "" when there is none. */
	public final String phone;
	/** Timer seconds, or alarm minute of the day. */
	public final int value;
	/** "yarın" for weather and alarms; "telefonla" for calls by name. */
	public final boolean flag;

	private CarCommand(Type type, String text, String phone, int value, boolean flag) {
		this.type = type;
		this.text = (text == null) ? "" : text.trim();
		this.phone = phone;
		this.value = value;
		this.flag = flag;
	}

	private static CarCommand of(Type type) {
		return new CarCommand(type, "", "", 0, false);
	}

	private static CarCommand of(Type type, String text) {
		return new CarCommand(type, text, "", 0, false);
	}

	/** Turkish lower case; apostrophe case endings and sentence punctuation removed. */
	static String clean(String phrase) {
		String t = phrase.toLowerCase(TR).replace('’', '\'')
				.replaceAll("'[a-zçğıöşü]{1,5}(?=\\s|$|[,.!?])", "")
				.replaceAll("[,!?;\"“”()]|[.:](?=\\s|$)", " ").replaceAll("\\s+", " ").trim();
		return t.replaceAll("^(?:(?:lütfen|hadi|bana|bi) )+", "").replaceAll("(?: lütfen)+$", "");
	}

	private static final Pattern CONTROL = Pattern.compile(
			"^(?:arabanın |aracın )?(?:klima(?:yı|sını)?|cam(?:ı|ları)|silecek(?:leri)?|far(?:ları)?|" +
					"kapı(?:yı|ları)|bagajı|sunroofu?|koltuk ısıtma(?:yı|sını)?|motoru) " +
					"(?:\\S+ )?(?:aç|kapat|çalıştır|durdur|kilitle|indir|kaldır|artır|azalt|yak|söndür)\\S*$");
	private static final String GO = "(?: (?:git|gidelim|götür|götür beni|dön|dönelim|sür|" +
			"yol tarifi(?: ver| al| aç)?|navigasyon(?: başlat| aç)?))";
	private static final Pattern HOME = Pattern.compile("^(?:beni )?(?:eve|evime)" + GO + "$");
	private static final Pattern WORK =
			Pattern.compile("^(?:beni )?(?:işe|işime|iş yerine|işyerine)" + GO + "$");
	private static final Pattern SET_PLACE = Pattern.compile(
			"^(ev|iş) adresim(?:i)? (.+?)(?: olarak)? (?:kaydet|ayarla)$");
	private static final Pattern SAVE_PLACE = Pattern.compile(
			"^(.{2,30}?) adres(?:im|imi|i|ini) (.+?)(?: olarak)? (?:kaydet|ekle|ayarla)$");
	private static final Pattern TRIP = Pattern.compile(
			"^([0-9]{1,4}) ?(?:km|kilometre(?:lik)?)(?: (?:yol(?:un)?|yakıt))* " +
					"(?:masrafı|maliyeti|parası)(?:nı)?(?: (?:ne kadar|hesapla|söyle|nedir|kaç))?" +
					"(?: (?:otoyol|köprü|geçiş)(?: ücreti)? ([0-9]{1,5})(?: (?:lira|tl))?)?$");
	private static final Pattern CHILD =
			Pattern.compile("^çocuk modu(?:nu)?(?: (?:aç|başlat))?$");
	private static final Pattern QUIZ = Pattern.compile(
			"^(?:sesli )?(?:bilgi )?yarışma(?:sı|sını|yı)?(?: (?:başlat|aç|yap|yapalım|oynayalım))?$");
	private static final Pattern SET_CITY = Pattern.compile(
			"^(?:şehrim(?:i)?|hava durumu şehr(?:i|imi)) (.+?)(?: olarak)?(?: (?:kaydet|ayarla|yap))?$");
	private static final Pattern MAPS =
			Pattern.compile("^(?:navigasyonu?|harita(?:yı|lar|ları)?)(?: (?:aç|başlat))?$");
	private static final Pattern[] NAVIGATE = {
			Pattern.compile("^(.+?)(?: için)? yol tarifi(?: (?:ver|al|aç|göster))?$"),
			Pattern.compile("^(.+?) navigasyon(?: (?:başlat|aç|kur))?$"),
			Pattern.compile("^(?:navigasyon|yol tarifi) (.+?)(?: (?:ver|aç|başlat))?$"),
			Pattern.compile("^beni (.+?) götür$"),
			Pattern.compile("^(.+?) götür beni$")};
	private static final String PLACE = "(nöbetçi eczane|eczane|benzinlik|benzin istasyonu|" +
			"akaryakıt istasyonu|petrol istasyonu|şarj istasyonu|otopark|park yeri|hastane|acil servis|" +
			"market|restoran|lokanta|atm|lastikçi|oto servis)";
	private static final Pattern NEARBY = Pattern.compile(
			"^(?:(en yakın|yakındaki|yakınımdaki|yakınlarda(?:ki)?|yakında)(?: bir)? )?" + PLACE +
					"(?:yi|ye|yı|ya|i|e|ı|a|ğe|ği)?(?: (ara|bul|göster|nerede|var mı|götür|git|lazım))?$");
	private static final Pattern FUEL = Pattern.compile("^(?:benzin(?:im)?|yakıt(?:ım)?|mazot(?:um)?) " +
			"(?:bitiyor|bitti|azaldı|almam lazım|lazım)$");
	private static final Pattern WEATHER = Pattern.compile(
			"^(?:(bugün|yarın|şu an|şu anda|gün içinde) )?(?:(.+?) )??(?:(yarın|bugün) )?" +
					"(?:hava(?: durumu)?(?:nu)?(?: (?:nasıl(?: olacak)?|ne(?: durumda)?|nedir|söyle|kaç derece))?" +
					"|yağmur (?:yağacak mı|var mı)|hava kaç derece)$");
	private static final Pattern SAVE_CONTACT = Pattern.compile(
			"^(.+?) (?:numarası|numarasını|telefonu|telefon numarası) (\\+?[0-9][0-9 ]{5,}[0-9])" +
					"(?: olarak)? (?:kaydet|ekle)$");
	private static final Pattern DIAL_NUMBER = Pattern.compile(
			"^(\\+?[0-9][0-9 ]{1,}[0-9])(?: numarasını| numaralı telefonu| nolu telefonu)? ara$");
	private static final Pattern DIALER = Pattern.compile(
			"^(?:arama yap|telefon et|arama ekranını aç|çeviriciyi aç|numara çevir)$");
	private static final Pattern DIAL_NAME = Pattern.compile("^(.+?) (telefonla )?ara$");
	private static final Pattern PARK_SAVE = Pattern.compile(
			"^(?:(?:arabayı|aracı) )?(?:(.+?) )??park ettim(?: (.+))?$|" +
					"^park yerimi (?:kaydet|hatırla)(?: (.+))?$");
	private static final Pattern PARK_ASK = Pattern.compile(
			"^(?:arabam|aracım) nerede$|^(?:arabayı|aracı) nereye park ettim$|" +
					"^nereye park ettim$|^park yerim(?:i söyle| nerede| neresi)?$");
	private static final Pattern PARK_CLEAR = Pattern.compile("^park yerimi (?:sil|unut)$");
	private static final Pattern NOTE_ADD =
			Pattern.compile("^(?:bir |şunu )?(?:not al|not et|not kaydet)(?:[: ]+(.+))?$");
	private static final Pattern NOTE_READ =
			Pattern.compile("^(?:notlarım(?:ı)?|notları)(?: (?:oku|göster|söyle|neler))?$");
	private static final Pattern NOTE_CLEAR =
			Pattern.compile("^(?:notlarımı|notları|tüm notları) (?:sil|temizle)$");
	private static final String NUMBER = "([0-9]{1,3}|yarım|(?:on|yirmi|otuz|kırk|elli)" +
			"(?: (?:bir|iki|üç|dört|beş|altı|yedi|sekiz|dokuz))?|bir|iki|üç|dört|beş|altı|yedi|sekiz|dokuz)";
	private static final Pattern REMIND_IN = Pattern.compile(
			"^" + NUMBER + " (saniye|dakika|saat) sonra(?: (?:bana|beni))?(?: (.+?))? " +
					"(?:hatırlat|uyar|haber ver)(?: (.+))?$");
	private static final Pattern TIMER = Pattern.compile(
			"^" + NUMBER + " (saniye|dakika|saat)(?:lık|lik)? (?:zamanlayıcı|sayaç|geri sayım) " +
					"(?:kur|başlat|aç)$");
	private static final Pattern ALARM = Pattern.compile(
			"^(yarın )?saat ([0-9]{1,2})(?:[:.]([0-9]{2})| (buçuk))?(?:d[ae]|t[ae]|y[ae])?" +
					"(?: (?:bana|beni|için))?(?: (.+?))? (?:hatırlat|uyar|uyandır|alarm kur|alarm)(?: (.+))?$");
	private static final Pattern BRIEFING = Pattern.compile(
			"^(?:günlük )?(?:brifing|özet)(?: (?:ver|oku|geç))?$|^günün özeti(?:ni (?:ver|oku|söyle))?$");
	private static final Pattern TIME = Pattern.compile("^saat kaç(?: oldu)?$");
	private static final Pattern DATE = Pattern.compile(
			"^(?:bugün günlerden ne|bugün ayın kaçı|bugünün tarihi(?: ne| nedir)?|tarih ne)$");

	@Nullable
	public static CarCommand parse(@Nullable String phrase) {
		if (phrase == null) return null;
		String t = clean(phrase);
		if (t.isEmpty()) return null;
		Matcher m;

		if (CONTROL.matcher(t).matches()) return of(Type.CAR_CONTROL);
		// Notes and reminders first: their free text may contain any other phrase.
		if ((m = NOTE_ADD.matcher(t)).matches()) return of(Type.NOTE_ADD, m.group(1));
		if ((m = REMIND_IN.matcher(t)).matches()) {
			int seconds = seconds(m.group(1), m.group(2));
			if ((seconds <= 0) || (seconds > 86400)) return null;
			return new CarCommand(Type.TIMER, join(m.group(3), m.group(4)), "", seconds, false);
		}
		if ((m = TIMER.matcher(t)).matches()) {
			int seconds = seconds(m.group(1), m.group(2));
			if ((seconds <= 0) || (seconds > 86400)) return null;
			return new CarCommand(Type.TIMER, "", "", seconds, false);
		}
		if ((m = ALARM.matcher(t)).matches()) {
			int hour = Integer.parseInt(m.group(2));
			int minute = (m.group(3) != null) ? Integer.parseInt(m.group(3)) :
					(m.group(4) != null) ? 30 : 0;
			if ((hour > 23) || (minute > 59)) return null;
			return new CarCommand(Type.ALARM, join(m.group(5), m.group(6)), "", hour * 60 + minute,
					m.group(1) != null);
		}
		if (NOTE_READ.matcher(t).matches()) return of(Type.NOTE_READ);
		if (NOTE_CLEAR.matcher(t).matches()) return of(Type.NOTE_CLEAR);
		if (PARK_CLEAR.matcher(t).matches()) return of(Type.PARK_CLEAR);
		if (PARK_ASK.matcher(t).matches()) return of(Type.PARK_ASK);
		if ((m = PARK_SAVE.matcher(t)).matches()) {
			String where = join(m.group(1), join(m.group(2), m.group(3)));
			return of(Type.PARK_SAVE, where.replaceAll("^buraya ?", ""));
		}
		if ((m = SET_PLACE.matcher(t)).matches()) {
			return of("ev".equals(m.group(1)) ? Type.SET_HOME : Type.SET_WORK, m.group(2));
		}
		if ((m = SAVE_PLACE.matcher(t)).matches()) {
			return new CarCommand(Type.SAVE_PLACE, m.group(1), m.group(2), 0, false);
		}
		if ((m = TRIP.matcher(t)).matches()) {
			return new CarCommand(Type.TRIP_COST, (m.group(2) == null) ? "0" : m.group(2), "",
					Integer.parseInt(m.group(1)), false);
		}
		if (CHILD.matcher(t).matches()) return of(Type.CHILD_MODE);
		if (QUIZ.matcher(t).matches()) return of(Type.QUIZ);
		if ((m = SET_CITY.matcher(t)).matches()) return of(Type.SET_CITY, m.group(1));
		if (HOME.matcher(t).matches()) return of(Type.NAVIGATE_HOME);
		if (WORK.matcher(t).matches()) return of(Type.NAVIGATE_WORK);
		if (FUEL.matcher(t).matches()) return of(Type.NEARBY, "benzin istasyonu");
		if (((m = NEARBY.matcher(t)).matches()) && ((m.group(1) != null) || (m.group(3) != null))) {
			return of(Type.NEARBY, m.group(2));
		}
		if (MAPS.matcher(t).matches()) return of(Type.NAVIGATE);
		for (Pattern p : NAVIGATE) {
			if ((m = p.matcher(t)).matches()) return of(Type.NAVIGATE, m.group(1));
		}
		if ((m = WEATHER.matcher(t)).matches()) {
			String city = (m.group(2) == null) ? "" : m.group(2);
			// "internette hava durumu" asks for a web search, not for this.
			if (city.matches("(?:internet|youtube|google|radyo|tv).*")) return null;
			boolean tomorrow = "yarın".equals(m.group(1)) || "yarın".equals(m.group(3));
			return new CarCommand(Type.WEATHER, city, "", 0, tomorrow);
		}
		if ((m = SAVE_CONTACT.matcher(t)).matches()) {
			return new CarCommand(Type.SAVE_CONTACT, owner(m.group(1)), digits(m.group(2)), 0, false);
		}
		if ((m = DIAL_NUMBER.matcher(t)).matches()) {
			return new CarCommand(Type.DIAL_NUMBER, "", digits(m.group(1)), 0, false);
		}
		if (DIALER.matcher(t).matches()) return of(Type.OPEN_DIALER);
		if (TIME.matcher(t).matches()) return of(Type.TIME);
		if (DATE.matcher(t).matches()) return of(Type.DATE);
		if (BRIEFING.matcher(t).matches()) return of(Type.BRIEFING);
		// "X ara" is also a media search: the caller uses this only for saved names or "telefonla".
		if (((m = DIAL_NAME.matcher(t)).matches()) &&
				!m.group(1).matches("(?:internet|youtube|google|radyo|tv|televizyon|podcast).*")) {
			return new CarCommand(Type.DIAL_NAME, m.group(1), "", 0, m.group(2) != null);
		}
		return null;
	}

	private static String join(@Nullable String a, @Nullable String b) {
		if (a == null) return (b == null) ? "" : b;
		if ((b == null) || b.isEmpty()) return a;
		return a.isEmpty() ? b : a + ' ' + b;
	}

	private static String digits(String number) {
		return number.replace(" ", "");
	}

	/** "annemin" → "annem": the genitive before "numarası". */
	private static String owner(String name) {
		return name.replaceAll("(?<=\\S{2})(?:n[ıiuü]n|[ıiuü]n)$", "");
	}

	private static int seconds(String number, String unit) {
		int scale = unit.equals("saat") ? 3600 : unit.equals("dakika") ? 60 : 1;
		if (number.equals("yarım")) return scale / 2;
		if (Character.isDigit(number.charAt(0))) return Integer.parseInt(number) * scale;
		int n = 0;
		for (String w : number.split(" ")) {
			n += switch (w) {
				case "bir" -> 1;
				case "iki" -> 2;
				case "üç" -> 3;
				case "dört" -> 4;
				case "beş" -> 5;
				case "altı" -> 6;
				case "yedi" -> 7;
				case "sekiz" -> 8;
				case "dokuz" -> 9;
				case "on" -> 10;
				case "yirmi" -> 20;
				case "otuz" -> 30;
				case "kırk" -> 40;
				case "elli" -> 50;
				default -> 0;
			};
		}
		return n * scale;
	}
}
