package com.supermanflight.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

/** Mensajes de la barra de acción con degradado de color y adornos. Los textos salen de los archivos de idioma. */
public final class FlightText {
	private FlightText() {}

	/** Vuelo activado: azul Superman -> dorado. */
	public static Component flightOn() {
		return banner("message.supermanflight.on", 0x00C8FF, 0xFFD84A, ChatFormatting.GOLD);
	}

	/** Vuelo desactivado: naranja suave -> gris azulado. */
	public static Component flightOff() {
		return banner("message.supermanflight.off", 0xFF9F5A, 0xB8C4D6, ChatFormatting.GRAY);
	}

	public static Component cannot() {
		return banner("message.supermanflight.cannot", 0xFF4D4D, 0xFF9E7A, ChatFormatting.RED);
	}

	public static Component brake() {
		return banner("message.supermanflight.brake", 0xFFF176, 0xFF8A3D, ChatFormatting.YELLOW);
	}

	public static Component slam() {
		return banner("message.supermanflight.slam", 0xFF5252, 0xFFD54F, ChatFormatting.GOLD);
	}

	private static Component banner(String translationKey, int from, int to, ChatFormatting symbolColor) {
		String text = Component.translatable(translationKey).getString();
		MutableComponent out = Component.empty();
		out.append(Component.literal("\u2726 ").withStyle(symbolColor));
		out.append(gradient(text, from, to));
		out.append(Component.literal(" \u2726").withStyle(symbolColor));
		return out;
	}

	/** Colorea cada letra con un degradado entre dos colores RGB, en negrita. */
	private static MutableComponent gradient(String text, int from, int to) {
		MutableComponent out = Component.empty();
		int last = Math.max(1, text.length() - 1);
		for (int i = 0; i < text.length(); i++) {
			float f = i / (float) last;
			int r = (int) Mth.lerp(f, (from >> 16) & 0xFF, (to >> 16) & 0xFF);
			int g = (int) Mth.lerp(f, (from >> 8) & 0xFF, (to >> 8) & 0xFF);
			int b = (int) Mth.lerp(f, from & 0xFF, to & 0xFF);
			int rgb = (r << 16) | (g << 8) | b;
			out.append(Component.literal(String.valueOf(text.charAt(i)))
				.withStyle(style -> style.withColor(TextColor.fromRgb(rgb)).withBold(true)));
		}
		return out;
	}
}
