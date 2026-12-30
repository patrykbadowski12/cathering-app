package com.cateringplatform.notification.infrastructure

import org.thymeleaf.TemplateEngine
import org.thymeleaf.templatemode.TemplateMode
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver

fun mailTemplateEngine(): TemplateEngine = TemplateEngine().apply {
    addTemplateResolver(mailTemplateResolver(pattern = "*.html", mode = TemplateMode.HTML, order = 1))
    addTemplateResolver(mailTemplateResolver(pattern = "*.txt", mode = TemplateMode.TEXT, order = 2))
}

private fun mailTemplateResolver(pattern: String, mode: TemplateMode, order: Int) =
    ClassLoaderTemplateResolver().apply {
        prefix = "mail/"
        templateMode = mode
        resolvablePatterns = setOf(pattern)
        characterEncoding = Charsets.UTF_8.name()
        checkExistence = true
        this.order = order
    }
