package me.aap.fermata.assistant;

import java.util.Random;

/** Short bedtime tales written for this app, read by the phone's own voice without a network. */
public final class Tales {
	static final String[] ALL = {
			"Küçük Çam ve Rüzgâr. Ormanın kenarında küçücük bir çam yaşarmış. Büyük ağaçlar " +
					"gibi gökyüzüne değmek istermiş. Rüzgâr ona her sabah, acele etme, köklerini " +
					"büyüt demiş. Küçük çam sabırla köklerini büyütmüş. Bir kış büyük bir fırtına " +
					"çıkmış, ama küçük çam hiç devrilmemiş. Tavşanlar dallarının altına sığınmış. " +
					"Küçük çam o gün anlamış: güçlü olmak, önce sağlam durmaktır. İyi uykular.",
			"Ay'ı Arayan Kirpi. Minik bir kirpi, gölde gördüğü ayı evine götürmek istemiş. " +
					"Bir kova alıp suyu doldurmuş. Eve varınca kovada ay yokmuş. Başını kaldırmış, " +
					"ay gökyüzünden ona gülümsüyormuş. Annesi, bazı güzellikler alınmaz, birlikte " +
					"seyredilir demiş. Kirpi annesine sokulmuş ve ayı seyrederken uyuyakalmış.",
			"Yardımsever Karınca. Yağmurlu bir günde küçük bir karınca, yaprağın üstünde " +
					"kalan uğur böceğini görmüş. Korkma, birlikte geçeriz demiş. İnce bir dalı " +
					"köprü yapmış. Uğur böceği karşıya geçmiş. Ertesi gün karınca yolunu " +
					"kaybedince uğur böceği yukarıdan uçup ona yolu göstermiş. İyilik dönüp " +
					"dolaşıp yine bizi bulur. İyi uykular."};

	private Tales() {
	}

	public static String any(Random random) {
		return ALL[random.nextInt(ALL.length)];
	}
}
