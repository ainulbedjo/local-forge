package com.localforge.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform