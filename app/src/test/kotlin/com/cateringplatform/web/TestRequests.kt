package com.cateringplatform.web

import org.springframework.test.web.servlet.request.RequestPostProcessor
import kotlin.random.Random

fun fromIp(ip: String): RequestPostProcessor = RequestPostProcessor { request ->
    request.remoteAddr = ip
    request
}

fun fromRandomIp(): RequestPostProcessor =
    fromIp("10.${Random.nextInt(256)}.${Random.nextInt(256)}.${Random.nextInt(1, 255)}")
