package com.supermanflight;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

/**
 * Libro de guía que recibe cada jugador al entrar por primera vez a un mundo.
 * Página 1: créditos en español (con la aclaración entre paréntesis). Página 2: lo mismo en inglés.
 * Después: guía SOLO en español y guía SOLO en inglés.
 */
public final class GuideBook {
	private GuideBook() {}

	public static final String AUTHOR = "StrixMc";

	public static ItemStack create() {
		List<Filterable<Component>> pages = new ArrayList<>();

		// ------------------------------------------------------------ Créditos
		add(pages,
			note("(Este mod fue hecho con ayuda de Claude; no s\u00e9 programar lol, pero igual quise traerles un mod: \u00a1mi primer mod! xd)\n\n"),
			title("SUPERMAN FLIGHT\n"),
			text("Mod creado por\n"),
			credit("StrixMc\n\n"),
			note("La gu\u00eda en espa\u00f1ol est\u00e1 en las p\u00e1ginas 3 a 7. La versi\u00f3n en ingl\u00e9s empieza en la p\u00e1gina 2 (gu\u00eda en ingl\u00e9s: p\u00e1ginas 8 a 12)."));
		add(pages,
			note("(This mod was made with Claude's help; I can't code lol, but I still wanted to bring you a mod: my first mod! xd)\n\n"),
			title("SUPERMAN FLIGHT\n"),
			text("Mod created by\n"),
			credit("StrixMc\n\n"),
			note("The English guide is on pages 8 to 12. The Spanish version starts on page 1 (Spanish guide: pages 3 to 7)."));

		// ------------------------------------------------------------ ESPA\u00d1OL
		add(pages,
			title("C\u00d3MO VOLAR\n\n"),
			text("Pulsa "), key("G"), text(" para activar o desactivar el vuelo.\n\n"),
			text("Desde el suelo despegas solo. Al volar la c\u00e1mara pasa a tercera persona, y al aterrizar vuelve a la vista que ten\u00edas."));
		add(pages,
			title("CONTROLES\n"),
			key("W"), text(": avanzar hacia donde miras\n"),
			key("Ctrl + W"), text(": impulso\n"),
			key("S"), text(": frenar\n"),
			key("Espacio"), text(": subir\n"),
			key("Shift"), text(": bajar\n"),
			text("Si sueltas todo, sigues por inercia y acabas flotando quieto."));
		add(pages,
			title("SUPERS\u00d3NICO\n\n"),
			text("Mant\u00e9n "), key("Ctrl + W"), text(" hasta la velocidad m\u00e1xima: la c\u00e1mara tiembla un poco, suena el estampido s\u00f3nico y dejas una estela de energ\u00eda.\n\n"),
			text("Sigues controlando la direcci\u00f3n con la mirada."));
		add(pages,
			title("FRENADO EN SECO Y ATERRIZAJE HEROICO\n"),
			text("Pulsa "), key("X"), text(" en pleno vuelo: frenas en seco.\n"),
			text("Pulsa "), key("X"), text(" otra vez, ya parado: te lanzas en picada y aterrizas con impacto.\n"),
			key("Espacio"), text(" cancela la picada. No recibes da\u00f1o de ca\u00edda."));
		add(pages,
			title("NOTAS\n\n"),
			text("\u2022 En servidores hace falta allow-flight=true en server.properties.\n"),
			text("\u2022 Los dem\u00e1s jugadores ver\u00e1n tu postura de vuelo si tienen el mod.\n"),
			text("\u2022 Cambia las teclas en Opciones > Controles > Superman Flight."));

		// ------------------------------------------------------------ ENGLISH
		add(pages,
			title("HOW TO FLY\n\n"),
			text("Press "), key("G"), text(" to toggle flight on or off.\n\n"),
			text("You take off by yourself from the ground. While flying the camera switches to third person, and when you land it goes back to the view you had."));
		add(pages,
			title("CONTROLS\n"),
			key("W"), text(": move where you look\n"),
			key("Ctrl + W"), text(": boost\n"),
			key("S"), text(": brake\n"),
			key("Space"), text(": go up\n"),
			key("Shift"), text(": go down\n"),
			text("Let go of everything and you keep drifting, then end up hovering still."));
		add(pages,
			title("SUPERSONIC\n\n"),
			text("Hold "), key("Ctrl + W"), text(" until top speed: the camera shakes slightly, a sonic boom rings out and you leave an energy trail.\n\n"),
			text("You still steer with your gaze."));
		add(pages,
			title("EMERGENCY BRAKE & HEROIC LANDING\n"),
			text("Press "), key("X"), text(" while flying: you stop dead.\n"),
			text("Press "), key("X"), text(" again once stopped: you dive and land with an impact.\n"),
			key("Space"), text(" cancels the dive. No fall damage."));
		add(pages,
			title("NOTES\n\n"),
			text("\u2022 On servers you need allow-flight=true in server.properties.\n"),
			text("\u2022 Other players will see your flight pose if they have the mod.\n"),
			text("\u2022 Change the keys in Options > Controls > Superman Flight."));

		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT,
			new WrittenBookContent(Filterable.passThrough("Superman Flight - Gu\u00eda / Guide"), AUTHOR, 0, pages, true));
		return book;
	}

	private static void add(List<Filterable<Component>> pages, Component... parts) {
		MutableComponent page = Component.empty();
		for (Component part : parts) {
			page.append(part);
		}
		Component finished = page;
		pages.add(Filterable.passThrough(finished));
	}

	private static MutableComponent title(String s) {
		return Component.literal(s).withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.BOLD);
	}

	private static MutableComponent text(String s) {
		return Component.literal(s).withStyle(ChatFormatting.BLACK);
	}

	private static MutableComponent key(String s) {
		return Component.literal(s).withStyle(ChatFormatting.DARK_BLUE, ChatFormatting.BOLD);
	}

	private static MutableComponent credit(String s) {
		return Component.literal(s).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
	}

	private static MutableComponent note(String s) {
		return Component.literal(s).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
	}
}
