package com.kaiec.juxbox.games.party

private val animals = commaList(
    "dog, cat, elephant, giraffe, monkey, penguin, kangaroo, crocodile, snake, frog, rabbit, lion, tiger, bear, " +
        "squirrel, cow, pig, horse, chicken, duck, owl, parrot, flamingo, dolphin, shark, whale, octopus, jellyfish, " +
        "seahorse, turtle, hedgehog, mole, bee, spider, butterfly, snail, ant, sloth, koala, " +
        "panda, rhino, hippo, zebra, camel, llama, raccoon, bat, stork, dinosaur, unicorn"
)

private val jobs = commaList(
    "doctor, teacher, police officer, firefighter, baker, chef, pilot, astronaut, vet, dentist, hairdresser, " +
        "farmer, gardener, waiter, bus driver, train driver, mechanic, painter, carpenter, builder, mail carrier, " +
        "cashier, singer, actor, magician, clown, detective, judge, inventor, photographer, zookeeper, " +
        "lifeguard, captain, soccer coach, garbage collector, conductor, diver, fisherman, chimney sweep, " +
        "newsreader, ballet dancer, bodyguard, beekeeper, janitor, park ranger"
)

private val food = commaList(
    "pizza, spaghetti, fries, hamburger, hot dog, taco, sausage, pretzel, popcorn, cotton candy, popsicle, " +
        "chocolate, gummy bears, lollipop, chewing gum, pancake, waffle, cake, muffin, cookie, banana, apple, " +
        "watermelon, pineapple, lemon, strawberry, grapes, coconut, carrot, broccoli, cucumber, onion, " +
        "potato, corn on the cob, fried egg, cheese, yogurt, cereal, toast, soup, sushi, fish sticks, milkshake, " +
        "hot chocolate, honey"
)

private val actions = commaList(
    "brushing your teeth, swimming, riding a bike, cooking, vacuuming, drying your hair, sleeping, snoring, " +
        "playing the guitar, playing the piano, dancing, jumping rope, fishing, chopping wood, cleaning windows, " +
        "unwrapping a present, making a pizza, walking the dog, building a snowman, skiing, horse riding, climbing, " +
        "eating ice cream, chopping onions, blowing up a balloon, baking a cake, driving a car, taking photos, " +
        "swinging, hanging up the laundry, watering flowers, mowing the lawn, doing magic, juggling, yawning, " +
        "sneezing, talking on the phone, shooting an arrow, surfing, ice skating, rowing, bowling, " +
        "jumping on a trampoline, painting, tying your shoes, eating spaghetti"
)

private val sports = commaList(
    "soccer, basketball, handball, volleyball, tennis, table tennis, badminton, golf, mini golf, ice hockey, " +
        "baseball, rugby, swimming, diving, surfing, sailing, rowing, canoeing, skiing, snowboarding, " +
        "ski jumping, figure skating, bobsledding, sledding, cycling, mountain biking, horse riding, gymnastics, " +
        "trampolining, high jump, long jump, marathon, hurdles, javelin, shot put, judo, karate, boxing, wrestling, " +
        "fencing, archery, climbing, bowling, darts, pool, skateboarding, yoga, weightlifting"
)

private val things = commaList(
    "umbrella, toothbrush, remote control, vacuum cleaner, fridge, washing machine, toaster, alarm clock, " +
        "flashlight, glasses, scissors, comb, hair dryer, mirror, candle, key, backpack, suitcase, teddy bear, " +
        "balloon, headphones, phone, laptop, TV, guitar, trumpet, drum, ladder, hammer, " +
        "screwdriver, broom, iron, pillow, hammock, trampoline, bike helmet, sunglasses, " +
        "gloves, hat, watering can, swing, magnifying glass, compass, dice, tent"
)

private val extra = commaList(
    "Santa Claus, Easter Bunny, tooth fairy, pirate, knight, princess, witch, ghost, vampire, dragon, robot, " +
        "alien, superhero, mermaid, giant, dwarf, snowman, rainbow, volcano, thunderstorm, " +
        "birthday, wedding, summer vacation, roller coaster, circus, fireworks, sandcastle, tree house, pillow fight, " +
        "snowball fight, treasure map, rocket, UFO, mummy, cowboy, ninja, Viking, pyramid, lighthouse, " +
        "castle, time machine, message in a bottle"
)

internal val CharadesDecksEn: List<CharadesDeck> = listOf(
    CharadesDeck("Animals", "🐘", animals),
    CharadesDeck("Jobs", "👷", jobs),
    CharadesDeck("Food", "🍔", food),
    CharadesDeck("Act it out", "🎭", actions),
    CharadesDeck("Sports", "🏀", sports),
    CharadesDeck("Things", "☂️", things),
    CharadesDeck("Mixed", "🎲", extra + animals + jobs + food + actions + sports + things),
)
