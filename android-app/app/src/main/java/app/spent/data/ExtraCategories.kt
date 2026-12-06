package app.spent.data

/** A category the app offers beyond the account's standard set. [parent] is used when the person has it. */
data class ExtraCategory(val type: String, val name: String, val icon: String, val color: String, val parent: String? = null)

val EXTRA_CATEGORIES: List<ExtraCategory> = listOf(
    ExtraCategory("EXPENSE", "Vegetables & Fruits", "carrot", "lime", "Groceries"),
    ExtraCategory("EXPENSE", "Meat & Fish", "drumstick", "rose", "Groceries"),
    ExtraCategory("EXPENSE", "Household Supplies", "spray-can", "teal", "Groceries"),
    ExtraCategory("EXPENSE", "Parking & Tolls", "circle-parking", "slate", "Transport"),
    ExtraCategory("EXPENSE", "Domestic Help", "brush-cleaning", "teal", "Housing"),
    ExtraCategory("EXPENSE", "Clothing", "shirt", "violet"),
    ExtraCategory("EXPENSE", "Electronics & Appliances", "tv", "indigo"),
    ExtraCategory("EXPENSE", "Laundry & Tailoring", "washing-machine", "cyan"),
    ExtraCategory("EXPENSE", "Stationery & Printing", "printer", "slate"),
    ExtraCategory("EXPENSE", "Religious & Festivals", "flame-kindling", "amber"),
    ExtraCategory("EXPENSE", "Bank Charges", "percent", "slate"),
    ExtraCategory("INCOME", "Business", "store", "teal"),
    ExtraCategory("INCOME", "Rent Received", "building-2", "blue"),
    ExtraCategory("INCOME", "Cashback & Rewards", "sparkles", "amber"),
)
