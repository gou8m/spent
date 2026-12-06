package app.spent

import app.spent.data.Account
import app.spent.data.Category
import app.spent.data.guessCategoryId
import app.spent.data.looksLikeTransfer
import app.spent.data.ownAccountNamed
import app.spent.data.suggestCategoryNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryGuessTest {
    private fun check(category: String, type: String, vararg titles: String) {
        titles.forEach { assertEquals(it, category, suggestCategoryNames(it, type).firstOrNull()) }
    }

    @Test
    fun namesAreFiledWhereAPersonWouldPutThem() {
        check("Milk & Dairy", "EXPENSE", "milk parlour", "Sri Lakshmi Milk Parlour", "Nandini parlour", "Heritage Fresh", "Vijaya Dairy", "amul", "curd", "paneer 200g")
        check("Meat & Fish", "EXPENSE", "chicken center", "Mutton shop", "fish market", "eggs")
        check("Vegetables & Fruits", "EXPENSE", "vegetables", "Rythu Bazaar", "fruit stall")
        check("Groceries", "EXPENSE", "DMart", "Ratnadeep Supermarket", "kirana store", "Sri Balaji General Stores", "bigbasket", "Swiggy Instamart", "tea powder")
        check("Food", "EXPENSE", "Tea stall", "Hotel Saravana Bhavan", "Anjali Sweets", "chicken biryani", "ice cream parlour", "Swiggy", "Zomato order", "Paradise Restaurant", "Uber Eats")
        check("Self Care", "EXPENSE", "beauty parlour", "Naturals salon", "haircut", "mens parlour")
        check("Pharmacy", "EXPENSE", "Medical store", "Apollo Pharmacy", "Sri Sai Medicals", "medicines")
        check("Doctor / Hospital", "EXPENSE", "Yashoda Hospital", "dentist", "blood test", "Dr. Rao")
        check("Laundry & Tailoring", "EXPENSE", "Iron shop", "dry cleaners", "tailor")
        check("Stationery & Printing", "EXPENSE", "Xerox", "book stall", "stationery")
        check("Transport", "EXPENSE", "Auto fare", "Rapido", "TSRTC bus pass", "metro card")
        check("Fuel", "EXPENSE", "HP petrol", "Indian Oil", "petrol bunk")
        check("Cooking Gas / LPG", "EXPENSE", "HP Gas", "gas cylinder", "Indane")
        check("Parking & Tolls", "EXPENSE", "FASTag recharge", "parking")
        check("Mobile Recharge", "EXPENSE", "Jio recharge", "Airtel prepaid")
        check("Internet", "EXPENSE", "Airtel broadband", "JioFiber")
        check("Electricity", "EXPENSE", "current bill", "BESCOM")
        check("Loan/EMI", "EXPENSE", "HDFC credit card bill", "home loan EMI", "Bajaj Finance")
        check("Bank Charges", "EXPENSE", "SMS charges", "ATM charges")
        check("Religious & Festivals", "EXPENSE", "temple hundi", "pooja store")
        check("Domestic Help", "EXPENSE", "maid salary")
        check("Clothing", "EXPENSE", "Zudio", "saree")
        check("Term Insurance", "EXPENSE", "LIC premium")
        check("Subscriptions", "EXPENSE", "Netflix", "Amazon Prime")
        check("Shopping", "EXPENSE", "Amazon", "Flipkart")
        check("Salary", "INCOME", "salary", "October payroll")
        check("Rent Received", "INCOME", "house rent")
        check("Cashback & Rewards", "INCOME", "cashback")
        check("Investments", "INCOME", "FD interest", "dividend")
    }

    @Test
    fun peopleBanksAndPaymentAddressesAreTransfers() {
        listOf("Ravi Kumar", "Lakshmi aunty", "Suresh anna", "amma", "SBI", "HDFC Bank", "Axis Bank", "ravi@okhdfcbank", "9876543210", "+91 98765 43210", "A/c XX1234", "IMPS 4471", "sent to Kiran").forEach {
            assertTrue(it, looksLikeTransfer(it))
        }
        listOf("Zudio", "Cloud nine", "Bob", "Axis cafe", "Order 1234567890123", "").forEach { assertFalse(it, looksLikeTransfer(it)) }
    }

    private fun category(name: String, type: String = "EXPENSE") = Category(id = name, name = name, type = type)

    @Test
    fun theFirstCategoryThePersonHasIsUsed() {
        val older = listOf(category("Groceries"), category("Food"), category("Self Care"), category("Transfer"), category("Loan/EMI"))
        assertEquals("Groceries", guessCategoryId("Sri Lakshmi Milk Parlour", "EXPENSE", older))
        assertEquals("Transfer", guessCategoryId("Ravi Kumar", "EXPENSE", older))
        assertEquals("Loan/EMI", guessCategoryId("SBI home loan", "EXPENSE", older))
        // A word that matched beats the person guess, even when the category is missing.
        assertNull(guessCategoryId("Lakshmi Medicals", "EXPENSE", older))
        assertNull(guessCategoryId("Something else", "EXPENSE", older))
        assertNull(guessCategoryId("Ravi Kumar", "INCOME", older))
    }

    @Test
    fun ownAccountsAreRecognised() {
        val accounts = listOf(Account(id = "1", name = "HDFC Savings", type = "BANK"), Account(id = "2", name = "Cash", type = "CASH"))
        assertEquals("1", ownAccountNamed("HDFC", accounts)?.id)
        assertEquals("1", ownAccountNamed("hdfc bank", accounts)?.id)
        assertNull(ownAccountNamed("HDFC life insurance", accounts))
        assertNull(ownAccountNamed("cash", accounts))
        assertNull(ownAccountNamed("savings", accounts))
    }
}
