package com.focuslock.app

data class Task(
    val id: Int,
    val name: String,
    val hour: Int,
    val minute: Int,
    val minutes: Int,
    val apps: Set<String>
)
