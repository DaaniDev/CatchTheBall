package com.daanidev.catchtheball

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform