package com.example.cookbook.data.local

import com.example.cookbook.data.local.entity.RecipeEntity
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.RecipeCategory

object SeedData {

    fun initialRecipes(now: Long = 1_700_000_000_000L): List<RecipeEntity> = listOf(
        RecipeEntity(
            id = "seed-1",
            title = "Jajecznica ze szczypiorkiem i pomidorkami",
            description = "Klasyczne, szybkie i pożywne śniadanie na maśle z dodatkiem świeżego szczypiorku.",
            category = RecipeCategory.BREAKFAST,
            prepTimeMinutes = 10,
            servings = 2,
            difficulty = "Łatwy",
            ingredients = listOf(
                Ingredient("Jajka", 4.0, "szt."),
                Ingredient("Masło", 15.0, "g"),
                Ingredient("Pomidorki koktajlowe", 100.0, "g"),
                Ingredient("Szczypiorek", 1.0, "pęczek"),
                Ingredient("Chleb pełnoziarnisty", 2.0, "kromki")
            ),
            instructions = listOf(
                "Rozgrzej masło na patelni na małym ogniu.",
                "Wrzuć przekrojone na pół pomidorki i podsmaż przez 2 minuty.",
                "Wbij jajka, dopraw solą i pieprzem, a następnie delikatnie mieszaj aż do uzyskania ulubionej konsystencji.",
                "Posyp posiekanym szczypiorkiem i podawaj z pieczywem."
            ),
            isFavorite = true,
            isUserCreated = false,
            updatedAt = now + 100
        ),
        RecipeEntity(
            id = "seed-2",
            title = "Owsianka z bananem i masłem orzechowym",
            description = "Kremowa owsianka na mleku z karmelizowanym bananem, orzechami i cynamonem.",
            category = RecipeCategory.BREAKFAST,
            prepTimeMinutes = 12,
            servings = 1,
            difficulty = "Łatwy",
            ingredients = listOf(
                Ingredient("Płatki owsiane górskie", 60.0, "g"),
                Ingredient("Mleko", 250.0, "ml"),
                Ingredient("Banan", 1.0, "szt."),
                Ingredient("Masło orzechowe", 20.0, "g"),
                Ingredient("Cynamon", 1.0, "szczypta")
            ),
            instructions = listOf(
                "Zagotuj mleko w małym garnku i wsyp płatki owsiane.",
                "Gotuj na małym ogniu przez 5–7 minut, mieszając do zgęstnienia.",
                "Przełóż do miski, dodaj pokrojonego banana, łyżkę masła orzechowego i posyp cynamonem."
            ),
            isFavorite = false,
            isUserCreated = false,
            updatedAt = now + 200
        ),
        RecipeEntity(
            id = "seed-3",
            title = "Makaron z kurczakiem i pesto bazyliowym",
            description = "Szybki obiad w 20 minut z soczystym kurczakiem, zielonym pesto i parmezanem.",
            category = RecipeCategory.LUNCH,
            prepTimeMinutes = 20,
            servings = 2,
            difficulty = "Łatwy",
            ingredients = listOf(
                Ingredient("Makaron penne", 200.0, "g"),
                Ingredient("Pierś z kurczaka", 300.0, "g"),
                Ingredient("Pesto bazyliowe", 90.0, "g"),
                Ingredient("Pomidorki koktajlowe", 150.0, "g"),
                Ingredient("Parmezan", 30.0, "g"),
                Ingredient("Oliwa z oliwek", 15.0, "ml")
            ),
            instructions = listOf(
                "Ugotuj makaron al dente w osolonej wodzie według instrukcji na opakowaniu.",
                "Pokrój kurczaka w kostkę, dopraw solą i pieprzem, a następnie podsmaż na oliwie.",
                "Dodaj przekrojone pomidorki i smaż jeszcze 2 minuty.",
                "Wymieszaj gorący makaron z kurczakiem i pesto. Podawaj posypane tartym parmezanem."
            ),
            isFavorite = true,
            isUserCreated = false,
            updatedAt = now + 300
        ),
        RecipeEntity(
            id = "seed-4",
            title = "Krem z pieczonych pomidorów i bazylii",
            description = "Aksamitna, rozgrzewająca zupa z pieczonych pomidorów z czosnkiem i grzankami.",
            category = RecipeCategory.LUNCH,
            prepTimeMinutes = 40,
            servings = 4,
            difficulty = "Średni",
            ingredients = listOf(
                Ingredient("Pomidory", 1000.0, "g"),
                Ingredient("Czosnek", 4.0, "ząbki"),
                Ingredient("Cebula", 1.0, "szt."),
                Ingredient("Bulion warzywny", 500.0, "ml"),
                Ingredient("Oliwa z oliwek", 30.0, "ml"),
                Ingredient("Świeża bazylia", 1.0, "pęczek")
            ),
            instructions = listOf(
                "Przekrój pomidory i cebulę, ułóż na blaszce z czosnkiem, skrop oliwą i piecz 25 minut w 200°C.",
                "Przełóż upieczone warzywa do garnka, zalej gorącym bulionem i gotuj przez 5 minut.",
                "Dodaj liście bazylii i zmiksuj całość na gładki krem."
            ),
            isFavorite = false,
            isUserCreated = false,
            updatedAt = now + 400
        ),
        RecipeEntity(
            id = "seed-5",
            title = "Sałatka grecka z fetą i oliwkami",
            description = "Świeża, lekka kolacja pełna chrupiących warzyw z sosem ziołowym.",
            category = RecipeCategory.DINNER,
            prepTimeMinutes = 15,
            servings = 2,
            difficulty = "Łatwy",
            ingredients = listOf(
                Ingredient("Ogórek", 1.0, "szt."),
                Ingredient("Pomidory", 2.0, "szt."),
                Ingredient("Ser feta", 150.0, "g"),
                Ingredient("Oliwki czarne", 80.0, "g"),
                Ingredient("Czerwona cebula", 0.5, "szt."),
                Ingredient("Oliwa z oliwek", 25.0, "ml")
            ),
            instructions = listOf(
                "Pokrój ogórka, pomidory i cebulę w większą kostkę.",
                "Dodaj odsączone oliwki oraz pokrojoną w kostkę fetę.",
                "Skrop oliwą z oliwek, posyp suszonym oregano i delikatnie wymieszaj."
            ),
            isFavorite = false,
            isUserCreated = false,
            updatedAt = now + 500
        ),
        RecipeEntity(
            id = "seed-6",
            title = "Łosoś pieczony z cytryną i brokułami",
            description = "Zdrowa kolacja z piekarnika bogata w kwasy omega-3 i warzywa.",
            category = RecipeCategory.DINNER,
            prepTimeMinutes = 25,
            servings = 2,
            difficulty = "Średni",
            ingredients = listOf(
                Ingredient("Filet z łososia", 300.0, "g"),
                Ingredient("Brokuł", 1.0, "szt."),
                Ingredient("Cytryna", 1.0, "szt."),
                Ingredient("Czosnek", 2.0, "ząbki"),
                Ingredient("Oliwa z oliwek", 20.0, "ml")
            ),
            instructions = listOf(
                "Rozgrzej piekarnik do 190°C i wyłóż blachę papierem do pieczenia.",
                "Podziel brokuła na różyczki, wymieszaj z oliwą i ułóż obok filetów z łososia.",
                "Skrop rybę sokiem z cytryny, dodaj plasterki cytryny oraz przeciśnięty czosnek.",
                "Piecz przez 18–20 minut aż ryba będzie miękka i soczysta."
            ),
            isFavorite = true,
            isUserCreated = false,
            updatedAt = now + 600
        ),
        RecipeEntity(
            id = "seed-7",
            title = "Naleśniki z twarogiem i owocami",
            description = "Cienkie, elastyczne naleśniki z nadzieniem waniliowym z twarogu i jagód.",
            category = RecipeCategory.DESSERT,
            prepTimeMinutes = 30,
            servings = 4,
            difficulty = "Średni",
            ingredients = listOf(
                Ingredient("Mąka pszenna", 200.0, "g"),
                Ingredient("Mleko", 300.0, "ml"),
                Ingredient("Jajka", 2.0, "szt."),
                Ingredient("Twaróg półtłusty", 250.0, "g"),
                Ingredient("Jogurt naturalny", 60.0, "g"),
                Ingredient("Borówki", 100.0, "g")
            ),
            instructions = listOf(
                "Wymieszaj mąkę, mleko, jajka i szczyptę soli na gładkie ciasto i odstaw na 10 minut.",
                "Smaż cienkie naleśniki na lekko natłuszczonej patelni z obu stron.",
                "Rozgnieć twaróg z jogurtem, posmaruj naleśniki, posyp borówkami i zwiń w rulony."
            ),
            isFavorite = false,
            isUserCreated = false,
            updatedAt = now + 700
        ),
        RecipeEntity(
            id = "seed-8",
            title = "Domowy hummus z marchewką",
            description = "Kremowa pasta z ciecierzycy i pasty tahini idealna jako szybka przekąska.",
            category = RecipeCategory.SNACK,
            prepTimeMinutes = 10,
            servings = 3,
            difficulty = "Łatwy",
            ingredients = listOf(
                Ingredient("Ciecierzyca z puszki", 240.0, "g"),
                Ingredient("Pasta tahini", 40.0, "g"),
                Ingredient("Cytryna", 0.5, "szt."),
                Ingredient("Czosnek", 1.0, "ząbek"),
                Ingredient("Oliwa z oliwek", 30.0, "ml"),
                Ingredient("Marchewka", 2.0, "szt.")
            ),
            instructions = listOf(
                "Odsącz ciecierzycę, zachowując 2–3 łyżki zalewy.",
                "Zblenduj ciecierzycę z tahini, sokiem z cytryny, czosnkiem, oliwą i zalewą na gładką masę.",
                "Podawaj z pokrojoną w słupki marchewką."
            ),
            isFavorite = false,
            isUserCreated = false,
            updatedAt = now + 800
        )
    )
}
