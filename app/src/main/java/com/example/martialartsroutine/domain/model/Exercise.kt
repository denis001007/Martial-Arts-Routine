package com.example.martialartsroutine.domain.model

data class Exercise(
    val id: String,
    val name: String,
    val description: String,
    val animationRes: String?, // Or Int if using raw resources, we'll keep String for URL/asset path for now
    val category: String
)
