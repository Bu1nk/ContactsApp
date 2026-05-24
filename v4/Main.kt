package com.example.contactsmanager

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

data class Employee(val name: String, val currentDays: Int)

fun main() {
    val employees = listOf(
        Employee("Иван Иванов", 993),
        Employee("Пётр Петров", 994),
        Employee("Алексей Сидоров", 995),
        Employee("Дмитрий Смирнов", 999),
        Employee("Сергей Кузнецов", 1000),
        Employee("Никита Попов", 1001),
        Employee("Андрей Васильев", 1993),
        Employee("Михаил Новиков", 1994),
        Employee("Владимир Фёдоров", 1995),
        Employee("Егор Морозов", 1996),
        Employee("Максим Волков", 2000),
        Employee("Роман Алексеев", 2001),
        Employee("Артём Лебедев", 2002),
        Employee("Кирилл Семёнов", 2005),
        Employee("Олег Егоров", 2006),
        Employee("Иван Петров", 2007),
        Employee("Пётр Иванов", 2008)
    )

    val startAnniversary = 1000
    val step = 1000

    val today = LocalDate.of(2026, 2, 18)

    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sunday = monday.plusDays(6)

    val dateFormatter = DateTimeFormatter.ofPattern("dd.02")

    val weeklyReport = LinkedHashMap<LocalDate, MutableList<String>>()

    var currentDay = monday
    while (!currentDay.isAfter(sunday)) {
        weeklyReport[currentDay] = mutableListOf()
        currentDay = currentDay.plusDays(1)
    }

    for (emp in employees) {
        val passedAnniversaries = (emp.currentDays - startAnniversary) / step
        val nextAnniversaryIndex = if (emp.currentDays >= startAnniversary) passedAnniversaries + 1 else 0
        val targetAnniversaryDays = startAnniversary + (nextAnniversaryIndex * step)

        val actualTarget = if (emp.currentDays % step == 0) emp.currentDays else targetAnniversaryDays

        val daysUntilAnniversary = actualTarget - emp.currentDays

        val anniversaryDate = today.plusDays(daysUntilAnniversary.toLong())

        weeklyReport[anniversaryDate]?.add("${emp.name} – $actualTarget дней")
    }

    println(String.format("%-10s %-30s", "Date", "Text"))
    println("---")
    for ((date, textList) in weeklyReport) {
        val dateStr = date.format(dateFormatter)

        if (textList.isEmpty()) {
            println(String.format("%-10s", dateStr))
        } else {
            textList.forEach { personText ->
                println(String.format("%-10s %-30s", dateStr, personText))
            }
        }
    }
}
