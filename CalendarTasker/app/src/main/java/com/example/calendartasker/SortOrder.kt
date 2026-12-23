package com.example.calendartasker

enum class SortOrder(val title: String) {
    BY_DATE("По дате и времени"),
    BY_TITLE("По алфавиту"),
    BY_STATUS("Сначала невыполненные"),
    BY_PRIORITY("По приоритету")
}
