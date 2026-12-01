package com.example.animemultiverse.domain.model

/**
 * Всплывающая цифра урона для UI-слоя.
 *
 * @param id уникальный идентификатор (нужен как key в Compose)
 * @param amount величина урона
 * @param isCrit критический удар (крупнее и ярче)
 * @param isSkill урон от ультимейта (отдельный цвет)
 * @param xFraction горизонтальная позиция 0..1 для рандомизации вылета
 */
data class DamagePopup(
    val id: Long,
    val amount: Long,
    val isCrit: Boolean = false,
    val isSkill: Boolean = false,
    val xFraction: Float = 0.5f,
) {
    /** Длительность жизни попапа в миллисекундах. */
    val lifetimeMillis: Long get() = if (isSkill) 900L else 700L

    val displayText: String
        get() = buildString {
            if (isCrit) append("CRIT ")
            append(amount)
        }
}