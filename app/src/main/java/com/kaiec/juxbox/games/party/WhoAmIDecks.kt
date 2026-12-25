package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.core.byLang

/** Fairy-tale, book, cartoon, film and game characters. */
private val whoFiguren = commaList(
    "Rotkäppchen, Hänsel, Gretel, Schneewittchen, Aschenputtel, Dornröschen, Rapunzel, Rumpelstilzchen, Frau Holle, " +
        "Der böse Wolf, Froschkönig, Pinocchio, Peter Pan, Kapitän Hook, Alice im Wunderland, Pippi Langstrumpf, " +
        "Michel aus Lönneberga, Räuber Hotzenplotz, Das Sams, Die kleine Hexe, Jim Knopf, Der Grüffelo, " +
        "Die kleine Raupe Nimmersatt, Pumuckl, Benjamin Blümchen, Bibi Blocksberg, Der kleine Maulwurf, Biene Maja, " +
        "Heidi, Wickie, Das Sandmännchen, Harry Potter, Hermine Granger, Ron Weasley, Hagrid, Dumbledore, " +
        "Lord Voldemort, Greg aus „Gregs Tagebuch“, Spongebob, Patrick Star, Elsa, Anna, Olaf, Simba, Nemo, Dorie, Shrek, " +
        "Buzz Lightyear, Woody, Lightning McQueen, Arielle, Mulan, Vaiana, Stitch, Micky Maus, Donald Duck, Goofy, " +
        "Dagobert Duck, Pikachu, Super Mario, Luigi, Prinzessin Peach, Yoshi, Sonic, Pac-Man, Bob der Baumeister, " +
        "Peppa Wutz, Feuerwehrmann Sam, Garfield, Snoopy, Asterix, Obelix, Lucky Luke, Spider-Man, Batman, Superman, " +
        "Wonder Woman, Hulk, Iron Man, Darth Vader, Yoda, Gollum, Gandalf, King Kong, Dracula, Frankensteins Monster, " +
        "Sherlock Holmes, Robin Hood, Tarzan, Mogli, Balu der Bär, Winnie Puuh, Der Grinch, Rudolph das Rentier, " +
        "Shaun das Schaf, Findus, Conni, Ein Minion, Scooby-Doo, Bugs Bunny, Homer Simpson, Bart Simpson, " +
        "Kermit der Frosch, Krümelmonster, Ernie, Bert, Jack Sparrow, Mary Poppins, Willy Wonka, Matilda, " +
        "Ladybug, Max und Moritz, Der kleine Prinz, Momo, Paddington, Tinker Bell, Aladdin, Dschinni, Nils Holgersson"
)

/** Famous people from history, science, art, music and sport. */
private val whoMenschen = commaList(
    "Albert Einstein, Christoph Kolumbus, Napoleon, Kleopatra, Julius Cäsar, Leonardo da Vinci, Mozart, " +
        "Ludwig van Beethoven, Johann Sebastian Bach, Johann Wolfgang von Goethe, Martin Luther, Martin Luther King, " +
        "Mahatma Gandhi, Nelson Mandela, Marie Curie, Isaac Newton, Galileo Galilei, Charles Darwin, Thomas Edison, " +
        "Neil Armstrong, Juri Gagarin, Amelia Earhart, Marco Polo, Karl der Große, Königin Elisabeth II., " +
        "Michael Jackson, Elvis Presley, Charlie Chaplin, Walt Disney, Steve Jobs, Anne Frank, Sophie Scholl, " +
        "Frida Kahlo, Pablo Picasso, Vincent van Gogh, Michelangelo, Wilhelm Tell, Alexander der Große, " +
        "Tutanchamun, Cristiano Ronaldo, Lionel Messi, Usain Bolt, Michael Schumacher, Dirk Nowitzki, Manuel Neuer, " +
        "Serena Williams, Roger Federer, Taylor Swift, Ed Sheeran, Billie Eilish, Helene Fischer, Angela Merkel, " +
        "Barack Obama, Greta Thunberg, Alexander Gerst, Die Brüder Grimm, Astrid Lindgren, Johannes Gutenberg, " +
        "Carl Benz, William Shakespeare, Muhammad Ali, Pelé, Mutter Teresa, Harry Houdini, Robert Koch, " +
        "Die Brüder Wright, Ludwig II., Kaiser Wilhelm"
)

/** Easier cards: roles, jobs and creatures. */
private val whoRollen = commaList(
    "Pirat, Ritter, Prinzessin, König, Königin, Hexe, Zauberer, Vampir, Gespenst, Astronaut, Feuerwehrmann, " +
        "Polizistin, Ärztin, Lehrer, Koch, Clown, Cowboy, Superheld, Detektiv, Meerjungfrau, Roboter, " +
        "Außerirdischer, Weihnachtsmann, Osterhase, Zahnfee, Ninja, Wikinger, Mumie, Zombie, Drache, Einhorn, Riese, " +
        "Zwerg, Fee, Schneemann, Schatzsucher, Kapitänin, Pilot, Tierpflegerin, Bäcker, Schornsteinfeger, Dinosaurier, " +
        "Yeti, Troll, Kobold"
)

internal val WhoAmIDecksDe: List<CharadesDeck> = listOf(
    CharadesDeck("Gemischt", "🎲", whoFiguren + whoMenschen + whoRollen),
    CharadesDeck("Figuren", "🧚", whoFiguren),
    CharadesDeck("Berühmte Menschen", "🌍", whoMenschen),
    CharadesDeck("Leicht: Rollen", "🧙", whoRollen),
)

internal val WhoAmIDecks get() = byLang(WhoAmIDecksDe, WhoAmIDecksEn)
