package com.spintraining

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform