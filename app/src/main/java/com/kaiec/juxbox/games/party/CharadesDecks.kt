package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.core.byLang

internal class CharadesDeck(val name: String, val emoji: String, val terms: List<String>)

private val chTiere = commaList(
    "Hund, Katze, Elefant, Giraffe, Affe, Pinguin, Känguru, Krokodil, Schlange, Frosch, Hase, Löwe, Tiger, Bär, " +
        "Eichhörnchen, Kuh, Schwein, Pferd, Huhn, Ente, Eule, Papagei, Flamingo, Delfin, Hai, Wal, Krake, Qualle, " +
        "Seepferdchen, Schildkröte, Igel, Maulwurf, Biene, Spinne, Schmetterling, Schnecke, Ameise, Faultier, Koala, " +
        "Panda, Nashorn, Nilpferd, Zebra, Kamel, Lama, Waschbär, Fledermaus, Storch, Dinosaurier, Einhorn"
)

private val chBerufe = commaList(
    "Arzt, Lehrerin, Polizist, Feuerwehrfrau, Bäcker, Koch, Pilotin, Astronaut, Tierarzt, Zahnärztin, Friseur, " +
        "Bauer, Gärtnerin, Kellner, Busfahrerin, Lokführer, Mechaniker, Maler, Tischler, Bauarbeiter, Postbotin, " +
        "Kassiererin, Sänger, Schauspieler, Zauberer, Clown, Detektivin, Richter, Erfinder, Fotograf, Tierpflegerin, " +
        "Rettungsschwimmer, Kapitän, Fußballtrainer, Müllmann, Dirigent, Taucher, Fischer, Schornsteinfeger, " +
        "Nachrichtensprecherin, Ballerina, Bodyguard, Imker, Hausmeister, Förster"
)

private val chEssen = commaList(
    "Pizza, Spaghetti, Pommes, Hamburger, Hotdog, Döner, Bratwurst, Brezel, Popcorn, Zuckerwatte, Eis am Stiel, " +
        "Schokolade, Gummibärchen, Lolli, Kaugummi, Pfannkuchen, Waffel, Torte, Muffin, Keks, Banane, Apfel, " +
        "Wassermelone, Ananas, Zitrone, Erdbeere, Weintraube, Kokosnuss, Karotte, Brokkoli, Gurke, Zwiebel, " +
        "Kartoffel, Maiskolben, Spiegelei, Käse, Joghurt, Müsli, Toast, Suppe, Sushi, Fischstäbchen, Milchshake, " +
        "Kakao, Honig"
)

private val chPantomime = commaList(
    "Zähne putzen, Schwimmen, Fahrrad fahren, Kochen, Staubsaugen, Haare föhnen, Schlafen, Schnarchen, " +
        "Gitarre spielen, Klavier spielen, Tanzen, Seilspringen, Angeln, Holz hacken, Fenster putzen, " +
        "Geschenk auspacken, Pizza backen, Hund ausführen, Schneemann bauen, Skifahren, Reiten, Klettern, Eis essen, " +
        "Zwiebeln schneiden, Luftballon aufblasen, Kuchen backen, Auto fahren, Fotos machen, Schaukeln, " +
        "Wäsche aufhängen, Blumen gießen, Rasen mähen, Zaubern, Jonglieren, Gähnen, Niesen, Telefonieren, " +
        "Bogenschießen, Surfen, Schlittschuh laufen, Rudern, Bowling spielen, Trampolin springen, Malen, " +
        "Schuhe binden, Spaghetti essen"
)

private val chSport = commaList(
    "Fußball, Basketball, Handball, Volleyball, Tennis, Tischtennis, Badminton, Golf, Minigolf, Eishockey, " +
        "Baseball, Rugby, Schwimmen, Tauchen, Surfen, Segeln, Rudern, Kanufahren, Skifahren, Snowboarden, " +
        "Skispringen, Eiskunstlauf, Bobfahren, Rodeln, Radfahren, Mountainbiken, Reiten, Turnen, Trampolinspringen, " +
        "Hochsprung, Weitsprung, Marathon, Hürdenlauf, Speerwurf, Kugelstoßen, Judo, Karate, Boxen, Ringen, " +
        "Fechten, Bogenschießen, Klettern, Bowling, Darts, Billard, Skateboarden, Yoga, Gewichtheben"
)

private val chGegenstaende = commaList(
    "Regenschirm, Zahnbürste, Fernbedienung, Staubsauger, Kühlschrank, Waschmaschine, Toaster, Wecker, " +
        "Taschenlampe, Brille, Schere, Kamm, Föhn, Spiegel, Kerze, Schlüssel, Rucksack, Koffer, Teddybär, " +
        "Luftballon, Kopfhörer, Handy, Laptop, Fernseher, Gitarre, Trompete, Trommel, Leiter, Hammer, " +
        "Schraubenzieher, Besen, Bügeleisen, Kissen, Hängematte, Trampolin, Fahrradhelm, Sonnenbrille, " +
        "Handschuhe, Mütze, Gießkanne, Schaukel, Lupe, Kompass, Würfel, Zelt"
)

private val chExtra = commaList(
    "Weihnachtsmann, Osterhase, Zahnfee, Pirat, Ritter, Prinzessin, Hexe, Gespenst, Vampir, Drache, Roboter, " +
        "Außerirdischer, Superheld, Meerjungfrau, Riese, Zwerg, Schneemann, Regenbogen, Vulkan, Gewitter, " +
        "Geburtstag, Hochzeit, Ferien, Achterbahn, Zirkus, Feuerwerk, Sandburg, Baumhaus, Kissenschlacht, " +
        "Schneeballschlacht, Schatzkarte, Rakete, Ufo, Mumie, Cowboy, Ninja, Wikinger, Pyramide, Leuchtturm, " +
        "Ritterburg, Zeitmaschine, Flaschenpost"
)

internal val CharadesDecksDe: List<CharadesDeck> = listOf(
    CharadesDeck("Tiere", "🐘", chTiere),
    CharadesDeck("Berufe", "👷", chBerufe),
    CharadesDeck("Essen", "🍔", chEssen),
    CharadesDeck("Pantomime – Tätigkeiten", "🎭", chPantomime),
    CharadesDeck("Sport", "🏀", chSport),
    CharadesDeck("Gegenstände", "☂️", chGegenstaende),
    CharadesDeck("Gemischt", "🎲", chExtra + chTiere + chBerufe + chEssen + chPantomime + chSport + chGegenstaende),
)

internal val CharadesDecks get() = byLang(CharadesDecksDe, CharadesDecksEn)
