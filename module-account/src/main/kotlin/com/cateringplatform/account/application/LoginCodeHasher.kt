package com.cateringplatform.account.application

interface LoginCodeHasher {
    fun hash(code: String): String
}
