package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.core.byLang

/** Easy-to-draw nouns for "Malen & Raten". */
internal val SketchWordsDe: List<String> = commaList(
    // Natur & Wetter
    "Haus, Baum, Sonne, Mond, Stern, Wolke, Regenbogen, Blume, Pilz, Kaktus, Tannenbaum, Blatt, Sonnenblume, Rose, " +
        "Berg, Vulkan, Insel, Blitz, Regen, Schneeflocke, Feuer, Welle, Schneemann, Kürbis, Nest, Spinnennetz, " +
        "Muschel, Sandburg, Palme, Apfelbaum, " +
        // Tiere
        "Hund, Katze, Maus, Fisch, Vogel, Schlange, Schnecke, Spinne, Biene, Schmetterling, Elefant, Giraffe, " +
        "Schwein, Kuh, Pferd, Hase, Igel, Frosch, Ente, Eule, Pinguin, Krokodil, Schildkröte, Hai, Wal, Krake, " +
        "Marienkäfer, Wurm, Dinosaurier, Einhorn, Qualle, Seestern, Fledermaus, Löwe, Affe, Krebs, " +
        // Essen
        "Apfel, Banane, Birne, Kirsche, Erdbeere, Ananas, Zitrone, Karotte, Pizza, Eis, Torte, Brezel, Spiegelei, " +
        "Käse, Hamburger, Lolli, Weintraube, Melone, Tomate, Popcorn, Pommes, Hotdog, Brot, Wurst, Keks, Donut, " +
        // Gegenstände
        "Tasse, Flasche, Gabel, Löffel, Teller, Topf, Kerze, Lampe, Glühbirne, Uhr, Wecker, Brille, Schere, Schlüssel, " +
        "Buch, Bleistift, Brief, Geschenk, Luftballon, Drachen, Krone, Hut, Mütze, Schal, Socke, Schuh, Stiefel, " +
        "Hose, T-Shirt, Kleid, Handschuh, Regenschirm, Koffer, Rucksack, Gitarre, Trommel, Glocke, Würfel, Kreisel, " +
        "Zahnbürste, Kamm, Handy, Fernseher, Computer, Kamera, Ampel, Anker, Hammer, Säge, Besen, Eimer, Schaufel, " +
        "Gießkanne, Leiter, Zelt, Zauberstab, Sanduhr, Pokal, Medaille, Schatztruhe, Fußball, Briefumschlag, " +
        // Körper
        "Herz, Auge, Nase, Mund, Ohr, Hand, Fuß, Zahn, Knochen, " +
        // Fantasie
        "Gespenst, Roboter, Monster, Meerjungfrau, Hexenbesen, Ufo, Planet, Rakete, " +
        // Gebäude & Möbel
        "Burg, Turm, Brücke, Zaun, Tür, Fenster, Bett, Stuhl, Tisch, Sofa, Badewanne, Toilette, Schaukel, Rutsche, " +
        "Leuchtturm, Kirche, Iglu, Pyramide, " +
        // Fahrzeuge
        "Auto, Fahrrad, Zug, Flugzeug, Schiff, Segelboot, Bus, Traktor, Hubschrauber, Heißluftballon, U-Boot, " +
        "Feuerwehrauto, Roller, Kran"
)

internal val SketchWords get() = byLang(SketchWordsDe, SketchWordsEn)
