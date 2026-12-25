package com.kaiec.juxbox.games.party

/** Fairy-tale, book, cartoon, film and game characters. */
private val characters = commaList(
    "Little Red Riding Hood, Hansel, Gretel, Snow White, Cinderella, Sleeping Beauty, Rapunzel, Rumpelstiltskin, " +
        "Goldilocks, The Big Bad Wolf, The Frog Prince, Pinocchio, Peter Pan, Captain Hook, Alice in Wonderland, " +
        "The Mad Hatter, Pippi Longstocking, Humpty Dumpty, The Gingerbread Man, Puss in Boots, The Gruffalo, " +
        "The Very Hungry Caterpillar, The Cat in the Hat, Maya the Bee, Heidi, The Sandman, " +
        "Harry Potter, Hermione Granger, Ron Weasley, Hagrid, Dumbledore, Lord Voldemort, " +
        "Greg from “Diary of a Wimpy Kid”, SpongeBob, Patrick Star, Elsa, Anna, Olaf, Simba, Nemo, Dory, Shrek, Donkey, " +
        "Buzz Lightyear, Woody, Lightning McQueen, Ariel, Mulan, Moana, Stitch, Mickey Mouse, Donald Duck, Goofy, " +
        "Scrooge McDuck, Pikachu, Super Mario, Luigi, Princess Peach, Yoshi, Sonic, Pac-Man, Bob the Builder, " +
        "Peppa Pig, Fireman Sam, Garfield, Snoopy, Charlie Brown, Asterix, Obelix, Spider-Man, Batman, Superman, " +
        "Wonder Woman, Hulk, Iron Man, Darth Vader, Yoda, Gollum, Gandalf, King Kong, Dracula, Frankenstein's monster, " +
        "Sherlock Holmes, Robin Hood, King Arthur, Merlin, Tarzan, Mowgli, Baloo, Winnie-the-Pooh, Eeyore, The Grinch, " +
        "Ebenezer Scrooge, Rudolph the Red-Nosed Reindeer, Shaun the Sheep, A Minion, Scooby-Doo, Bugs Bunny, " +
        "Homer Simpson, Bart Simpson, Kermit the Frog, Cookie Monster, Ernie, Bert, Jack Sparrow, Mary Poppins, " +
        "Willy Wonka, Matilda, Ladybug, The Little Prince, Paddington, Tinker Bell, Aladdin, The Genie, " +
        "Dorothy from “The Wizard of Oz”, The Tin Man, Percy Jackson, Zorro"
)

/** Famous people from history, science, art, music and sport. */
private val people = commaList(
    "Albert Einstein, Christopher Columbus, Napoleon, Cleopatra, Julius Caesar, Leonardo da Vinci, Mozart, " +
        "Ludwig van Beethoven, Johann Sebastian Bach, William Shakespeare, Martin Luther King, " +
        "Mahatma Gandhi, Nelson Mandela, Marie Curie, Isaac Newton, Galileo Galilei, Charles Darwin, Thomas Edison, " +
        "Alexander Graham Bell, Neil Armstrong, Yuri Gagarin, Amelia Earhart, Marco Polo, Queen Elizabeth II, " +
        "Queen Victoria, King Henry VIII, George Washington, Abraham Lincoln, Benjamin Franklin, Rosa Parks, " +
        "Michael Jackson, Elvis Presley, Charlie Chaplin, Walt Disney, Steve Jobs, Anne Frank, Joan of Arc, " +
        "Frida Kahlo, Pablo Picasso, Vincent van Gogh, Michelangelo, Alexander the Great, " +
        "Tutankhamun, Cristiano Ronaldo, Lionel Messi, Usain Bolt, Michael Jordan, David Beckham, " +
        "Serena Williams, Roger Federer, Simone Biles, Taylor Swift, Ed Sheeran, Billie Eilish, Beyoncé, Adele, " +
        "Barack Obama, Greta Thunberg, The Brothers Grimm, Hans Christian Andersen, Astrid Lindgren, Roald Dahl, " +
        "Agatha Christie, Muhammad Ali, Pelé, Mother Teresa, Harry Houdini, Florence Nightingale, " +
        "The Wright Brothers, Stephen Hawking, Jane Goodall"
)

/** Easier cards: roles, jobs and creatures. */
private val roles = commaList(
    "pirate, knight, princess, king, queen, witch, wizard, vampire, ghost, astronaut, firefighter, " +
        "police officer, doctor, teacher, chef, clown, cowboy, superhero, detective, mermaid, robot, " +
        "alien, Santa Claus, Easter Bunny, tooth fairy, ninja, Viking, mummy, zombie, dragon, unicorn, giant, " +
        "dwarf, fairy, snowman, treasure hunter, captain, pilot, zookeeper, baker, chimney sweep, dinosaur, " +
        "yeti, troll, goblin"
)

internal val WhoAmIDecksEn: List<CharadesDeck> = listOf(
    CharadesDeck("Mixed", "🎲", characters + people + roles),
    CharadesDeck("Characters", "🧚", characters),
    CharadesDeck("Famous people", "🌍", people),
    CharadesDeck("Easy: roles", "🧙", roles),
)
