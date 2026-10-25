package com.nutrice.pos.domain

/** Price groups from the shop's menu boards. Prices are whole rupees. */
enum class Category(val label: String, val price: Long) {
    P10("₹10", 10),
    P25("₹25", 25),
    P30("₹30", 30),
    P40("₹40", 40),
    KULFI("Kulfi", 40),
    P50("₹50", 50),
}

/** [color] is the flavour swatch shown on the billing tile, as ARGB. */
data class MenuItem(val name: String, val category: Category, val color: Long) {
    val price: Long get() = category.price
}

/** The 44 flavours on the Nutrice Panagudi menu boards (Oct 2026). Moves into Room in M1. */
object MenuSeed {
    val items: List<MenuItem> = listOf(
        MenuItem("Grape", Category.P10, 0xFF6B3FA0),
        MenuItem("Pineapple", Category.P10, 0xFFF2C230),
        MenuItem("Passion Fruit", Category.P10, 0xFFB5446E),
        MenuItem("Litchi", Category.P10, 0xFFF4C7CF),
        MenuItem("Salt", Category.P10, 0xFFE8EEF2),
        MenuItem("Guava", Category.P10, 0xFFF08A8A),
        MenuItem("Green Apple", Category.P10, 0xFF8CCB4E),

        MenuItem("Black Currant", Category.P25, 0xFF3E2147),
        MenuItem("Black Forest", Category.P25, 0xFF5A3426),
        MenuItem("Red Velvet", Category.P25, 0xFFA8263B),
        MenuItem("Cotton Candy", Category.P25, 0xFFF7A8D8),
        MenuItem("Boost", Category.P25, 0xFF8A4B2A),
        MenuItem("Chikku", Category.P25, 0xFFB08458),
        MenuItem("Tender Coconut", Category.P25, 0xFFF3EFE3),
        MenuItem("Butterscotch", Category.P25, 0xFFE3A548),
        MenuItem("Milky", Category.P25, 0xFFFBF7EE),
        MenuItem("Spanish Delight", Category.P25, 0xFFD9A86C),
        MenuItem("Chocolate", Category.P25, 0xFF5B3423),
        MenuItem("Mango", Category.P25, 0xFFF6A821),
        MenuItem("Strawberry", Category.P25, 0xFFE5407F),
        MenuItem("Jack Fruit", Category.P25, 0xFFF0C23C),
        MenuItem("Blueberry", Category.P25, 0xFF4A5BB5),
        MenuItem("Pista", Category.P25, 0xFFA9C77A),
        MenuItem("Dark Fantasy", Category.P25, 0xFF3B2418),
        MenuItem("Oreo", Category.P25, 0xFF2F2A2A),

        MenuItem("Snickers", Category.P30, 0xFF8B5A35),
        MenuItem("Dairy Milk", Category.P30, 0xFF5E2A84),
        MenuItem("Kitkat", Category.P30, 0xFFC8102E),
        MenuItem("Avocado", Category.P30, 0xFF7FA650),
        MenuItem("Avil Milk", Category.P30, 0xFFF2E3C6),
        MenuItem("Semiya", Category.P30, 0xFFEED9A8),
        MenuItem("Sitafal", Category.P30, 0xFFB9CFA0),

        MenuItem("Kunafa Pistachio", Category.P40, 0xFF93B65A),
        MenuItem("Lotus Biscoff", Category.P40, 0xFFC07A3E),
        MenuItem("Ferrero Rocher", Category.P40, 0xFF9A6A2E),
        MenuItem("Dry Fruit", Category.P40, 0xFFC49A6C),

        MenuItem("Badam Kulfi", Category.KULFI, 0xFFE7C98F),
        MenuItem("Mava Kulfi", Category.KULFI, 0xFFF1E2BE),
        MenuItem("Nutrice Kulfi", Category.KULFI, 0xFFC6D46A),
        MenuItem("Pista Kulfi", Category.KULFI, 0xFFA3C46E),

        MenuItem("Snow Dragon", Category.P50, 0xFFF3C2D2),
        MenuItem("Chocolate Pop", Category.P50, 0xFF6A3B24),
        MenuItem("Bounty", Category.P50, 0xFF7A4A30),
        MenuItem("Ki Berry", Category.P50, 0xFF7B2D6E),
    )

    fun inCategory(category: Category): List<MenuItem> = items.filter { it.category == category }
}

/** Picture for the billing tile, keyed by name so items stored in Room find theirs; null for items added later. */
fun flavourEmoji(name: String): String? = FLAVOUR_EMOJI[name]

private val FLAVOUR_EMOJI = mapOf(
    "Grape" to "🍇", "Pineapple" to "🍍", "Passion Fruit" to "🍹", "Litchi" to "🍒", "Salt" to "🧂",
    "Guava" to "🍐", "Green Apple" to "🍏",
    "Black Currant" to "🫐", "Black Forest" to "🍰", "Red Velvet" to "🎂", "Cotton Candy" to "🍭",
    "Boost" to "🥤", "Chikku" to "🥔", "Tender Coconut" to "🥥", "Butterscotch" to "🍮", "Milky" to "🥛",
    "Spanish Delight" to "🍨", "Chocolate" to "🍫", "Mango" to "🥭", "Strawberry" to "🍓",
    "Jack Fruit" to "🍈", "Blueberry" to "🫐", "Pista" to "🥜", "Dark Fantasy" to "🍪", "Oreo" to "🍪",
    "Snickers" to "🥜", "Dairy Milk" to "🍫", "Kitkat" to "🍫", "Avocado" to "🥑", "Avil Milk" to "🥛",
    "Semiya" to "🍜", "Sitafal" to "🍈",
    "Kunafa Pistachio" to "🥜", "Lotus Biscoff" to "🍪", "Ferrero Rocher" to "🌰", "Dry Fruit" to "🌰",
    "Badam Kulfi" to "🌰", "Mava Kulfi" to "🍦", "Nutrice Kulfi" to "🍦", "Pista Kulfi" to "🥜",
    "Snow Dragon" to "🐉", "Chocolate Pop" to "🍫", "Bounty" to "🥥", "Ki Berry" to "🥝",
)
