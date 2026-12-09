package com.example.domain

import com.example.i18n.AppLanguage

data class StyleSuggestion(
    val paletteName: String,
    val primaryHex: String,
    val accentHex: String,
    val fabricRecommendation: String,
    val tailoringTip: String
)

enum class TailoringOccasion { WEDDING, BUSINESS, CASUAL, EID_TRADITIONAL }
enum class TailoringSeason { SUMMER, WINTER, SPRING_AUTUMN }

object TailorStyleAdvisor {
    fun getSuggestions(
        occasion: TailoringOccasion,
        season: TailoringSeason,
        language: AppLanguage
    ): List<StyleSuggestion> {
        return when (language) {
            AppLanguage.AR -> arabicSuggestions(occasion, season)
            AppLanguage.FR -> frenchSuggestions(occasion, season)
            AppLanguage.EN -> englishSuggestions(occasion, season)
        }
    }

    private fun arabicSuggestions(
        occasion: TailoringOccasion,
        season: TailoringSeason
    ): List<StyleSuggestion> {
        val fabric = when (season) {
            TailoringSeason.SUMMER -> "كتان طبيعي أو قطن مصري خفيف مسامي"
            TailoringSeason.WINTER -> "صوف ميرينو فاخر، كشمير أو مخمل ثقيل"
            TailoringSeason.SPRING_AUTUMN -> "حرير كريب، غاباردين ناعم أو قطن مخلوط"
        }
        return when (occasion) {
            TailoringOccasion.WEDDING -> listOf(
                StyleSuggestion("كحلي ملكي وذهبي", "#1B2A41", "#C9A227", fabric, "تطريز زواق خفيف على الصدر والأكمام مع سفيفة ذهبية"),
                StyleSuggestion("أخضر زمردي وعاجي", "#164A3D", "#E6D29A", fabric, "قصة انسيابية طويلة مع ياقة مرتفعة وأزرار مغطاة بالقماش")
            )
            TailoringOccasion.BUSINESS -> listOf(
                StyleSuggestion("كحلي كلاسيكي ورمادي", "#1B2A41", "#9AA5B4", fabric, "ياقة Notch مقوّاة مع جيبين أماميين وبطانة تنفسية"),
                StyleSuggestion("فحمي أنيق وبني", "#2B303A", "#8C6239", fabric, "أزرار مزدوجة وقصة خصْر مضبوطة لإطلالة رسمية")
            )
            TailoringOccasion.EID_TRADITIONAL -> listOf(
                StyleSuggestion("كريمي دافئ وذهبي", "#EFE5D1", "#C9A227", fabric, "جلابة أو قفطان بتفصيل يدوي مريح وياقة تقليدية"),
                StyleSuggestion("خمري فاخر وذهبي", "#6B1D2F", "#D9B64E", fabric, "تفصيل واسع ومريح مع أكمام مطرزة بلمسة عصرية")
            )
            TailoringOccasion.CASUAL -> listOf(
                StyleSuggestion("زيتوني ورملي", "#41523E", "#D6C5A3", fabric, "قصة مريحة يومية مع جيوب جانبية عملية وأكمام قابلة للطي"),
                StyleSuggestion("سماوي داكن وكريمي", "#2E4F6E", "#FAF6EE", fabric, "خياطة بارزة بلون متباين على الياقة والأكمام")
            )
        }
    }

    private fun frenchSuggestions(
        occasion: TailoringOccasion,
        season: TailoringSeason
    ): List<StyleSuggestion> {
        val fabric = when (season) {
            TailoringSeason.SUMMER -> "Lin naturel respirant ou popeline de coton"
            TailoringSeason.WINTER -> "Laine mérinos, cachemire ou velours côtelé"
            TailoringSeason.SPRING_AUTUMN -> "Crêpe de soie, gabardine souple ou twill"
        }
        return when (occasion) {
            TailoringOccasion.WEDDING -> listOf(
                StyleSuggestion("Bleu Nuit & Or", "#1B2A41", "#C9A227", fabric, "Broderie dorée subtile sur le col et poignets ajustés"),
                StyleSuggestion("Émeraude & Ivoire", "#164A3D", "#E6D29A", fabric, "Coupe fluide avec boutons recouverts")
            )
            TailoringOccasion.BUSINESS -> listOf(
                StyleSuggestion("Marine & Gris Perle", "#1B2A41", "#9AA5B4", fabric, "Revers crantés structurés et poches passepoilées"),
                StyleSuggestion("Anthracite & Cognac", "#2B303A", "#8C6239", fabric, "Coupe cintrée deux boutons avec doublure satinée")
            )
            TailoringOccasion.EID_TRADITIONAL -> listOf(
                StyleSuggestion("Crème & Fil d'Or", "#EFE5D1", "#C9A227", fabric, "Finitions sfifa traditionnelles et ampleur confortable"),
                StyleSuggestion("Bordeaux & Or", "#6B1D2F", "#D9B64E", fabric, "Manches travaillées avec col officier élégant")
            )
            TailoringOccasion.CASUAL -> listOf(
                StyleSuggestion("Olive & Sable", "#41523E", "#D6C5A3", fabric, "Coupe décontractée avec poches plaquées"),
                StyleSuggestion("Bleu Acier & Écru", "#2E4F6E", "#FAF6EE", fabric, "Surpiqûres contrastées sur le col")
            )
        }
    }

    private fun englishSuggestions(
        occasion: TailoringOccasion,
        season: TailoringSeason
    ): List<StyleSuggestion> {
        val fabric = when (season) {
            TailoringSeason.SUMMER -> "Breathable pure linen or fine Egyptian cotton"
            TailoringSeason.WINTER -> "Merino wool suiting, cashmere, or rich velvet"
            TailoringSeason.SPRING_AUTUMN -> "Silk crepe, lightweight gabardine, or cotton twill"
        }
        return when (occasion) {
            TailoringOccasion.WEDDING -> listOf(
                StyleSuggestion("Royal Navy & Gold", "#1B2A41", "#C9A227", fabric, "Gold embroidery accents along collar and cuffs with covered buttons"),
                StyleSuggestion("Emerald & Champagne", "#164A3D", "#E6D29A", fabric, "Tailored floor-length drape with structured mandarin collar")
            )
            TailoringOccasion.BUSINESS -> listOf(
                StyleSuggestion("Classic Navy & Slate", "#1B2A41", "#9AA5B4", fabric, "Crisp notch lapel, welt pockets, and breathable half-lining"),
                StyleSuggestion("Charcoal & Cognac", "#2B303A", "#8C6239", fabric, "Structured waist suppression with double-breasted closure")
            )
            TailoringOccasion.EID_TRADITIONAL -> listOf(
                StyleSuggestion("Warm Cream & Gold", "#EFE5D1", "#C9A227", fabric, "Hand-braided sfifa trim with generous shoulder ease"),
                StyleSuggestion("Burgundy & Gold", "#6B1D2F", "#D9B64E", fabric, "Flared cuffs with delicate chest motif stitching")
            )
            TailoringOccasion.CASUAL -> listOf(
                StyleSuggestion("Olive & Sand", "#41523E", "#D6C5A3", fabric, "Relaxed silhouette with practical patch pockets"),
                StyleSuggestion("Denim Blue & Ivory", "#2E4F6E", "#FAF6EE", fabric, "Contrast topstitching along placket and collar")
            )
        }
    }
}
