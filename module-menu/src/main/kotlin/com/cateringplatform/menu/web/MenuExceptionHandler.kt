package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.MenuDayAlreadyExistsException
import com.cateringplatform.menu.application.MenuDayNotFoundException
import com.cateringplatform.menu.application.MenuDietNotFoundException
import com.cateringplatform.menu.application.ShopMenuDietNotFoundException
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackageClasses = [MenuExceptionHandler::class])
class MenuExceptionHandler {

    @ExceptionHandler(MenuDietNotFoundException::class)
    fun handleDietNotFound(ex: MenuDietNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(MenuDayNotFoundException::class)
    fun handleMenuDayNotFound(ex: MenuDayNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(ShopMenuDietNotFoundException::class)
    fun handleShopDietNotFound(ex: ShopMenuDietNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(MenuDayAlreadyExistsException::class)
    fun handleMenuDayAlreadyExists(ex: MenuDayAlreadyExistsException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.message)

    private fun notFound(ex: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message)
}
