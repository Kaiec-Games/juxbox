package com.kaiec.juxbox.games.party

import com.kaiec.juxbox.core.byLang

/** Letters weighted by how easy they are in German; C, Q, X, Y, J, V are left out. */
internal const val LETTERS_DE =
    "AAAA" + "BBBB" + "DDD" + "EEE" + "FFFF" + "GGGG" + "HHHH" + "II" + "KKKK" + "LLL" + "MMMM" + "NN" +
        "OO" + "PPP" + "RRR" + "SSSSS" + "TTTT" + "U" + "WWW" + "Z"

/** The same for English; K, Q, U, V, X, Y, Z are left out. */
internal const val LETTERS_EN =
    "AAA" + "BBBBB" + "CCCCC" + "DDD" + "EE" + "FFFF" + "GGG" + "HHHH" + "I" + "J" + "LLL" + "MMMM" + "NN" +
        "O" + "PPPPP" + "RRR" + "SSSSSS" + "TTTT" + "WWW"

internal val LetterCategoriesDe: List<String> = lineList(
    """
    Tier
    Stadt
    Land
    Vorname
    Beruf
    Essen
    Obst oder Gemüse
    Getränk
    Etwas im Kinderzimmer
    Etwas in der Küche
    Etwas im Badezimmer
    Kleidungsstück
    Sportart
    Körperteil
    Pflanze
    Fahrzeug
    Spielzeug
    Süßigkeit
    Etwas Rundes
    Etwas Grünes
    Etwas Rotes
    Etwas, das fliegt
    Etwas aus dem Supermarkt
    Märchenfigur
    Berühmte Person
    Film oder Serie
    Etwas in der Schultasche
    Zootier
    Werkzeug
    Hobby
    Eigenschaft (Adjektiv)
    Tätigkeit (Verb)
    Etwas im Garten
    Etwas am Strand
    Etwas aus Holz
    Etwas Kaltes
    Etwas Weiches
    Gefühl
    Möbelstück
    Etwas Süßes
    Etwas im Wald
    Fantasiefigur
    Elektrogerät
    Etwas im Kühlschrank
    Spiel
    Name für ein Haustier
    Etwas, das Geräusche macht
    Etwas im Weltall
    Ort in der Stadt
    Etwas auf dem Bauernhof
    Etwas für den Urlaub
    Etwas im Auto
    Etwas Ekliges
    Etwas, das man sammeln kann
    Etwas mit Rädern
    Wort mit drei Silben
    Etwas Gelbes
    Etwas im Klassenzimmer
    """
)

internal val LetterCategoriesEn: List<String> = lineList(
    """
    Animal
    City
    Country
    First name
    Job
    Food
    Fruit or vegetable
    Drink
    Something in a bedroom
    Something in the kitchen
    Something in the bathroom
    Piece of clothing
    Sport
    Part of the body
    Plant
    Vehicle
    Toy
    Candy or dessert
    Something round
    Something green
    Something red
    Something that flies
    Something from the supermarket
    Fairy-tale character
    Famous person
    Film or series
    Something in a school bag
    Zoo animal
    Tool
    Hobby
    Adjective
    Verb
    Something in the garden
    Something at the beach
    Something made of wood
    Something cold
    Something soft
    Feeling
    Piece of furniture
    Something sweet
    Something in the forest
    Fantasy creature
    Electrical device
    Something in the fridge
    Game
    Name for a pet
    Something that makes noise
    Something in outer space
    Place in town
    Something on a farm
    Something for a vacation
    Something in a car
    Something gross
    Something you can collect
    Something with wheels
    Word with three syllables
    Something yellow
    Something in the classroom
    """
)

internal val LetterCategories get() = byLang(LetterCategoriesDe, LetterCategoriesEn)
internal val LetterPool get() = byLang(LETTERS_DE, LETTERS_EN)
