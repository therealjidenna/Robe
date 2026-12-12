package com.therealjidenna.robe

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object MealPlans {
    val slots = listOf("Breakfast", "Lunch", "Snack", "Dinner")

    private val lose = listOf(
        listOf("Moi moi with pap (no sugar)", "Vegetable soup, small wheat swallow and fish", "Cucumber and carrot sticks", "Grilled fish with steamed vegetables"),
        listOf("Boiled eggs with avocado", "Beans porridge with vegetables", "An apple", "Okra soup with small eba and chicken"),
        listOf("Oats cooked in water with a few groundnuts", "Brown rice, stew, grilled chicken and salad", "Garden egg and a small handful of groundnuts", "Fish pepper soup, no swallow"),
        listOf("Baked akara with pap (no sugar)", "Small ofada rice with vegetable sauce", "Watermelon slices", "Efo riro with fish and small amala"),
        listOf("Plain yoghurt with banana", "Moi moi with salad", "An orange", "Grilled chicken with boiled unripe plantain"),
        listOf("Small boiled yam with garden egg sauce", "Unripe plantain porridge with vegetables", "Tiger nuts", "Bean salad with boiled egg"),
        listOf("Whole wheat bread with egg", "Small jollof rice with chicken and salad", "Pawpaw", "Fish pepper soup with vegetables")
    )

    private val maintain = listOf(
        listOf("Oats with milk and banana", "Jollof rice, grilled chicken and salad", "Groundnuts and an orange", "Okra soup with eba and fish"),
        listOf("Bread, fried eggs and tea", "Beans and dodo", "An apple", "Egusi soup with pounded yam and beef"),
        listOf("Akara and pap", "Fried rice with chicken and salad", "Yoghurt", "Vegetable soup with semo and fish"),
        listOf("Yam and egg sauce", "White rice, stew and turkey", "Banana", "Beans porridge with fish"),
        listOf("Custard with milk and moi moi", "Spaghetti jollof with eggs", "Groundnuts", "Efo riro with amala and fish"),
        listOf("Pancakes with eggs", "Ofada rice with ayamase", "Pineapple", "Fish pepper soup with yam"),
        listOf("Bread, egg and tea", "Rice and beans with stew and chicken", "Watermelon", "Oha soup with garri and meat")
    )

    private val gain = listOf(
        listOf("Yam and egg sauce with tea", "Fried rice, dodo and chicken", "Peanut butter bread with milk", "Pounded yam with egusi and beef"),
        listOf("Oats with full-cream milk, banana and groundnuts", "Jollof rice, beans, dodo and turkey", "Banana, milk and oats smoothie", "Amala with ewedu, gbegiri and meat"),
        listOf("Akara with pap, milk and sugar", "Beans porridge with dodo and fish", "Groundnuts and coconut", "Eba with egusi soup and goat meat"),
        listOf("Pancakes, eggs and milk", "White rice, stew, chicken and salad", "Yoghurt with granola", "Yam porridge with fish"),
        listOf("Bread, eggs and avocado", "Spaghetti jollof with chicken", "Boiled corn and pear (ube)", "Pounded yam with vegetable soup and beef"),
        listOf("Custard with milk and moi moi", "Ofada rice with ayamase and egg", "Banana and groundnuts", "Semo with okra soup and fish"),
        listOf("Fried plantain with eggs", "Rice and beans, stew, plantain and chicken", "Peanut butter bread with milk", "Jollof rice with chicken and coleslaw")
    )

    val habits = listOf(
        "Drink a glass of water before each meal",
        "Fill half your plate with vegetables",
        "Go easy on sugary drinks and fried snacks",
        "Finish dinner 2–3 hours before bed"
    )

    fun forDay(goal: Int, dayIndex: Int): List<String> {
        val plan = when (goal) {
            0 -> lose
            2 -> gain
            else -> maintain
        }
        return plan[((dayIndex % 7) + 7) % 7]
    }

    fun note(goal: Int): String = when (goal) {
        0 -> "Smaller portions, more vegetables, less oil and sugar."
        2 -> "Bigger portions and extra snacks with protein and healthy fats."
        else -> "Balanced meals with protein, vegetables and moderate carbs."
    }
}

@Composable
fun DietScreen() {
    val ctx = LocalContext.current
    val v = Store.version.intValue
    val goal = remember(v) { Store.goal(ctx) }
    val today = LocalDate.now()
    val todayKey = today.toString()
    val dayIndex = today.dayOfWeek.value - 1
    val meals = MealPlans.forDay(goal, dayIndex)
    val tomorrow = MealPlans.forDay(goal, dayIndex + 1)
    val done = remember(v) { Store.mealsDone(ctx, todayKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        LargeTitle("Diet", today.format(DateTimeFormatter.ofPattern("EEEE")))

        Segmented(listOf("Lose weight", "Maintain", "Gain weight"), goal) {
            Store.setGoal(ctx, it)
        }
        FootNote(MealPlans.note(goal))

        Gap(20)
        SectionTitle("TODAY · ${done.size} OF ${meals.size} EATEN")
        GroupCard {
            meals.forEachIndexed { i, meal ->
                MealRow(
                    slot = MealPlans.slots[i],
                    meal = meal,
                    checked = i in done,
                    onClick = { Store.toggleMeal(ctx, todayKey, i) }
                )
                if (i < meals.lastIndex) RowDivider()
            }
        }

        Gap(24)
        SectionTitle("TOMORROW")
        GroupCard {
            tomorrow.forEachIndexed { i, meal ->
                MealRow(slot = MealPlans.slots[i], meal = meal, checked = null)
                if (i < tomorrow.lastIndex) RowDivider()
            }
        }

        Gap(24)
        SectionTitle("DAILY HABITS")
        GroupCard {
            MealPlans.habits.forEachIndexed { i, habit ->
                Text(
                    text = habit,
                    color = RobeWhite,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
                )
                if (i < MealPlans.habits.lastIndex) RowDivider()
            }
        }
        FootNote("This is a general guide. If you have a health condition, check with a doctor or dietitian.")

        Gap(32)
    }
}

@Composable
private fun MealRow(
    slot: String,
    meal: String,
    checked: Boolean?,
    onClick: (() -> Unit)? = null
) {
    val base = Modifier.fillMaxWidth()
    val m = if (onClick != null) base.clickable { onClick() } else base
    Row(
        modifier = m.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checked != null) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (checked) RobeYellow else Color.Transparent)
                    .border(2.dp, if (checked) RobeYellow else RobeGray, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Text("✓", color = RobeBlack, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = slot.uppercase(),
                color = RobeYellow,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = meal,
                color = if (checked == true) RobeGray else RobeWhite,
                fontSize = 16.sp,
                textDecoration = if (checked == true) TextDecoration.LineThrough else null
            )
        }
    }
}
