package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.core.byLang

/** Word category for Imposter. */
internal class ImpCategory(val name: String, val emoji: String, val words: List<String>)

internal val ImposterCategoriesDe: List<ImpCategory> = listOf(
    ImpCategory(
        "Tiere", "🐾", commaList(
            "Hund, Katze, Maus, Pferd, Kuh, Schwein, Schaf, Ziege, Huhn, Ente, Hase, Elefant, Giraffe, Löwe, Tiger, " +
                "Affe, Zebra, Krokodil, Pinguin, Delfin, Hai, Wal, Bär, Fuchs, Wolf, Eichhörnchen, Igel, Frosch, " +
                "Schlange, Schildkröte, Eule, Papagei, Biene, Schmetterling, Marienkäfer, Känguru, Nilpferd, Kamel, " +
                "Spinne, Schnecke, Panda, Koala"
        ),
    ),
    ImpCategory(
        "Essen & Trinken", "🍕", commaList(
            "Pizza, Nudeln, Pommes, Hamburger, Bratwurst, Brot, Brezel, Käse, Butter, Müsli, Pfannkuchen, Waffel, " +
                "Kuchen, Eis, Schokolade, Gummibärchen, Popcorn, Apfel, Banane, Erdbeere, Wassermelone, Kirsche, " +
                "Möhre, Tomate, Gurke, Kartoffel, Reis, Suppe, Ei, Joghurt, Milch, Kakao, Apfelsaft, Limonade, Honig, " +
                "Marmelade, Salat, Fischstäbchen, Toast, Lebkuchen"
        ),
    ),
    ImpCategory(
        "Orte", "📍", commaList(
            "Schule, Kino, Schwimmbad, Strand, Zoo, Bahnhof, Flughafen, Krankenhaus, Supermarkt, Bäckerei, " +
                "Spielplatz, Bibliothek, Museum, Kirche, Bauernhof, Burg, Zirkus, Freizeitpark, Campingplatz, " +
                "Turnhalle, Restaurant, Hotel, Polizeiwache, Feuerwache, Zahnarztpraxis, Friseursalon, " +
                "Fußballstadion, Eisdiele, Kinderzimmer, Küche, Badezimmer, Keller, Dachboden, Garten, Weltraum, " +
                "Rathaus, Tankstelle, Eisbahn, Insel, Jahrmarkt"
        ),
    ),
    ImpCategory(
        "Berufe", "👩‍🚒", commaList(
            "Ärztin, Lehrer, Polizistin, Feuerwehrmann, Bäcker, Koch, Pilotin, Astronaut, Tierärztin, Zahnarzt, " +
                "Friseurin, Bauer, Gärtner, Fischer, Kellnerin, Busfahrer, Lokführer, Mechanikerin, Maler, Schreiner, " +
                "Elektriker, Bauarbeiter, Postbote, Verkäuferin, Sänger, Schauspielerin, Zauberer, Clown, Detektiv, " +
                "Richterin, Erfinder, Fotografin, Tierpfleger, Bibliothekarin, Krankenpfleger, Programmiererin, " +
                "Kapitän, Fußballprofi, Müllmann, Reporterin"
        ),
    ),
    ImpCategory(
        "Sport & Hobbys", "⚽", commaList(
            "Fußball, Basketball, Tennis, Tischtennis, Volleyball, Handball, Eishockey, Schwimmen, Radfahren, " +
                "Reiten, Turnen, Tanzen, Skifahren, Snowboarden, Schlittschuhlaufen, Skateboarden, Klettern, Judo, " +
                "Karate, Boxen, Golf, Minigolf, Bowling, Angeln, Surfen, Segeln, Malen, Basteln, Lesen, Singen, " +
                "Schach, Zaubern, Backen, Fotografieren, Trampolinspringen, Inlineskaten, Yoga, Joggen, Fechten, Rudern"
        ),
    ),
    ImpCategory(
        "Gegenstände", "🔑", commaList(
            "Schere, Regenschirm, Brille, Uhr, Schlüssel, Lampe, Spiegel, Kamm, Zahnbürste, Handtuch, Kissen, " +
                "Decke, Stuhl, Tisch, Sofa, Fernseher, Kühlschrank, Toaster, Kerze, Teller, Tasse, Gabel, Löffel, " +
                "Topf, Besen, Staubsauger, Waschmaschine, Bügeleisen, Teddybär, Ball, Puppe, Würfel, Luftballon, " +
                "Koffer, Rucksack, Geldbeutel, Handy, Kopfhörer, Fernbedienung, Wecker"
        ),
    ),
    ImpCategory(
        "Natur", "🌳", commaList(
            "Baum, Blume, Gras, Wald, Berg, Fluss, See, Meer, Wüste, Vulkan, Wasserfall, Höhle, Regenbogen, " +
                "Sonne, Mond, Stern, Wolke, Regen, Schnee, Gewitter, Blitz, Wind, Nebel, Eiszapfen, Stein, Sand, " +
                "Muschel, Pilz, Blatt, Kastanie, Tannenzapfen, Rose, Sonnenblume, Kaktus, Gänseblümchen, Löwenzahn, " +
                "Wiese, Hügel, Moos, Feder"
        ),
    ),
    ImpCategory(
        "Schule", "🎒", commaList(
            "Tafel, Kreide, Heft, Schulbuch, Bleistift, Radiergummi, Lineal, Spitzer, Füller, Federmäppchen, " +
                "Schulranzen, Kleber, Pausenbrot, Pause, Hausaufgaben, Zeugnis, Klassenarbeit, Lehrerzimmer, " +
                "Pausenhof, Schulbus, Stundenplan, Mathe, Deutschunterricht, Sportunterricht, Kunstunterricht, " +
                "Musikunterricht, Klassenfahrt, Schulglocke, Wandertag, Ferien, Hausmeister, Mensa, Atlas, Globus, " +
                "Taschenrechner, Wörterbuch, Zirkel, Klassenzimmer, Schultüte, Wasserfarben"
        ),
    ),
    ImpCategory(
        "Fahrzeuge", "🚗", commaList(
            "Auto, Bus, Zug, Flugzeug, Hubschrauber, Fahrrad, Motorrad, Roller, Schiff, Ruderboot, U-Boot, Rakete, " +
                "Traktor, Bagger, Kran, Lastwagen, Feuerwehrauto, Polizeiauto, Krankenwagen, Taxi, Straßenbahn, " +
                "U-Bahn, Seilbahn, Heißluftballon, Segelboot, Kanu, Wohnmobil, Müllauto, Schlitten, Kutsche, " +
                "Rennwagen, Mähdrescher, Gabelstapler, Fähre, Einrad, Dreirad, Kinderwagen, Wohnwagen, Zeppelin, " +
                "Monstertruck"
        ),
    ),
)

/** Stored in the settings, not shown: the choice "all categories". */
internal const val IMP_ALL = "Alle"

internal val ImposterCategories get() = byLang(ImposterCategoriesDe, ImposterCategoriesEn)
