package com.example.data.model

data class CatalogFruit(
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val category: String,
    val emoji: String,
    val aliases: List<String> = emptyList()
)

object FruitCatalog {
    val CATEGORIES = listOf(
        "All",
        "Tropical",
        "Citrus",
        "Apples & Pears",
        "Berries",
        "Melons",
        "Stone Fruits",
        "Local & Exotic"
    )

    val DEFAULT_EXPENSE_CATEGORIES = listOf(
        "Shop Rent",
        "Employee Salary",
        "Electricity Bills",
        "Transport Costs",
        "Packaging Costs",
        "Fruit Wastage",
        "Damaged Fruits",
        "Shop Equipment",
        "Knives & Shop Tools",
        "Other Expenses"
    )

    val DEFAULT_FRUITS = listOf(
        CatalogFruit("fruit_apple", "Apple", "আপেল", "Apples & Pears", "🍎", listOf("apel")),
        CatalogFruit("fruit_green_apple", "Green Apple", "সবুজ আপেল", "Apples & Pears", "🍏", listOf("granny smith", "sobuj apel")),
        CatalogFruit("fruit_red_apple", "Red Apple", "লাল আপেল", "Apples & Pears", "🍎", listOf("fuji apple", "gala apple", "lal apel")),
        CatalogFruit("fruit_orange", "Orange", "কমলা", "Citrus", "🍊", listOf("komola", "santra")),
        CatalogFruit("fruit_malta", "Malta", "মাল্টা", "Citrus", "🍊", listOf("malta orange", "sweet orange")),
        CatalogFruit("fruit_mandarin", "Mandarin", "ম্যান্ডারিন", "Citrus", "🍊", listOf("tangerine", "clementine")),
        CatalogFruit("fruit_grapes", "Grapes", "আঙ্গুর", "Berries", "🍇", listOf("angur")),
        CatalogFruit("fruit_green_grapes", "Green Grapes", "সবুজ আঙ্গুর", "Berries", "🍇", listOf("sobuj angur", "white grapes")),
        CatalogFruit("fruit_black_grapes", "Black Grapes", "কালো আঙ্গুর", "Berries", "🍇", listOf("kalo angur", "red grapes", "purple grapes")),
        CatalogFruit("fruit_cherry", "Cherry", "চেরি", "Berries", "🍒", listOf("cherries")),
        CatalogFruit("fruit_blueberry", "Blueberry", "ব্লুবেরি", "Berries", "🫐", listOf("blueberries")),
        CatalogFruit("fruit_strawberry", "Strawberry", "স্ট্রবেরি", "Berries", "🍓", listOf("strawberries")),
        CatalogFruit("fruit_raspberry", "Raspberry", "রাস্পবেরি", "Berries", "🫐", listOf("raspberries")),
        CatalogFruit("fruit_blackberry", "Blackberry", "ব্ল্যাকবেরি / জাম", "Berries", "🫐", listOf("jam", "jamun", "blackberries")),
        CatalogFruit("fruit_persimmon", "Persimmon", "পার্সিমন", "Local & Exotic", "🍅", listOf("kaki")),
        CatalogFruit("fruit_kiwi", "Kiwi", "কিউই", "Local & Exotic", "🥝", listOf("kiwifruit")),
        CatalogFruit("fruit_dragon_fruit", "Dragon Fruit", "ড্রাগন ফল", "Local & Exotic", "🐉", listOf("pitaya", "dragon")),
        CatalogFruit("fruit_avocado", "Avocado", "অ্যাভোকাডো", "Local & Exotic", "🥑", listOf("butter fruit")),
        CatalogFruit("fruit_pear", "Pear", "নাশপাতি", "Apples & Pears", "🍐", listOf("nashpati", "nashi")),
        CatalogFruit("fruit_peach", "Peach", "পিচ", "Stone Fruits", "🍑", listOf("peaches")),
        CatalogFruit("fruit_plum", "Plum", "আলুবোখারা", "Stone Fruits", "🍑", listOf("alubukhara", "prunes")),
        CatalogFruit("fruit_mango", "Mango", "আম", "Tropical", "🥭", listOf("aam", "fazli", "himsagar", "langra", "haribhanga", "amrapali")),
        CatalogFruit("fruit_banana", "Banana", "কলা", "Tropical", "🍌", listOf("kola", "sagorkola", "champakola")),
        CatalogFruit("fruit_guava", "Guava", "পেয়ারা", "Tropical", "🍐", listOf("peyara", "thai guava")),
        CatalogFruit("fruit_papaya", "Papaya", "পেঁপে", "Tropical", "🥭", listOf("pepe")),
        CatalogFruit("fruit_pineapple", "Pineapple", "আনারস", "Tropical", "🍍", listOf("anarosh")),
        CatalogFruit("fruit_watermelon", "Watermelon", "তরমুজ", "Melons", "🍉", listOf("tormuj")),
        CatalogFruit("fruit_muskmelon", "Muskmelon", "বাঙ্গি / ফুটি", "Melons", "🍈", listOf("bangi", "cantaloupe", "melon")),
        CatalogFruit("fruit_pomegranate", "Pomegranate", "ডালিম / আনার", "Local & Exotic", "🍎", listOf("dalim", "anar", "bedana")),
        CatalogFruit("fruit_coconut", "Coconut", "নারকেল / ডাব", "Tropical", "🥥", listOf("daab", "narkel", "green coconut")),
        CatalogFruit("fruit_lemon", "Lemon", "লেবু", "Citrus", "🍋", listOf("lebu", "kagoji lebu", "lime")),
        CatalogFruit("fruit_sweet_lime", "Sweet Lime", "মোসাম্বি", "Citrus", "🍋", listOf("mosambi", "mousambi")),
        CatalogFruit("fruit_jackfruit", "Jackfruit", "কাঁঠাল", "Tropical", "🍈", listOf("kathal")),
        CatalogFruit("fruit_lychee", "Lychee", "লিচু", "Tropical", "🍒", listOf("lichu", "litchi")),
        CatalogFruit("fruit_dates", "Dates", "খেজুর", "Local & Exotic", "🌴", listOf("khejur", "ajwa", "medjool")),
        CatalogFruit("fruit_fig", "Fig", "ডুমুর / ত্বীন", "Local & Exotic", "🟣", listOf("dumur", "teen")),
        CatalogFruit("fruit_passion_fruit", "Passion Fruit", "প্যাশন ফল", "Local & Exotic", "🟣", listOf("tang")),
        CatalogFruit("fruit_starfruit", "Starfruit", "কামরাঙ্গা", "Local & Exotic", "⭐", listOf("kamranga", "carambola")),
        CatalogFruit("fruit_hog_plum", "Hog Plum", "আমড়া", "Local & Exotic", "🍏", listOf("amra")),
        CatalogFruit("fruit_pomelo", "Pomelo", "জাম্বুরা", "Citrus", "🍊", listOf("jambura", "batabi lebu")),
        CatalogFruit("fruit_jujube", "Jujube", "বরই / কুল", "Local & Exotic", "🍏", listOf("boroi", "kul", "apple kul")),
        CatalogFruit("fruit_wood_apple", "Wood Apple", "বেল", "Local & Exotic", "🥥", listOf("bel", "bael")),
        CatalogFruit("fruit_custard_apple", "Custard Apple", "আতাফল", "Tropical", "🍏", listOf("ata", "sharifa")),
        CatalogFruit("fruit_sapodilla", "Sapodilla", "সফেদা", "Tropical", "🥔", listOf("sofeda", "chikoo")),
        CatalogFruit("fruit_olive", "Olive", "জলপাই", "Local & Exotic", "🫒", listOf("jolpai"))
    )

    fun findBestMatch(query: String): CatalogFruit? {
        val normalized = query.trim().lowercase()
        if (normalized.isBlank()) return null
        return DEFAULT_FRUITS.firstOrNull {
            it.nameEn.lowercase() == normalized || it.nameBn.lowercase() == normalized
        } ?: DEFAULT_FRUITS.firstOrNull { fruit ->
            fruit.aliases.any { it.lowercase() == normalized }
        } ?: DEFAULT_FRUITS.firstOrNull {
            it.nameEn.lowercase().contains(normalized) ||
                normalized.contains(it.nameEn.lowercase()) ||
                it.nameBn.contains(normalized) ||
                fruitAliasesMatch(it, normalized)
        }
    }

    private fun fruitAliasesMatch(fruit: CatalogFruit, normalized: String): Boolean {
        return fruit.aliases.any { normalized.contains(it.lowercase()) || it.lowercase().contains(normalized) }
    }
}
