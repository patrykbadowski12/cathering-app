package com.cateringplatform.menu.infrastructure

import com.cateringplatform.menu.application.MealSuggestion
import com.cateringplatform.menu.application.MealSuggestions
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository

@Repository
class JdbcMealSuggestions(private val jdbcClient: JdbcClient) : MealSuggestions {

    override fun find(tenantId: TenantId, phrase: String, preferredType: MealType?, limit: Int): List<MealSuggestion> =
        jdbcClient.sql(SUGGESTIONS_SQL)
            .param("tenantId", tenantId.value)
            .param("pattern", "%${escapeLike(phrase)}%")
            .param("preferredType", preferredType?.name)
            .param("limit", limit)
            .query { resultSet, _ ->
                MealSuggestion(
                    name = resultSet.getString("name"),
                    kcal = resultSet.getInt("kcal"),
                    vegetarian = resultSet.getBoolean("vegetarian"),
                )
            }
            .list()

    private fun escapeLike(phrase: String): String = phrase
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")

    private companion object {
        val SUGGESTIONS_SQL = """
            WITH uses AS (
                SELECT lower(meal.name) AS name_key,
                       meal.name,
                       meal.kcal,
                       meal.vegetarian,
                       meal.meal_type,
                       day.menu_date,
                       day.created_on
                FROM menu_day_meals meal
                JOIN menu_days day ON day.id = meal.menu_day_id
                WHERE day.tenant_id = :tenantId
                  AND meal.name ILIKE :pattern ESCAPE '\'
            ),
            ranked AS (
                SELECT name,
                       kcal,
                       vegetarian,
                       menu_date,
                       row_number() OVER (PARTITION BY name_key ORDER BY menu_date DESC, created_on DESC) AS recency,
                       count(*) OVER (PARTITION BY name_key) AS usage_count,
                       coalesce(bool_or(meal_type = cast(:preferredType AS VARCHAR)) OVER (PARTITION BY name_key), FALSE)
                           AS preferred_type
                FROM uses
            )
            SELECT name, kcal, vegetarian
            FROM ranked
            WHERE recency = 1
            ORDER BY preferred_type DESC, usage_count DESC, menu_date DESC, name
            LIMIT :limit
        """.trimIndent()
    }
}
