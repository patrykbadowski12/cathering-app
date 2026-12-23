package com.cateringplatform.diet.web

import com.cateringplatform.diet.application.DietNotFoundException
import com.cateringplatform.diet.application.DietPlanNotFoundException
import com.cateringplatform.diet.application.DietSlugAlreadyTakenException
import com.cateringplatform.diet.application.ShopDietNotFoundException
import com.cateringplatform.diet.domain.DietVariantNotFoundException
import com.cateringplatform.shared.error.FieldViolation
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackageClasses = [DietExceptionHandler::class])
class DietExceptionHandler {

    @ExceptionHandler(DietPlanNotFoundException::class)
    fun handleDietPlanNotFound(ex: DietPlanNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(DietNotFoundException::class)
    fun handleDietNotFound(ex: DietNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(ShopDietNotFoundException::class)
    fun handleShopDietNotFound(ex: ShopDietNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(DietVariantNotFoundException::class)
    fun handleDietVariantNotFound(ex: DietVariantNotFoundException): ProblemDetail = notFound(ex)

    @ExceptionHandler(DietSlugAlreadyTakenException::class)
    fun handleDietSlugAlreadyTaken(ex: DietSlugAlreadyTakenException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.message).apply {
            setProperty(
                ERRORS_PROPERTY,
                listOf(FieldViolation("name", "Name produces slug '${ex.slug}' which is already taken")),
            )
        }

    private fun notFound(ex: RuntimeException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message)

    private companion object {
        const val ERRORS_PROPERTY = "errors"
    }
}
